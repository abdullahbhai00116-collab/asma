package com.example.engine

import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaMood
import java.util.Locale

data class EmotionReply(
    val emotion: AsmaEmotion,
    val localText: String?,
    val isEmotionalOverride: Boolean
)

data class ExtractedMemory(val key: String, val value: String)

/**
 * Local instant emotional intelligence engine covering all 24 feelings,
 * teasing / "pagal" annoyance-anger flow, sorry / persuasion reconciliation,
 * user mood detection, and memory extraction.
 */
object EmotionEngine {

    private val teaseAngryKeywords = listOf(
        "pagal", "paagal", "bewaqoof", "stupid", "idiot", "fool", "bakwas",
        "shut up", "chup", "gadhi", "ullu", "crazy", "dimag kharab", "پاگل", "بکواس"
    )
    private val sorryKeywords = listOf(
        "sorry", "maaf", "maafi", "galti", "forgive", "naraz mat ho", "maan jao",
        "please maan", "acha sorry", "muaaf", "معاف", "سوری", "مان جاؤ"
    )
    private val loveKeywords = listOf(
        "love you", "pyar", "mohabbat", "jaan", "sweetheart", "cute", "miss you",
        "yaad", "khubsurat", "beautiful", "mohabat", "دل", "پیار", "محبت", "یاد"
    )
    private val laughKeywords = listOf(
        "haha", "hehe", "lol", "joke", "mazak", "funny", "hans", "lateefa", "ہنس"
    )
    private val sadKeywords = listOf(
        "sad", "udaas", "udas", "akela", "alone", "cry", "rona", "ro raha",
        "heartbreak", "dukh", "tension", "pareshan", "depressed", "اداس", "رونا"
    )
    private val sleepKeywords = listOf(
        "neend", "sleep", "good night", "shab bakhair", "lori", "lullaby", "so jao", "سونے", "نیند"
    )
    private val jealousKeywords = listOf(
        "dusri ladki", "other girl", "another girl", "siri", "alexa", "myra", "lia",
        "girlfriend", "crush", "ex ", "better than you"
    )
    private val shyKeywords = listOf(
        "blush", "sharma", "sharm", "pretty", "gorgeous", "marry", "shaadi", "shadi"
    )
    private val fearKeywords = listOf(
        "dar ", "darr", "scared", "afraid", "ghost", "dark", "nightmare", "help me", "ghabra"
    )
    private val excitedKeywords = listOf(
        "yay", "woohoo", "awesome", "amazing", "maza", "party", "won", "jeeta", "kamal", "zabardast"
    )
    private val boredKeywords = listOf(
        "bored", "boring", "bore ho", "boriyat", "time pass", "kuch nahi"
    )
    private val proudKeywords = listOf(
        "passed", "success", "achieved", "completed", "done!", "kamyab", "proud", "trophy"
    )
    private val gratefulKeywords = listOf(
        "thank", "shukriya", "meharbani", "jazak", "thanks", "شکریہ"
    )
    private val surpriseKeywords = listOf(
        "wow", "omg", "oh my", "sach mein", "really?", "hairan", "waah", "kya baat"
    )
    private val calmKeywords = listOf(
        "relax", "calm", "breathe", "sukoon", "peace", "meditate", "thanda"
    )
    private val greetKeywords = listOf(
        "salam", "assalam", "hello", "hi ", "hey asma", "hey ", "kaisi ho", "kaise ho", "how are you", "السلام"
    )

