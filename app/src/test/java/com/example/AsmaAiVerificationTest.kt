package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AiProvider
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaLook
import com.example.data.model.AsmaMood
import com.example.data.model.AsmaSettings
import com.example.data.model.AsmaVoice
import com.example.data.model.OrbStyle
import com.example.data.model.ResponseStyle
import com.example.data.model.SmartToolType
import com.example.engine.AiClient
import com.example.engine.CommandExecutor
import com.example.engine.CommandResult
import com.example.engine.EmotionEngine
import com.example.engine.OwnerVoiceVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AsmaAiVerificationTest {

    @Test
    fun `exact default settings match specification`() {
        val d = AsmaSettings()
        assertEquals("Asma AI", d.assistantName)
        assertEquals(AsmaMood.GF_MODE, d.mood)
        assertEquals("ur-PK", d.languageCode)
        assertEquals(ResponseStyle.BALANCED, d.responseStyle)
        assertEquals(AsmaVoice.KORE, d.voice)
        assertEquals("Kore - Firm", d.voice.label)
        assertEquals("Gemini Live", d.voiceModelDisplay)
        assertFalse(d.elevenLabsEnabled)
        assertEquals(0.85f, d.speechSpeed, 0.001f)
        assertEquals(65, d.voiceVolume)
        assertEquals(AsmaLook.BLUE_RED, d.look)
        assertEquals("Hey Asma", d.wakeWord)
    }

    @Test
    fun `voice list matches exact required order`() {
        val order = AsmaVoice.entries.map { it.displayName }
        assertEquals(
            listOf("Aoede", "Kore", "Zephyr", "Leda", "Callirhoe", "Autonoe", "Despina", "Erinome"),
            order
        )
    }

    @Test
    fun `all 10 Pakistani-dress looks and 24 feelings and 9 moods exist`() {
        assertEquals(10, AsmaLook.entries.size)
        assertEquals(10, AsmaLook.entries.map { it.imageRes }.toSet().size)
        assertEquals(AsmaLook.BLUE_RED, AsmaLook.entries.first())
        assertEquals(AsmaLook.GREY_FLOWERS, AsmaLook.entries[1])
        assertEquals(AsmaLook.BLACK_GOLD, AsmaLook.entries.last())
        assertEquals(24, AsmaEmotion.entries.size)
        assertEquals(9, AsmaMood.entries.size)
    }

    @Test
    fun `teasing pagal triggers annoyance then anger and sorry calms down`() {
        val r1 = EmotionEngine.analyze("tum pagal ho", AsmaEmotion.CALM, AsmaMood.GF_MODE, true, "", "ur-PK")
        assertEquals(AsmaEmotion.ANNOYANCE, r1.emotion)
        assertTrue(r1.isEmotionalOverride)

        val r2 = EmotionEngine.analyze("pagal", r1.emotion, AsmaMood.GF_MODE, true, "", "ur-PK")
        assertEquals(AsmaEmotion.ANGER, r2.emotion)

        val r3 = EmotionEngine.analyze("sorry maan jao", r2.emotion, AsmaMood.GF_MODE, true, "", "ur-PK")
        assertEquals(AsmaEmotion.PERSUADED, r3.emotion)
        assertTrue(r3.localText!!.contains("maaf", ignoreCase = true))
    }

    @Test
    fun `memory extraction captures user name and preference`() {
        val nameMem = EmotionEngine.extractMemory("My name is Hamza")
        assertNotNull(nameMem)
        assertEquals("User Name", nameMem!!.key)
        assertEquals("Hamza", nameMem.value)

        val prefMem = EmotionEngine.extractMemory("I like Kashmiri chai")
        assertNotNull(prefMem)
        assertEquals("Preference", prefMem!!.key)
        assertEquals("Kashmiri chai", prefMem.value)
    }

    @Test
    fun `guard mode arms blocks non-boss and exits only for boss`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val exec = CommandExecutor(ctx)

        val arm = exec.parseAndExecute(
            "Take care of my phone, I am just coming back from the washroom",
            guardModeActive = false,
            isBossVerified = true,
            customTriggers = emptyList()
        )
        assertTrue(arm is CommandResult.GuardModeChanged && arm.enabled)

        val intruder = exec.parseAndExecute(
            "Open YouTube",
            guardModeActive = true,
            isBossVerified = false,
            customTriggers = emptyList()
        )
        assertTrue(intruder is CommandResult.Executed)
        assertEquals("You are not my boss, you cannot do this.", (intruder as CommandResult.Executed).reply)

        val bossExit = exec.parseAndExecute(
            "Guard mode off, I am back",
            guardModeActive = true,
            isBossVerified = true,
            customTriggers = emptyList()
        )
        assertTrue(bossExit is CommandResult.GuardModeChanged && !bossExit.enabled)
    }

    @Test
    fun `sensitive actions and WhatsApp require confirmation`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val exec = CommandExecutor(ctx)

        val wa = exec.parseAndExecute("message salam to Ali on WhatsApp", false, true, emptyList())
        assertTrue(wa is CommandResult.NeedsConfirmation)

        val money = exec.parseAndExecute("send money 5000 via Easypaisa", false, true, emptyList())
        assertTrue(money is CommandResult.NeedsConfirmation)
    }

    @Test
    fun `owner voice verifier encodes decodes merges and scores similarity`() {
        val a = floatArrayOf(1.0f, 0.5f, 0.8f, 0.3f, 0.6f, 0.4f)
        val enc = OwnerVoiceVerifier.encode(a)
        val dec = OwnerVoiceVerifier.decode(enc)
        assertNotNull(dec)
        assertEquals(1.0f, OwnerVoiceVerifier.similarity(a, dec!!), 0.001f)
        val merged = OwnerVoiceVerifier.mergeSignatures(a, floatArrayOf(1.0f, 0.5f, 0.8f, 0.3f, 0.6f, 0.4f), 2)
        assertEquals(1.0f, OwnerVoiceVerifier.similarity(a, merged), 0.001f)
    }

    @Test
    fun `app branding string matches Asma AI and Made in Pakistan`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Asma AI", ctx.getString(R.string.app_name))
        assertEquals("Made in Pakistan", ctx.getString(R.string.made_in_pakistan))
    }

    @Test
    fun `v2 providers are ordered free-first and include OpenAI Claude Perplexity`() {
        val providers = AiProvider.entries
        assertTrue(providers.take(3).all { it.isFreeTierFirst })
        assertEquals(listOf(AiProvider.GEMINI, AiProvider.GROQ, AiProvider.OPENROUTER), providers.take(3))
        assertTrue(providers.contains(AiProvider.PERPLEXITY))
        assertTrue(providers.contains(AiProvider.OPENAI))
        assertTrue(providers.contains(AiProvider.CLAUDE))
        assertTrue(providers.contains(AiProvider.OFFLINE))
    }

    @Test
    fun `v2 orb styles and smart tools and settings defaults exist`() {
        assertEquals(listOf(OrbStyle.CLASSIC, OrbStyle.ENERGY, OrbStyle.NEON), OrbStyle.entries)
        val s = AsmaSettings()
        assertEquals(OrbStyle.CLASSIC, s.orbStyle)
        assertTrue(s.edgeGlowEnabled)
        assertTrue(s.hapticsEnabled)
        assertTrue(s.offlineWakeWordEnabled)
        assertFalse(s.callScreeningEnabled)
        assertTrue(SmartToolType.entries.containsAll(
            listOf(
                SmartToolType.DISCOVER,
                SmartToolType.JARVIS_HUD,
                SmartToolType.VISUAL_LENS,
                SmartToolType.TRANSLATOR,
                SmartToolType.MEETING_NOTES,
                SmartToolType.WORLD_MODEL,
                SmartToolType.CALL_ASSISTANT,
                SmartToolType.AURA_CONTROL
            )
        ))
    }

    @Test
    fun `v2 autonomous mission planner flags sensitive payment and delete goals`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val ai = AiClient(ctx)

        val safeSteps = ai.planAutonomousSteps("Prepare my study plan for finals")
        assertEquals(4, safeSteps.size)
        assertFalse(safeSteps.any { it.needsConfirm })

        val riskySteps = ai.planAutonomousSteps("Pay 5000 via Easypaisa and delete old receipts")
        assertTrue(riskySteps.any { it.needsConfirm })
    }

    @Test
    fun `v2 mobile commands handle navigation volume and system toggles`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val exec = CommandExecutor(ctx)

        assertTrue(exec.parseAndExecute("go back", false, true, emptyList()) is CommandResult.Executed)
        assertTrue(exec.parseAndExecute("swipe left", false, true, emptyList()) is CommandResult.Executed)
        assertTrue(exec.parseAndExecute("volume up", false, true, emptyList()) is CommandResult.Executed)
        assertTrue(exec.parseAndExecute("open wifi settings", false, true, emptyList()) is CommandResult.Executed)
        assertTrue(exec.parseAndExecute("bluetooth", false, true, emptyList()) is CommandResult.Executed)
    }
}
