package com.example

import android.app.Application
import com.example.data.local.AsmaDatabase
import com.example.data.local.AsmaPreferencesRepository
import com.example.data.local.AsmaRepository
import com.example.engine.AiClient
import com.example.engine.CommandExecutor
import com.example.engine.OfflineVoskWakeEngine
import com.example.engine.VoiceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AsmaApplication : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var database: AsmaDatabase
        private set
    lateinit var preferences: AsmaPreferencesRepository
        private set
    lateinit var repository: AsmaRepository
        private set
    lateinit var aiClient: AiClient
        private set
    lateinit var voiceEngine: VoiceEngine
        private set
    lateinit var offlineWakeEngine: OfflineVoskWakeEngine
        private set
    lateinit var commandExecutor: CommandExecutor
        private set

    override fun onCreate() {
        super.onCreate()
        installLocalCrashLogger()
        database = AsmaDatabase.getInstance(this)
        preferences = AsmaPreferencesRepository(this)
        repository = AsmaRepository(database, preferences)
        aiClient = AiClient(this)
        voiceEngine = VoiceEngine(this, aiClient, appScope)
        offlineWakeEngine = OfflineVoskWakeEngine(this)
        commandExecutor = CommandExecutor(this)
    }

    private fun installLocalCrashLogger() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val file = File(filesDir, "asma_crash_report.txt")
                val entry = "=== $stamp | Thread: ${thread.name} ===\n${throwable.stackTraceToString()}\n\n"
                val prev = if (file.exists()) file.readText().takeLast(12_000) else ""
                file.writeText(prev + entry)
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