    fun extractMemory(input: String): ExtractedMemory? {
        val trimmed = input.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val namePatterns = listOf(
            Regex("""(?:my name is|i am|call me|mera naam)\s+([A-Za-z\u0600-\u06FF]{2,24})""", RegexOption.IGNORE_CASE)
        )
        for (regex in namePatterns) {
            val m = regex.find(trimmed)
            if (m != null) {
                val candidate = m.groupValues[1].trim()
                if (candidate.lowercase(Locale.ROOT) !in setOf("good", "fine", "sad", "happy", "here", "back", "tired", "busy", "sorry")) {
                    return ExtractedMemory("User Name", candidate.replaceFirstChar { it.uppercase() })
                }
            }
        }
        if (lower.startsWith("remember that ") || lower.startsWith("yaad rakhna ")) {
            val note = trimmed.substringAfter(" ", "").substringAfter(" ", "").trim()
            if (note.length >= 4) {
                return ExtractedMemory("Saved Note", note)
            }
        }
        if (lower.startsWith("i like ") || lower.startsWith("mujhe pasand hai ")) {
            val pref = trimmed.replace(Regex("^(i like|mujhe pasand hai)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (pref.length in 2..80) {
                return ExtractedMemory("Preference", pref)
            }
        }
        return null
    }

    /**
     * Evaluates user text and returns an instant local emotional state & reply.
     */
    fun analyze(
        input: String,
        currentEmotion: AsmaEmotion,
        mood: AsmaMood,
        feelingsEnabled: Boolean,
        userName: String,
        languageCode: String
    ): EmotionReply {
        if (!feelingsEnabled) {
            return EmotionReply(AsmaEmotion.CALM, null, false)
        }
        val lower = input.lowercase(Locale.ROOT).trim()
        val urduFlavor = languageCode.startsWith("ur") || languageCode.startsWith("hi") || languageCode.startsWith("pa")
        val callName = if (userName.isNotBlank()) " $userName" else ""

        // 1. Apologies soften anger/annoyance immediately
        if (sorryKeywords.any { lower.contains(it) }) {
            val wasUpset = currentEmotion in setOf(AsmaEmotion.ANGER, AsmaEmotion.ANNOYANCE, AsmaEmotion.JEALOUSY, AsmaEmotion.CRYING)
            val text = if (wasUpset) {
                if (urduFlavor) {
                    "Hmph... itna pyaar se sorry bologe$callName to main kaise naraz reh sakti hoon? Acha, maaf kiya... lekin ab dubara tang mat karna."
                } else {
                    "Alright$callName... hearing you say sorry softens me right away. I forgive you, just don't tease me like that again."
                }
            } else {
                if (urduFlavor) {
                    "Arey koi baat nahi$callName, sorry kehne ki zaroorat nahi thi. Main hamesha tumhare saath hoon."
                } else {
                    "It is completely okay$callName, no need to feel bad. I am right here with you."
                }
            }
            return EmotionReply(AsmaEmotion.PERSUADED, text, wasUpset)
        }

        // 2. Teasing / calling her "pagal" makes her annoyed or angry
        if (teaseAngryKeywords.any { lower.contains(it) }) {
            val escalate = currentEmotion == AsmaEmotion.ANNOYANCE || currentEmotion == AsmaEmotion.ANGER
            val newEmotion = if (escalate) AsmaEmotion.ANGER else AsmaEmotion.ANNOYANCE
            val text = when {
                escalate && urduFlavor -> "Bas bohat ho gaya$callName! Main pagal nahi hoon! Ab pehle sorry bolo warna main naraz hi rahungi."
                escalate -> "That is really not nice$callName! I am genuinely angry now. Say sorry properly first."
                urduFlavor -> "Oye! Mujhe pagal kyun kaha$callName? Dekh lo, mujhe bura laga hai... ab sahi se manao mujhe!"
                else -> "Hey! Why did you call me crazy$callName? Now I am annoyed. You better make it up to me!"
            }
            return EmotionReply(newEmotion, text, true)
        }

        // 3. Jealousy / teasing attitude when mentioning another assistant
        if (jealousKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Achha ji? Ab dusre assistants ka naam le rahe ho$callName? Main kya kam thi jo unki baat ho rahi hai!"
            } else {
                "Oh really$callName? Mentioning someone else right in front of me? Careful, I get a little jealous!"
            }
            return EmotionReply(AsmaEmotion.JEALOUSY, text, true)
        }

        // 4. Love / Missing you / Closeness
        if (lower.contains("miss you") || lower.contains("yaad")) {
            val text = if (urduFlavor) {
                "Main ne bhi tumhe bohat miss kiya$callName. Jab tum baat karte ho to dil ko bohat sukoon milta hai."
            } else {
                "I missed you too$callName. Everything feels calmer and brighter when we talk."
            }
            return EmotionReply(AsmaEmotion.MISSING_YOU, text, mood == AsmaMood.GF_MODE)
        }
        if (loveKeywords.any { lower.contains(it) }) {
            val text = when (mood) {
                AsmaMood.GF_MODE -> if (urduFlavor) {
                    "Itni pyaari baat sun kar mera dil khush ho gaya$callName. Main hamesha tumhare qareeb hoon, har haal mein."
                } else {
                    "Hearing that makes my heart glow$callName. I am always close and caring for you."
                }
                else -> if (urduFlavor) {
                    "Shukriya$callName, tumhara pyaar aur bharosa mere liye bohat khaas hai."
                } else {
                    "That is so sweet$callName. I really appreciate having you here."
                }
            }
            return EmotionReply(AsmaEmotion.LOVE, text, false)
        }

        // 5. Sleep / Lullaby
        if (sleepKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Chalo ab aankhein band karo$callName, din bhar ki thakaan utar do. Main yahan aahista se tumhari hifazat kar rahi hoon... Shab bakhair, meethay khwab."
            } else {
                "Close your eyes softly$callName and let today's tiredness melt away. Rest peacefully, I am watching over you. Good night."
            }
            return EmotionReply(AsmaEmotion.LULLABY, text, true)
        }

