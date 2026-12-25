package com.example.service

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AsmaApplication
import com.example.MainActivity
import com.example.R
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Foreground overlay service for "Wake up on the SAME screen":
 * - Listens offline for "Hey Asma" / "Hi Asma" using bundled Vosk.
 * - Does NOT launch MainActivity full-screen on wake.
 * - Shows a draggable Floating Orb (or Asma's circular look photo) + a full-screen
 *   non-touchable rotating RGB Edge Glow border changing colors with state & feelings.
 * - Speaks "Kya kaam hai?" right over the current app, listens for a command, executes it,
 *   and cleanly hides the RGB edge glow when the session ends.
 */
class AsmaFloatingOrbService : Service() {

    private var windowManager: WindowManager? = null
    private var orbView: FloatingOrbOverlayView? = null
    private var edgeGlowView: RgbEdgeGlowView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentSettings: AsmaSettings = AsmaSettings()
    private var sessionActive = false
    private var currentState: String = "IDLE"

    private val hideGlowRunnable = Runnable {
        endOverlaySession()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val app = application as AsmaApplication
        app.appScope.launch {
            currentSettings = app.repository.settings.first()
            startForegroundNotification(currentSettings.wakeWord)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this@AsmaFloatingOrbService)) {
                showOrUpdateFloatingOrb(currentSettings)
                if (currentSettings.offlineWakeWordEnabled && currentSettings.wakeWordEnabled) {
                    app.offlineWakeEngine.startWakeListening(currentSettings.wakeWord) {
                        mainHandler.post { wakeOnSameScreen() }
                    }
                }
            }
            if (intent?.action == ACTION_TEST_WAKE) {
                mainHandler.post { wakeOnSameScreen() }
            }
        }
        return START_STICKY
    }

    private fun startForegroundNotification(wakeWord: String) {
        val channelId = "asma_orb_channel"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            nm.createNotificationChannel(ch)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_voice", true)
        }
        val pi = PendingIntent.getActivity(
            this,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Asma AI ready on any screen")
            .setContentText("Say \"$wakeWord\" or \"Hi Asma\" — or tap the floating orb")
            .setOngoing(true)
            .setContentIntent(pi)
            .build()

        startForeground(1001, notif)
    }

    /**
     * Wakes Asma right on the SAME screen without opening MainActivity full-screen!
     */
    private fun wakeOnSameScreen() {
        val app = application as AsmaApplication
        sessionActive = true
        setOverlayState("SPEAKING")
        if (currentSettings.floatingRgbEdgeGlowEnabled) {
            showEdgeGlow()
        }
        orbView?.setActive(true, "SPEAKING")
        app.voiceEngine.speak("Kya kaam hai?", currentSettings, AsmaEmotion.HAPPY)

        // Start listening shortly after greeting and auto-hide glow after session timeout
        mainHandler.removeCallbacks(hideGlowRunnable)
        mainHandler.postDelayed({
            if (!sessionActive) return@postDelayed
            setOverlayState("LISTENING")
            app.voiceEngine.startListening(
                languageCode = currentSettings.languageCode,
                interruptSpeaking = true,
                onResult = { spoken ->
                    handleOverlayCommand(spoken)
                },
                onError = {
                    mainHandler.postDelayed(hideGlowRunnable, 900L)
                }
            )
        }, 1450L)
        mainHandler.postDelayed(hideGlowRunnable, 14_000L)
    }

    private fun handleOverlayCommand(spoken: String) {
        val app = application as AsmaApplication
        setOverlayState("THINKING")
        app.appScope.launch {
            val triggers = app.repository.getEnabledTriggers()
            when (val res = app.commandExecutor.parseAndExecute(
                rawInput = spoken,
                guardModeActive = currentSettings.guardModeActive,
                isBossVerified = true,
                customTriggers = triggers
            )) {
                is com.example.engine.CommandResult.Executed -> {
                    setOverlayState("SPEAKING")
                    app.voiceEngine.speak(res.reply, currentSettings, res.emotion)
                }
                is com.example.engine.CommandResult.GuardModeChanged -> {
                    app.repository.updateSettings { it.copy(guardModeActive = res.enabled) }
                    currentSettings = currentSettings.copy(guardModeActive = res.enabled)
                    setOverlayState(if (res.enabled) "GUARDED" else "SPEAKING")
                    app.voiceEngine.speak(res.reply, currentSettings, AsmaEmotion.SERIOUSNESS)
                }
                is com.example.engine.CommandResult.TriggerTool -> {
                    val open = Intent(this@AsmaFloatingOrbService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("open_tool", res.toolId)
                    }
                    startActivity(open)
                }
                is com.example.engine.CommandResult.NeedsConfirmation -> {
                    val open = Intent(this@AsmaFloatingOrbService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(open)
                }
                else -> {
                    setOverlayState("SPEAKING")
                    val reply = app.aiClient.generateReply(
                        userPrompt = spoken,
                        settings = currentSettings,
                        recentMessages = emptyList(),
                        memories = emptyList(),
                        currentEmotion = AsmaEmotion.CALM
                    )
                    app.voiceEngine.speak(reply.text, currentSettings, AsmaEmotion.CALM)
                }
            }
            mainHandler.removeCallbacks(hideGlowRunnable)
            mainHandler.postDelayed(hideGlowRunnable, 4200L)
        }
    }

    private fun setOverlayState(state: String) {
        currentState = state
        edgeGlowView?.setStateColor(state)
        orbView?.setActive(sessionActive, state)
    }

    private fun endOverlaySession() {
        sessionActive = false
        currentState = "IDLE"
        orbView?.setActive(false, "IDLE")
        removeEdgeGlow()
    }

    private fun overlayType(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
    }

    private fun showEdgeGlow() {
        if (edgeGlowView != null) return
        val wm = (windowManager ?: getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        val view = RgbEdgeGlowView(this).apply { setStateColor(currentState) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        try {
            wm.addView(view, params)
            edgeGlowView = view
        } catch (_: Exception) {
        }
    }

    private fun removeEdgeGlow() {
        edgeGlowView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        edgeGlowView = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateFloatingOrb(settings: AsmaSettings) {
        val wm = (windowManager ?: getSystemService(WINDOW_SERVICE) as WindowManager).also { windowManager = it }
        orbView?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
            orbView = null
        }

        val sizeDp = settings.floatingOrbSizeDp.coerceIn(48, 92)
        val sizePx = (sizeDp * resources.displayMetrics.density).toInt()
        val lookBitmap = if (settings.floatingOverlayUseLook) {
            (ContextCompat.getDrawable(this, settings.look.imageRes) as? BitmapDrawable)?.bitmap
        } else null

        val view = FloatingOrbOverlayView(
            context = this,
            avatarBitmap = lookBitmap,
            showAuraBorder = settings.floatingAuraBorderEnabled,
            showVisualizer = settings.floatingVisualizerEnabled
        )

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 36
            y = 320
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        var lastTapTime = 0L

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        wm.updateViewLayout(view, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime < 350L) {
                            // Double-tap opens full app
                            val open = Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                putExtra("open_voice", true)
                            }
                            startActivity(open)
                        } else if (sessionActive) {
                            (application as AsmaApplication).voiceEngine.stopSpeaking()
                            endOverlaySession()
                        } else {
                            wakeOnSameScreen()
                        }
                        lastTapTime = now
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(view, params)
            orbView = view
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        removeEdgeGlow()
        orbView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        orbView = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.asma.STOP_ORB"
        const val ACTION_TEST_WAKE = "com.example.asma.TEST_WAKE"
        const val EXTRA_WAKE_WORD = "wake_word"
    }
}

/**
 * Full-screen rotating RGB Edge Glow drawn around all 4 corners/edges over any app.
 */
private class RgbEdgeGlowView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var angle = 0f
    private var palette = intArrayOf(
        Color.parseColor("#FF7EB6"),
        Color.parseColor("#FFB59D"),
        Color.parseColor("#2AC9C9"),
        Color.parseColor("#8B5CF6"),
        Color.parseColor("#FFD166"),
        Color.parseColor("#FF7EB6")
    )
    private val rect = RectF()
    private val matrix = Matrix()

    fun setStateColor(state: String) {
        palette = when (state) {
            "LISTENING" -> intArrayOf(
                Color.parseColor("#2AC9C9"),
                Color.parseColor("#FF7EB6"),
                Color.parseColor("#8B5CF6"),
                Color.parseColor("#4F7CFF"),
                Color.parseColor("#2AC9C9")
            )
            "THINKING" -> intArrayOf(
                Color.parseColor("#8B5CF6"),
                Color.parseColor("#C7B8EA"),
                Color.parseColor("#4F7CFF"),
                Color.parseColor("#8B5CF6")
            )
            "GUARDED" -> intArrayOf(
                Color.parseColor("#28C78C"),
                Color.parseColor("#2AC9C9"),
                Color.parseColor("#E8C87A"),
                Color.parseColor("#28C78C")
            )
            else -> intArrayOf(
                Color.parseColor("#FFB59D"),
                Color.parseColor("#FF7EB6"),
                Color.parseColor("#E8C87A"),
                Color.parseColor("#8B5CF6"),
                Color.parseColor("#2AC9C9"),
                Color.parseColor("#FFB59D")
            )
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val density = resources.displayMetrics.density
        val stroke = 7f * density
        val radius = 30f * density
        val shader = SweepGradient(w / 2f, h / 2f, palette, null)
        matrix.setRotate(angle, w / 2f, h / 2f)
        shader.setLocalMatrix(matrix)

        outerPaint.shader = shader
        outerPaint.strokeWidth = stroke * 2.1f
        outerPaint.alpha = 95
        rect.set(stroke, stroke, w - stroke, h - stroke)
        canvas.drawRoundRect(rect, radius, radius, outerPaint)

        paint.shader = shader
        paint.strokeWidth = stroke
        paint.alpha = 235
        rect.set(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
        canvas.drawRoundRect(rect, radius, radius, paint)

        angle = (angle + 4.5f) % 360f
        postInvalidateOnAnimation()
    }
}

/**
 * Draggable Floating Circular Orb or Asma Look avatar with optional aura border & voice pulse ring.
 */
private class FloatingOrbOverlayView(
    context: Context,
    private val avatarBitmap: Bitmap?,
    private val showAuraBorder: Boolean,
    private val showVisualizer: Boolean
) : View(context) {

    private var active = false
    private var pulsePhase = 0f
    private var ringColor = Color.parseColor("#E8C87A")
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    fun setActive(isActive: Boolean, state: String) {
        active = isActive
        ringColor = when (state) {
            "LISTENING" -> Color.parseColor("#2AC9C9")
            "THINKING" -> Color.parseColor("#8B5CF6")
            "GUARDED" -> Color.parseColor("#28C78C")
            "SPEAKING" -> Color.parseColor("#FF7EB6")
            else -> Color.parseColor("#E8C87A")
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = (minOf(width, height) / 2f) * 0.80f

        if (active && showVisualizer) {
            val pulse = 0.88f + 0.12f * kotlin.math.sin(pulsePhase).toFloat()
            ringPaint.color = ringColor
            ringPaint.alpha = 140
            ringPaint.strokeWidth = 3f * resources.displayMetrics.density
            canvas.drawCircle(cx, cy, r * 1.15f * pulse, ringPaint)
            pulsePhase += 0.22f
            postInvalidateOnAnimation()
        }

        if (avatarBitmap != null) {
            val scaled = Bitmap.createScaledBitmap(avatarBitmap, (r * 2).toInt().coerceAtLeast(1), (r * 2).toInt().coerceAtLeast(1), true)
            val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val m = Matrix()
            m.setTranslate(cx - r, cy - r)
            shader.setLocalMatrix(m)
            paint.shader = shader
            canvas.drawCircle(cx, cy, r, paint)
            paint.shader = null
        } else {
            paint.shader = android.graphics.RadialGradient(
                cx - r * 0.25f, cy - r * 0.25f, r * 1.3f,
                intArrayOf(
                    Color.parseColor("#FFE4D6"),
                    Color.parseColor("#FFB59D"),
                    Color.parseColor("#FF7EB6"),
                    Color.parseColor("#7B3FA8")
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r, paint)
            paint.shader = null
        }

        if (showAuraBorder) {
            ringPaint.color = ringColor
            ringPaint.alpha = 240
            ringPaint.strokeWidth = 2f * resources.displayMetrics.density
            canvas.drawCircle(cx, cy, r * 0.98f, ringPaint)
        }
    }
}
