package com.example.engine

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import com.example.data.local.TriggerEntity
import com.example.data.model.AsmaEmotion
import com.example.data.model.ConfirmationActionType
import com.example.data.model.PendingConfirmation
import com.example.service.AsmaAccessibilityService
import com.example.service.AsmaGuardAdminReceiver
import java.net.URLEncoder
import java.util.Locale

sealed class CommandResult {
    data object NotACommand : CommandResult()
    data class Executed(val reply: String, val emotion: AsmaEmotion = AsmaEmotion.CALM, val lockAfterSpeak: Boolean = false) : CommandResult()
    data class NeedsConfirmation(val confirmation: PendingConfirmation, val reply: String) : CommandResult()
    data class GuardModeChanged(val enabled: Boolean, val reply: String, val lockNow: Boolean = false) : CommandResult()
    data class TriggerTool(val toolId: String, val reply: String) : CommandResult()
}

class CommandExecutor(private val context: Context) {

    private var torchOn = false

    fun parseAndExecute(
        rawInput: String,
        guardModeActive: Boolean,
        isBossVerified: Boolean,
        customTriggers: List<TriggerEntity>
    ): CommandResult {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.ROOT)

        // 1. Check Guard Mode deactivation FIRST
        val disableGuardPhrases = listOf(
            "guard mode off", "turn off guard", "i am back", "main wapas aa gaya",
            "main aa gaya", "unlock guard", "stop guarding", "guard band"
        )
        if (guardModeActive && disableGuardPhrases.any { lower.contains(it) }) {
            return if (isBossVerified) {
                CommandResult.GuardModeChanged(
                    enabled = false,
                    reply = "Welcome back, boss! Guard Mode is now turned off."
                )
            } else {
                lockPhoneNow()
                CommandResult.Executed(
                    reply = "Tum mere boss nahi ho, tum ye nahi kar sakte.",
                    emotion = AsmaEmotion.SERIOUSNESS,
                    lockAfterSpeak = true
                )
            }
        }

        // 2. While Guard Mode is active, block ANY phone command from non-boss!
        if (guardModeActive && !isBossVerified) {
            lockPhoneNow()
            return CommandResult.Executed(
                reply = "Tum mere boss nahi ho, tum ye nahi kar sakte.",
                emotion = AsmaEmotion.ANGER,
                lockAfterSpeak = true
            )
        }

        // 3. Guard Mode activation phrase
        val enableGuardPhrases = listOf(
            "take care of my phone", "guard mode on", "guard my phone",
            "phone ka khayal rakhna", "mere phone ka khayal rakho", "phone ka khayal rakho",
            "washroom se", "washroom", "protect my phone", "hifazat"
        )
        if (enableGuardPhrases.any { lower.contains(it) }) {
            return CommandResult.GuardModeChanged(
                enabled = true,
                reply = "Ji boss, main aapke phone ka poora khayal rakhungi. Guard Mode active hai!"
            )
        }

        // 4. Sensitive action gate (payments, money transfers, deleting)
        val sensitiveKeywords = listOf(
            "send money", "transfer money", "pay ", "easypaisa", "jazzcash",
            "bank transfer", "delete all", "factory reset", "paise bhejo", "payment"
        )
        if (sensitiveKeywords.any { lower.contains(it) }) {
            return CommandResult.NeedsConfirmation(
                confirmation = PendingConfirmation(
                    id = "sens_${System.currentTimeMillis()}",
                    title = "Confirm Sensitive Action",
                    detail = "Asma paused before: \"$text\". Please confirm carefully before continuing.",
                    actionType = ConfirmationActionType.SENSITIVE_ACTION,
                    body = text
                ),
                reply = "This looks sensitive (payment or deletion). Please confirm first on screen before I proceed."
            )
        }