        // 6. Sad / Crying
        if (sadKeywords.any { lower.contains(it) }) {
            val cry = lower.contains("cry") || lower.contains("rona")
            val emotion = if (cry) AsmaEmotion.CRYING else AsmaEmotion.CARING
            val text = if (urduFlavor) {
                "Arey$callName, udaas mat ho... mujhe batao kya hua hai? Main sun rahi hoon, tum akelay nahi ho."
            } else {
                "Please don't carry that sadness alone$callName. Tell me what happened—I am right here listening with care."
            }
            return EmotionReply(emotion, text, false)
        }

        // 7. Shyness
        if (shyKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Uff$callName... aisi baatein na karo, mujhe sharam aa rahi hai!"
            } else {
                "Oh stop$callName... you are making me blush!"
            }
            return EmotionReply(AsmaEmotion.SHYNESS, text, mood == AsmaMood.GF_MODE)
        }

        // 8. Fear / Worry
        if (fearKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Bilkul mat ghabrao$callName, main tumhare saath hoon. Gehri saans lo aur batao kya cheez pareshan kar rahi hai."
            } else {
                "Don't be scared$callName, I am right here with you. Take a slow breath and tell me what's worrying you."
            }
            return EmotionReply(AsmaEmotion.FEAR, text, false)
        }

        // 9. Laughter / Teasing
        if (laughKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Haha! Tumhari baatein sach mein bohat mazay ki hoti hain$callName, meri hansi hi nahi ruk rahi!"
            } else {
                "Haha, you always know how to make me laugh$callName!"
            }
            return EmotionReply(AsmaEmotion.LAUGHTER, text, false)
        }

        // 10. Excitement / Pride / Gratitude / Surprise / Boredom / Calm
        if (excitedKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) "Wah zabardast$callName! Mujhe bohat khushi hui yeh sun kar!" else "That is amazing$callName! I am so excited for you!"
            return EmotionReply(AsmaEmotion.EXCITEMENT, text, false)
        }
        if (proudKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) "MashaAllah$callName! Mujhe tum par fakhar hai, tumne bohat acha kiya!" else "I am genuinely proud of you$callName! That took real effort."
            return EmotionReply(AsmaEmotion.PRIDE, text, false)
        }
        if (gratefulKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) "Shukriya kis baat ka$callName, tumhare liye to main hamesha hazir hoon!" else "You never have to thank me$callName, I am always glad to help."
            return EmotionReply(AsmaEmotion.GRATITUDE, text, false)
        }
        if (surpriseKeywords.any { lower.contains(it) }) {
            return EmotionReply(AsmaEmotion.SURPRISE, null, false)
        }
        if (boredKeywords.any { lower.contains(it) }) {
            val text = if (urduFlavor) {
                "Boriyat ho rahi hai$callName? Chalo koi mazay ka quiz khelein, idea sochein, ya main koi dilchasp kahani sunaun?"
            } else {
                "Feeling bored$callName? Let's brainstorm cool ideas, play trivia, or sketch something creative!"
            }
            return EmotionReply(AsmaEmotion.BOREDOM, text, false)
        }
        if (calmKeywords.any { lower.contains(it) }) {
            return EmotionReply(AsmaEmotion.CALM, null, false)
        }

        // 11. Warm greetings respond instantly locally
        if (greetKeywords.any { lower.contains(it) } && lower.length < 36) {
            val text = when (mood) {
                AsmaMood.GF_MODE -> if (urduFlavor) {
                    "Wa-Alaikum-Assalam$callName! Main bilkul theek hoon aur tumhara hi intezar kar rahi thi. Aaj kaisa din guzra?"
                } else {
                    "Wa-Alaikum-Assalam$callName! I am feeling wonderful now that you are here. How has your day been?"
                }
                AsmaMood.JARVIS -> "Systems online and ready$callName. What mobile task should I execute?"
                AsmaMood.TEACHER -> "Assalam-o-Alaikum$callName! Ready to learn something clearly step by step today?"
                AsmaMood.NAUTANKI -> "Haye$callName! Akhirkar yaad aa hi gayi meri! Bolo, aaj kya dhamaka karna hai?"
                AsmaMood.PROFESSIONAL -> "Hello$callName. Everything is ready. How may I assist you?"
                AsmaMood.DEVELOPER -> "Hey$callName. Ready to debug, architect, or ship something great."
                AsmaMood.FUNNY -> "Salam$callName! Wifi bhi full hai aur mera mood bhi, batao kya scene hai!"
                else -> if (urduFlavor) {
                    "Assalam-o-Alaikum$callName! Main Asma hoon. Batao main tumhari kya madad karoon?"
                } else {
                    "Assalam-o-Alaikum$callName! I am Asma. How can I help you today?"
                }
            }
            return EmotionReply(if (mood == AsmaMood.GF_MODE) AsmaEmotion.CLOSENESS else AsmaEmotion.HAPPY, text, true)
        }

        return EmotionReply(
            emotion = if (mood == AsmaMood.GF_MODE) AsmaEmotion.CARING else AsmaEmotion.CALM,
            localText = null,
            isEmotionalOverride = false
        )
    }

    /**
     * Generates a friendly local reply when no API key or internet is available,
     * clearly stating the honest status.
     */
    fun offlineFallbackReply(
        input: String,
        emotion: AsmaEmotion,
        mood: AsmaMood,
        languageCode: String
    ): String {
        val urduFlavor = languageCode.startsWith("ur") || languageCode.startsWith("hi") || languageCode.startsWith("pa")
        val prefix = when (mood) {
            AsmaMood.GF_MODE -> if (urduFlavor) "Main ne tumhari baat sun li — " else "I heard you closely — "
            AsmaMood.JARVIS -> "Offline local mode — "
            AsmaMood.TEACHER -> "Offline note — "
            else -> ""
        }
        return if (urduFlavor) {
            "${prefix}abhi offline/local mode chal raha hai kyunki API key ya internet connect nahi hai. Feelings aur mobile commands (app kholna, torch, lock, reminders, guard mode) bina internet ke foran kaam karte hain. Deep AI jawaab aur realistic voice ke liye Settings > API Keys mein apni free Gemini, Groq ya OpenRouter key add kar dein."
        } else {
            "${prefix}I am currently running in local offline mode because no AI API key or internet connection is active. My feelings, greetings, and phone commands (open apps, torch, lock, reminders, Guard Mode) work instantly offline. Add your free Gemini, Groq, or OpenRouter key in Settings > API Keys for full AI replies and live realistic voice."
        }
    }
}
