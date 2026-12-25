package com.example.service

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Real Android InputMethodService providing "Asma AI Voice Keyboard":
 * speak to type into any app, plus quick punctuation, backspace, space, and enter controls.
 */
class AsmaVoiceKeyboardService : InputMethodService() {

    private var recognizer: SpeechRecognizer? = null
    private var statusView: TextView? = null
    private var micButton: Button? = null
    private var listening = false

    override fun onCreateInputView(): View {
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#120B1F"))
            setPadding(dp(14), dp(12), dp(14), dp(16))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brand = TextView(this).apply {
            text = "Asma AI Voice Keyboard"
            setTextColor(Color.parseColor("#F7F4FF"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val credit = TextView(this).apply {
            text = "Made in Pakistan"
            setTextColor(Color.parseColor("#ABA0C4"))
            textSize = 11f
        }

        header.addView(brand)
        header.addView(credit)
        root.addView(header)

        statusView = TextView(this).apply {
            text = "Tap Speak to dictate directly into any app"
            setTextColor(Color.parseColor("#B794F6"))
            textSize = 12f
            setPadding(0, dp(8), 0, dp(10))
            gravity = Gravity.CENTER
        }
        root.addView(statusView)

        micButton = Button(this).apply {
            text = "Speak Now"
            setTextColor(Color.parseColor("#120B1F"))
            textSize = 15f
            isAllCaps = false
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#FFB59D"), Color.parseColor("#FF7EB6"))
            ).apply {
                cornerRadius = dp(28).toFloat()
            }
            setPadding(dp(24), dp(14), dp(24), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
            setOnClickListener {
                if (listening) stopDictation() else startDictation()
            }
        }
        root.addView(micButton)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }

        fun addKey(label: String, weight: Float = 1f, onClick: () -> Unit) {
            val btn = Button(this).apply {
                text = label
                isAllCaps = false
                setTextColor(Color.parseColor("#F7F4FF"))
                textSize = 13f
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2B1D47"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#473170"))
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(48), weight).apply {
                    setMargins(dp(3), 0, dp(3), 0)
                }
                setOnClickListener { onClick() }
            }
            row.addView(btn)
        }

        addKey("Space", 2f) { currentInputConnection?.commitText(" ", 1) }
        addKey("?") { currentInputConnection?.commitText("? ", 1) }
        addKey(".") { currentInputConnection?.commitText(". ", 1) }
        addKey("Del") { currentInputConnection?.deleteSurroundingText(1, 0) }
        addKey("Send") {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        root.addView(row)
        return root
    }

    private fun startDictation() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusView?.text = "Speech recognizer unavailable on this device"
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        listening = true
                        micButton?.text = "Listening... Tap to Stop"
                        statusView?.text = "Speak clearly in Urdu or English..."
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        listening = false
                        micButton?.text = "Speak Now"
                    }

                    override fun onError(error: Int) {
                        listening = false
                        micButton?.text = "Speak Now"
                        statusView?.text = "Didn't catch that. Tap Speak Now again."
                    }

                    override fun onResults(results: Bundle?) {
                        listening = false
                        micButton?.text = "Speak Now"
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()?.trim().orEmpty()
                        if (text.isNotBlank()) {
                            currentInputConnection?.commitText("$text ", 1)
                            statusView?.text = "Typed: $text"
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotBlank()) statusView?.text = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            statusView?.text = "Enable Microphone permission in Settings"
        }
    }

    private fun stopDictation() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        listening = false
        micButton?.text = "Speak Now"
    }

    override fun onDestroy() {
        recognizer?.destroy()
        super.onDestroy()
    }
}