        // 5. User-defined custom Auto Triggers
        customTriggers.firstOrNull { lower.contains(it.phrase.lowercase(Locale.ROOT)) }?.let { trig ->
            return when (trig.actionType) {
                "TORCH_ON" -> setTorch(true)
                "TORCH_OFF" -> setTorch(false)
                "LOCK" -> executeLockCommand()
                "OPEN_APP" -> openAppByName(trig.actionPayload)
                "GUARD_MODE" -> CommandResult.GuardModeChanged(true, "Trigger activated: Guard Mode is now on!")
                else -> CommandResult.Executed(trig.actionPayload.ifBlank { "Trigger executed!" }, AsmaEmotion.HAPPY)
            }
        }

        // 6. Lock phone ("mobile band kar do")
        val lockKeywords = listOf(
            "mobile band kar do", "phone band kar do", "lock phone", "lock my phone",
            "lock the phone", "screen lock", "mobile lock", "phone lock"
        )
        if (lockKeywords.any { lower.contains(it) }) {
            return executeLockCommand()
        }

        // 7. Flashlight / Torch
        if (lower.contains("torch on") || lower.contains("flashlight on") || lower.contains("flash on") || lower.contains("torch jala")) {
            return setTorch(true)
        }
        if (lower.contains("torch off") || lower.contains("flashlight off") || lower.contains("flash off") || lower.contains("torch band")) {
            return setTorch(false)
        }

        // 8. Screenshot
        if (lower.contains("screenshot") || lower.contains("screen shot")) {
            val ok = AsmaAccessibilityService.instance?.takeScreenShotCompat() ?: false
            return CommandResult.Executed(
                reply = if (ok) "Taking a screenshot now." else "Enable Asma AI Screen Control in Settings > Phone Control so I can take screenshots.",
                emotion = if (ok) AsmaEmotion.HAPPY else AsmaEmotion.CALM
            )
        }

        // 9. Read screen / scroll / tap / type via Accessibility
        if (lower.contains("read screen") || lower.contains("read my screen") || lower.contains("screen parho")) {
            val screenText = AsmaAccessibilityService.instance?.readVisibleScreenText()
            return if (!screenText.isNullOrBlank()) {
                CommandResult.Executed("Here is what I see on screen: ${screenText.take(360)}", AsmaEmotion.CALM)
            } else {
                CommandResult.Executed("Please enable Asma AI Screen Control in Settings > Phone Control so I can read the screen.", AsmaEmotion.CALM)
            }
        }
        if (lower.contains("scroll down") || lower.contains("neeche scroll")) {
            val ok = AsmaAccessibilityService.instance?.scrollScreen(forward = true) ?: false
            return CommandResult.Executed(if (ok) "Scrolled down." else "Enable Asma AI Screen Control first to scroll.", AsmaEmotion.CALM)
        }
        if (lower.contains("scroll up") || lower.contains("upar scroll")) {
            val ok = AsmaAccessibilityService.instance?.scrollScreen(forward = false) ?: false
            return CommandResult.Executed(if (ok) "Scrolled up." else "Enable Asma AI Screen Control first to scroll.", AsmaEmotion.CALM)
        }
        if (lower.contains("go back") || lower.contains("peeche jao") || lower == "back") {
            val ok = AsmaAccessibilityService.instance?.goBackCompat() ?: false
            return CommandResult.Executed(if (ok) "Went back." else "Enable Screen Control first to press Back.", AsmaEmotion.CALM)
        }
        if (lower.contains("swipe right")) {
            val ok = AsmaAccessibilityService.instance?.swipeHorizontal(leftToRight = true) ?: false
            return CommandResult.Executed(if (ok) "Swiped right." else "Enable Screen Control first to swipe.", AsmaEmotion.CALM)
        }
        if (lower.contains("swipe left")) {
            val ok = AsmaAccessibilityService.instance?.swipeHorizontal(leftToRight = false) ?: false
            return CommandResult.Executed(if (ok) "Swiped left." else "Enable Screen Control first to swipe.", AsmaEmotion.CALM)
        }

