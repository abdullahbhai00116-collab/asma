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
import com.example.engine.DeveloperEngine
import com.example.engine.EmotionEngine
import com.example.engine.OfflineVoskWakeEngine
import com.example.engine.OwnerVoiceVerifier
import com.example.engine.WhiteboardSolver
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
        assertEquals("Tum mere boss nahi ho, tum ye nahi kar sakte.", (intruder as CommandResult.Executed).reply)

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

    @Test
    fun `v3 dual wake words Hey Asma and Hi Asma match cleanly`() {
        assertTrue(OfflineVoskWakeEngine.matchesWakeWord("hey asma open camera"))
        assertTrue(OfflineVoskWakeEngine.matchesWakeWord("hi asma"))
        assertTrue(OfflineVoskWakeEngine.matchesWakeWord("hey asmaa kya haal hai"))
        assertTrue(OfflineVoskWakeEngine.matchesWakeWord("salam asma"))
        assertFalse(OfflineVoskWakeEngine.matchesWakeWord("open youtube right now"))
    }

    @Test
    fun `v3 developer engine builds cafe website applies green voice edit autofixes and exports zip`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val project = DeveloperEngine.generateScaffoldProject("Ek cafe ki animated website banao")
        assertEquals("WEB", project.stack)
        assertTrue(project.files.any { it.path == "index.html" })
        assertTrue(project.files.any { it.path == "styles.css" })

        val edited = DeveloperEngine.applyVoiceEdit(project, "color green kar do")
        assertEquals("#28C78C", edited.project.accentHex)
        assertTrue(edited.project.files.first { it.path == "styles.css" }.content.contains("#28C78C"))

        // Break closing brace and </html> to verify auto-fix
        val broken = edited.project.copy(
            files = edited.project.files.map { f ->
                when (f.path) {
                    "index.html" -> f.copy(content = f.content.replace("</html>", ""))
                    "app.js" -> f.copy(content = f.content + "\nfunction broken() {")
                    else -> f
                }
            }
        )
        val (fixed, logs) = DeveloperEngine.inspectAndAutoFix(broken)
        assertTrue(logs.any { it.status == "ERROR" })
        assertTrue(logs.any { it.status == "FIXED" })
        assertTrue(fixed.files.first { it.path == "index.html" }.content.contains("</html>"))

        val zipFile = DeveloperEngine.exportProjectZip(ctx, fixed)
        assertTrue(zipFile.exists())
        assertTrue(zipFile.length() > 100L)

        // Dev utilities
        assertTrue(DeveloperEngine.formatJson("""{"name":"Asma","ok":true}""").isSuccess)
        assertTrue(DeveloperEngine.testRegex("\\d+", "order 42").contains("42"))
        assertTrue(DeveloperEngine.convertJsonToKotlin("""{"title":"Cafe","price":500}""").contains("data class"))
        assertTrue(DeveloperEngine.convertJsonToTypeScript("""{"title":"Cafe","price":500}""").contains("export interface"))
    }

    @Test
    fun `v3 whiteboard solver handles linear equation percentage and table`() {
        val eqSteps = WhiteboardSolver.solve("2x + 6 = 14")
        assertTrue(eqSteps.size >= 3)
        assertTrue(eqSteps.last().expression.contains("4"))

        val pctSteps = WhiteboardSolver.solve("20% of 500")
        assertTrue(pctSteps.isNotEmpty())
        assertTrue(pctSteps.last().expression.contains("100"))

        val tableSteps = WhiteboardSolver.solve("table of 7")
        assertTrue(tableSteps.isNotEmpty())
        assertTrue(tableSteps.joinToString("\n") { it.expression }.contains("70"))
    }

    @Test
    fun `v3 voice triggers open developer mode whiteboard and urdu guard phrase`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val exec = CommandExecutor(ctx)

        val dev = exec.parseAndExecute("Asma, Developer Mode on karo", false, true, emptyList())
        assertTrue(dev is CommandResult.TriggerTool && dev.toolId == SmartToolType.DEVELOPER_MODE.id)

        val wb = exec.parseAndExecute("open whiteboard teacher", false, true, emptyList())
        assertTrue(wb is CommandResult.TriggerTool && wb.toolId == SmartToolType.WHITEBOARD_TEACHER.id)

        val guardUrdu = exec.parseAndExecute(
            "mere phone ka khayal rakho, main washroom se ho ke aya hoon",
            guardModeActive = false,
            isBossVerified = true,
            customTriggers = emptyList()
        )
        assertTrue(guardUrdu is CommandResult.GuardModeChanged && guardUrdu.enabled)
    }

    @Test
    fun `v3 smart tools include developer mode whiteboard sos and crash report`() {
        assertTrue(
            SmartToolType.entries.containsAll(
                listOf(
                    SmartToolType.DEVELOPER_MODE,
                    SmartToolType.WHITEBOARD_TEACHER,
                    SmartToolType.SOS_EMERGENCY,
                    SmartToolType.CRASH_REPORT
                )
            )
        )
        val s = AsmaSettings()
        assertTrue(s.floatingRgbEdgeGlowEnabled)
        assertTrue(s.floatingAuraBorderEnabled)
        assertTrue(s.floatingVisualizerEnabled)
    }
}
