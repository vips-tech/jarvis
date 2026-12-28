package com.example.jarvis

import android.app.*
import android.content.Intent
import android.os.*
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import android.widget.Toast
import java.util.Locale

class JarvisService : Service() {
    private var recognizer: SpeechRecognizer? = null
    private lateinit var speechIntent: Intent
    private var restarting = false
    private var awaitingUnlockCommandUntil = 0L
    private var lastHandledText = ""
    private var lastHandledAt = 0L

    override fun onCreate() {
        super.onCreate()
        val channelId = "jarvis_voice"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Jarvis voice assistant", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Jarvis is listening")
            .setContentText("Say ‘Jarvis’ to activate voice commands")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        startForeground(7, notification)

        speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        startRecognition()
    }

    private fun startRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition is not available on this phone", Toast.LENGTH_LONG).show()
            stopSelf(); return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { scheduleRestart() }
                override fun onError(error: Int) { scheduleRestart() }
                override fun onResults(results: Bundle?) { handle(results); scheduleRestart() }
                override fun onPartialResults(partialResults: Bundle?) { handle(partialResults) }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            try { sr.startListening(speechIntent) } catch (_: Exception) { scheduleRestart() }
        }
    }

    private fun scheduleRestart() {
        if (restarting) return
        restarting = true
        Handler(Looper.getMainLooper()).postDelayed({
            restarting = false
            if (recognizer != null) startRecognition()
        }, 700)
    }

    private fun handle(bundle: Bundle?) {
        val matches = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return
        val phrase = matches.firstOrNull()?.lowercase(Locale.ROOT) ?: return
        val now = SystemClock.elapsedRealtime()
        // Partial and final speech callbacks can contain the same words; ignore rapid duplicates.
        if (phrase == lastHandledText && now - lastHandledAt < 1800) return
        if (phrase.contains("jarvis")) {
            lastHandledText = phrase
            lastHandledAt = now
            speak("Yes Boss")
            awaitingUnlockCommandUntil = now + 10_000L
            if (phrase.contains("unlock") || phrase.contains("open phone") || phrase.contains("phone unlock")) {
                awaitingUnlockCommandUntil = 0L
                wakeAndTrySwipe()
            }
        } else if (now <= awaitingUnlockCommandUntil &&
            (phrase.contains("unlock") || phrase.contains("open phone") || phrase.contains("phone unlock"))) {
            lastHandledText = phrase
            lastHandledAt = now
            awaitingUnlockCommandUntil = 0L
            speak("Trying to unlock")
            wakeAndTrySwipe()
        }
    }

    private fun speak(message: String) {
        val tts = android.speech.tts.TextToSpeech(this) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) ttsHolder?.speak(message, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
        }
        ttsHolder = tts
    }
    private var ttsHolder: android.speech.tts.TextToSpeech? = null

    private fun wakeAndTrySwipe() {
        val i = Intent(this, WakeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        try { startActivity(i) } catch (_: Exception) {
            getSystemService(PowerManager::class.java).newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "Jarvis:Wake").acquire(1500)
        }
        Handler(Looper.getMainLooper()).postDelayed({ SwipeAccessibilityService.performUnlockSwipe() }, 900)
    }

    override fun onDestroy() {
        recognizer?.destroy(); recognizer = null
        ttsHolder?.shutdown(); ttsHolder = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?) = null
}

class WakeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 26) {
            val km = getSystemService(KeyguardManager::class.java)
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() { finish() }
                override fun onDismissCancelled() { finish() }
                override fun onDismissError() { finish() }
            })
        } else finish()
        window.decorView.postDelayed({ finish() }, 1800)
    }
}