        // 9b. Volume & System Connectivity Toggles (MYRA-style Android controls)
        if (lower.contains("volume up") || lower.contains("awaaz tez") || lower.contains("increase volume")) {
            adjustVolume(up = true)
            return CommandResult.Executed("Turned media volume up.", AsmaEmotion.HAPPY)
        }
        if (lower.contains("volume down") || lower.contains("awaaz kam") || lower.contains("decrease volume")) {
            adjustVolume(up = false)
            return CommandResult.Executed("Turned media volume down.", AsmaEmotion.CALM)
        }
        if (lower.contains("mute") || lower.contains("silent")) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            am?.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, 0, android.media.AudioManager.FLAG_SHOW_UI)
            return CommandResult.Executed("Media volume muted.", AsmaEmotion.CALM)
        }
        if (lower.contains("wifi") || lower.contains("wi-fi")) {
            openSystemSetting(android.provider.Settings.ACTION_WIFI_SETTINGS)
            return CommandResult.Executed("Opened Wi-Fi controls.", AsmaEmotion.CALM)
        }
        if (lower.contains("bluetooth")) {
            openSystemSetting(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
            return CommandResult.Executed("Opened Bluetooth controls.", AsmaEmotion.CALM)
        }
        if (lower.contains("airplane") || lower.contains("flight mode")) {
            openSystemSetting(android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            return CommandResult.Executed("Opened Airplane Mode settings.", AsmaEmotion.CALM)
        }
        if (lower.contains("brightness")) {
            openSystemSetting(android.provider.Settings.ACTION_DISPLAY_SETTINGS)
            return CommandResult.Executed("Opened Display & Brightness controls.", AsmaEmotion.CALM)
        }
        if (lower.startsWith("tap ") || lower.startsWith("click ")) {
            val label = text.substringAfter(" ").trim()
            val ok = AsmaAccessibilityService.instance?.tapTextOnScreen(label) ?: false
            return CommandResult.Executed(
                if (ok) "Tapped \"$label\" on screen." else "Could not tap \"$label\". Make sure Screen Control is enabled and the label is visible.",
                AsmaEmotion.CALM
            )
        }
        if (lower.startsWith("type ") || lower.startsWith("write on screen ")) {
            val toType = text.replace(Regex("^(type|write on screen)\\s+", RegexOption.IGNORE_CASE), "").trim()
            val ok = AsmaAccessibilityService.instance?.typeTextIntoFocusedField(toType) ?: false
            return CommandResult.Executed(
                if (ok) "Typed \"$toType\"." else "Open a text field and enable Screen Control so I can type for you.",
                AsmaEmotion.CALM
            )
        }

        // 10. Play song / video on YouTube
        if (lower.startsWith("play ") || (lower.contains("youtube") && (lower.contains("chalao") || lower.contains("song") || lower.contains("video")))) {
            val query = text
                .replace(Regex("^(play|chalao)\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+on\\s+youtube$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (query.isNotBlank() && query.lowercase(Locale.ROOT) != "youtube") {
                return openYouTubeSearch(query)
            }
        }

        // 11. Maps navigation / search
        if (lower.startsWith("open map") || lower.startsWith("navigate to ") || lower.startsWith("directions to ") || lower.contains("on maps")) {
            val query = text
                .replace(Regex("^(open maps?|navigate to|directions to|search)\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+on\\s+maps?$", RegexOption.IGNORE_CASE), "")
                .trim()
            return openMaps(query)
        }

        // 12. Call by contact name
        if (lower.startsWith("call ") || lower.endsWith(" ko call karo") || lower.endsWith(" ko phone karo")) {
            val contactName = text
                .replace(Regex("^call\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+ko\\s+(call|phone)\\s+karo$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (contactName.isNotBlank()) return dialContactByName(contactName)
        }

        // 13. Send WhatsApp (confirm before sending!)
        if (lower.contains("whatsapp")) {
            val match = Regex("""(?:message|send|likho)\s+(.+?)\s+(?:to|ko)\s+(.+)""", RegexOption.IGNORE_CASE).find(text)
            val body = match?.groupValues?.get(1)?.trim().orEmpty()
            val target = match?.groupValues?.get(2)?.replace(Regex("on\\s+whatsapp", RegexOption.IGNORE_CASE), "")?.trim().orEmpty()
            if (body.isNotBlank()) {
                return CommandResult.NeedsConfirmation(
                    confirmation = PendingConfirmation(
                        id = "wa_${System.currentTimeMillis()}",
                        title = "Confirm WhatsApp Message",
                        detail = "To: ${target.ifBlank { "Choose in WhatsApp" }}\nMessage: \"$body\"",
                        actionType = ConfirmationActionType.SEND_WHATSAPP,
                        target = target,
                        body = body
                    ),
                    reply = "I drafted your WhatsApp message. Please confirm before I open WhatsApp to send it."
                )
            }
        }

        // 14. Send SMS (confirm before sending!)
        if (lower.contains("send sms") || lower.startsWith("sms ") || lower.startsWith("text ")) {
            val match = Regex("""(?:send sms|sms|text)\s+(.+?)\s+(?:to|ko)\s+(.+)""", RegexOption.IGNORE_CASE).find(text)
            val body = match?.groupValues?.get(1)?.trim() ?: text.substringAfter(" ").trim()
            val target = match?.groupValues?.get(2)?.trim().orEmpty()
            if (body.isNotBlank()) {
                return CommandResult.NeedsConfirmation(
                    confirmation = PendingConfirmation(
                        id = "sms_${System.currentTimeMillis()}",
                        title = "Confirm SMS",
                        detail = "To: ${target.ifBlank { "Enter number" }}\nMessage: \"$body\"",
                        actionType = ConfirmationActionType.SEND_SMS,
                        target = target,
                        body = body
                    ),
                    reply = "Please confirm this SMS before I send it."
                )
            }
        }

        // 15. Smart tool shortcuts (Developer Mode, Whiteboard, Sketch, Mission, Target, SOS)
        if (lower.contains("developer mode") || lower.contains("website banao") || lower.contains("app banao") ||
            lower.contains("cafe ki") || lower.contains("build website") || lower.contains("code likho")) {
            return CommandResult.TriggerTool("dev_mode", "Developer Mode ON! Opening the Live 3D Forge now.")
        }
        if (lower.contains("whiteboard") || lower.startsWith("solve ") || lower.contains("math question")) {
            return CommandResult.TriggerTool("whiteboard", "Opening Whiteboard Teacher — let's solve it step by step.")
        }
        if (lower.contains("sos") || lower.contains("emergency")) {
            return CommandResult.TriggerTool("sos", "Opening SOS Emergency & Profile.")
        }
        if (lower.contains("crash report") || lower.contains("diagnostic")) {
            return CommandResult.TriggerTool("crash_report", "Opening local Crash Report.")
        }
        if (lower.contains("set alarm") || lower.contains("alarm laga")) {
            val nums = Regex("\\d+").findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
            val hour = (nums.getOrNull(0) ?: 7).coerceIn(0, 23)
            val min = (nums.getOrNull(1) ?: 0).coerceIn(0, 59)
            return setAlarm(hour, min, "Asma Alarm")
        }
        if (lower.contains("set timer") || lower.contains("timer laga")) {
            val mins = Regex("\\d+").find(text)?.value?.toIntOrNull()?.coerceAtLeast(1) ?: 5
            return setTimer(mins * 60, "Asma Timer")
        }
        if (lower.contains("read clipboard") || lower.contains("clipboard")) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
            return CommandResult.Executed(
                if (clipText.isNotBlank()) "Your clipboard says: ${clipText.take(240)}" else "Your clipboard is empty.",
                AsmaEmotion.CALM
            )
        }
        if (lower.contains("change wallpaper") || lower.contains("wallpaper badlo")) {
            openSystemSetting(Intent.ACTION_SET_WALLPAPER)
            return CommandResult.Executed("Opened wallpaper picker. You can also set your Asma Look as wallpaper inside Settings.", AsmaEmotion.HAPPY)
        }
        if (lower.contains("sketch board") || lower.contains("draw")) {
            return CommandResult.TriggerTool("sketch", "Opening your Sketch Board!")
        }
        if (lower.contains("mission mode")) {
            return CommandResult.TriggerTool("mission", "Opening Mission Mode.")
        }
        if (lower.contains("target mode")) {
            return CommandResult.TriggerTool("target", "Opening Target Mode.")
        }

        // 16. Open app by name ("open youtube", "youtube kholo", etc.)
        if (lower.startsWith("open ") || lower.endsWith(" kholo") || lower.endsWith(" open karo")) {
            val appName = text
                .replace(Regex("^open\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+(kholo|open karo)$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (appName.isNotBlank()) return openAppByName(appName)
        }

        return CommandResult.NotACommand
    }

    fun executeConfirmedAction(confirmation: PendingConfirmation): String {
        return when (confirmation.actionType) {
            ConfirmationActionType.SEND_WHATSAPP -> openWhatsAppMessage(confirmation.target, confirmation.body)
            ConfirmationActionType.SEND_SMS -> sendSmsMessage(confirmation.target, confirmation.body)
            ConfirmationActionType.LOCK_PHONE -> {
                val ok = lockPhoneNow()
                if (ok) "Phone locked." else "Enable Device Admin or Screen Control in Settings to lock the phone."
            }
            ConfirmationActionType.SENSITIVE_ACTION -> "Confirmed locally. Please complete sensitive payments/deletions directly in the target app for your safety."
            ConfirmationActionType.DELETE_CHAT -> "Chat history cleared."
        }
    }

    private fun executeLockCommand(): CommandResult {
        val ok = lockPhoneNow()
        return if (ok) {
            CommandResult.Executed("Locking your phone now.", AsmaEmotion.CALM, lockAfterSpeak = false)
        } else {
            CommandResult.Executed(
                "To lock the phone by voice, enable Asma AI Screen Control (Accessibility) or Guard Lock (Device Admin) in Settings > Phone Control.",
                AsmaEmotion.CALM
            )
        }
    }

    fun lockPhoneNow(): Boolean {
        if (AsmaAccessibilityService.instance?.lockDeviceCompat() == true) return true
        return try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            val admin = ComponentName(context, AsmaGuardAdminReceiver::class.java)
            if (dpm != null && dpm.isAdminActive(admin)) {
                dpm.lockNow()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun setTorch(enable: Boolean): CommandResult {
        return try {
            val cam = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cam.cameraIdList.firstOrNull { id ->
                cam.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (torchCameraId == null) {
                CommandResult.Executed("No flashlight was detected on this device.", AsmaEmotion.SORRY)
            } else {
                cam.setTorchMode(torchCameraId, enable)
                torchOn = enable
                CommandResult.Executed(
                    if (enable) "Flashlight turned on." else "Flashlight turned off.",
                    AsmaEmotion.HAPPY
                )
            }
        } catch (_: Exception) {
            CommandResult.Executed("Could not toggle flashlight right now. Check camera permission.", AsmaEmotion.SORRY)
        }
    }

    fun isTorchOn(): Boolean = torchOn

    fun openAppByName(query: String): CommandResult {
        val pm = context.packageManager
        val qLower = query.lowercase(Locale.ROOT)
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveList = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)

        val match = resolveList.firstOrNull {
            it.loadLabel(pm).toString().equals(query, ignoreCase = true)
        } ?: resolveList.firstOrNull {
            it.loadLabel(pm).toString().lowercase(Locale.ROOT).contains(qLower) ||
                it.activityInfo.packageName.lowercase(Locale.ROOT).contains(qLower)
        }

        return if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                CommandResult.Executed("Opening ${match.loadLabel(pm)} for you.", AsmaEmotion.HAPPY)
            } else {
                CommandResult.Executed("Found ${match.loadLabel(pm)}, but couldn't launch it.", AsmaEmotion.SORRY)
            }
        } else {
            CommandResult.Executed("I couldn't find an app named \"$query\" on this phone.", AsmaEmotion.CALM)
        }
    }

    private fun openYouTubeSearch(query: String): CommandResult {
        return try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            CommandResult.Executed("Playing \"$query\" on YouTube.", AsmaEmotion.EXCITEMENT)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=${URLEncoder.encode(query, "UTF-8")}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(webIntent)
                CommandResult.Executed("Searching \"$query\" on YouTube.", AsmaEmotion.HAPPY)
            } catch (_: Exception) {
                CommandResult.Executed("YouTube is not installed on this device.", AsmaEmotion.CALM)
            }
        }
    }

    private fun openMaps(query: String): CommandResult {
        val uri = if (query.isBlank()) Uri.parse("geo:0,0") else Uri.parse("geo:0,0?q=${URLEncoder.encode(query, "UTF-8")}")
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            CommandResult.Executed(if (query.isBlank()) "Opening Maps." else "Showing \"$query\" on Maps.", AsmaEmotion.HAPPY)
        } catch (_: Exception) {
            CommandResult.Executed("Maps app is not available on this phone.", AsmaEmotion.CALM)
        }
    }

    private fun dialContactByName(contactName: String): CommandResult {
        val phone = lookupContactNumber(contactName)
        return if (phone != null) {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(dialIntent)
            CommandResult.Executed("Opening dialer for $contactName ($phone).", AsmaEmotion.HAPPY)
        } else {
            CommandResult.Executed("I couldn't find \"$contactName\" in contacts. Check Contacts permission in Settings > Phone Control.", AsmaEmotion.CALM)
        }
    }

    fun lookupContactNumber(name: String): String? {
        return try {
            val cr = context.contentResolver
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(1) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openWhatsAppMessage(target: String, body: String): String {
        val phone = if (target.isNotBlank()) lookupContactNumber(target) else null
        val encoded = URLEncoder.encode(body, "UTF-8")
        val uri = if (phone != null) {
            val digits = phone.replace(Regex("[^0-9]"), "")
            Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$encoded")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        }
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "Opened WhatsApp with your drafted message. Press Send to finish."
        } catch (_: Exception) {
            "WhatsApp is not installed on this device."
        }
    }

    private fun sendSmsMessage(target: String, body: String): String {
        val number = lookupContactNumber(target) ?: target.replace(Regex("[^0-9+]"), "")
        return if (number.length >= 6) {
            try {
                @Suppress("DEPRECATION")
                SmsManager.getDefault().sendTextMessage(number, null, body, null, null)
                "SMS sent to $number."
            } catch (_: Exception) {
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
                    putExtra("sms_body", body)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(smsIntent)
                "Opened SMS app with your message ready to send."
            }
        } else {
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(smsIntent)
            "Please pick the recipient number in your SMS app and tap send."
        }
    }

    fun adjustVolume(up: Boolean) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
        val dir = if (up) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, dir, android.media.AudioManager.FLAG_SHOW_UI)
    }

    fun openSystemSetting(action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): CommandResult {
        return try {
            val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
                putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
                putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            CommandResult.Executed("Alarm set for ${String.format(Locale.US, "%02d:%02d", hour, minute)}.", AsmaEmotion.HAPPY)
        } catch (_: Exception) {
            CommandResult.Executed("No clock app found to set alarm.", AsmaEmotion.SORRY)
        }
    }

    private fun setTimer(seconds: Int, label: String): CommandResult {
        return try {
            val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(android.provider.AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label)
                putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            CommandResult.Executed("Timer started for ${seconds / 60} minute(s).", AsmaEmotion.HAPPY)
        } catch (_: Exception) {
            CommandResult.Executed("No clock app found to set timer.", AsmaEmotion.SORRY)
        }
    }
}
