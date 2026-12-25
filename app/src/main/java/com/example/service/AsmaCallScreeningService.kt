package com.example.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.example.AsmaApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Real CallScreeningService for Asma AI Call Assistant.
 * Logs screened call notes locally (never blocks saved contacts automatically).
 */
@RequiresApi(Build.VERSION_CODES.N)
class AsmaCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val app = application as? AsmaApplication
        val number = callDetails.handle?.schemeSpecificPart ?: "Unknown"

        app?.appScope?.launch {
            val s = app.repository.settings.first()
            if (s.callScreeningEnabled) {
                app.repository.addMeetingNote(
                    category = "CALL",
                    title = "Screened Call • $number",
                    transcript = "Incoming call from $number screened by Asma Call Assistant.",
                    summary = "Recorded call entry. Open Call & Notes to add follow-up action items."
                )
            }
        }

        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setSilenceCall(false)
            .build()
        respondToCall(callDetails, response)
    }
}
