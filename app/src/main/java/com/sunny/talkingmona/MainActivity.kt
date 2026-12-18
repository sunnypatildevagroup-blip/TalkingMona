package com.sunny.talkingmona

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.View
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var image: ImageView
    private lateinit var status: TextView
    private lateinit var face: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ready = false
    private var listening = false
    private var speaking = false
    private var animation: AnimatorSet? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.navigationBarColor = Color.BLACK

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)

        image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(assets.open("mona.jpg").use {
                BitmapFactory.decodeStream(it)
            })
        }
        root.addView(image, FrameLayout.LayoutParams(-1, -1))

        face = TextView(this).apply {
            text = "😊"
            textSize = 48f
            gravity = Gravity.CENTER
            setShadowLayer(12f, 0f, 3f, Color.BLACK)
        }
        root.addView(face, FrameLayout.LayoutParams(-1, 110, Gravity.TOP))

        status = TextView(this).apply {
            text = "Mona aa gayi! ❤️"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(16, 22, 16, 30)
            setBackgroundColor(0x77000000)
        }
        root.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))

        setContentView(root)
        tts = TextToSpeech(this, this)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 100)
        }
    }

    override fun onInit(result: Int) {
        if (result != TextToSpeech.SUCCESS) {
            status.text = "Voice start nahi hui!"
            return
        }

        tts?.language = Locale("hi", "IN")
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                runOnUiThread {
                    speaking = true
                    status.text = "Mona bol rahi hai 😂"
                    startFaceAnimation()
                }
            }

            override fun onDone(id: String?) {
                runOnUiThread {
                    speaking = false
                    stopFaceAnimation()
                    face.text = "😏"
                    status.text = "Aur bolo Sunny! ❤️"
                    listenAgain()
                }
            }

            override fun onError(id: String?) {
                runOnUiThread {
                    speaking = false
                    stopFaceAnimation()
                    listenAgain()
                }
            }
        })

        ready = true
        startMona()
    }

    private fun startFaceAnimation() {
        stopFaceAnimation()
        val zoom = ObjectAnimator.ofFloat(image, View.SCALE_X, 1f, 1.035f, 1f)
        val bounce = ObjectAnimator.ofFloat(image, View.SCALE_Y, 1f, 0.97f, 1f)
        animation = AnimatorSet().apply {
            playTogether(zoom, bounce)
            duration = 350
            start()
        }
        face.text = "😜"
        animation?.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animator: android.animation.Animator) {
                if (speaking) startFaceAnimation()
            }
        })
    }

    private fun stopFaceAnimation() {
        animation?.cancel()
        animation = null
        if (::image.isInitialized) {
            image.scaleX = 1f
            image.scaleY = 1f
        }
    }

    private fun startMona() {
        if (!ready || isFinishing) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) return

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition available nahi hai."
            return
        }

        if (speech == null) {
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    face.text = "👂"
                    status.text = "Haan Sunny, bolo! ❤️"
                }

                override fun onBeginningOfSpeech() {
                    status.text = "Sun rahi hoon... 😁"
                }

                override fun onEndOfSpeech() {
                    listening = false
                    status.text = "Sochne do zara... 🤔"
                }

                override fun onResults(results: Bundle?) {
                    listening = false
                    val words = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )?.firstOrNull()

                    if (!words.isNullOrBlank()) {
                        repeatFunny(words)
                    } else {
                        listenAgain()
                    }
                }

                override fun onError(error: Int) {
                    listening = false
                    listenAgain()
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onRmsChanged(rmsdB: Float) {}
            })
        }

        listenAgain()
    }

    private fun listenAgain() {
        if (!ready || isFinishing || listening || speaking) return

        handler.postDelayed({
            if (isFinishing || listening || speaking) return@postDelayed

            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speech?.startListening(intent)
            } catch (_: Exception) {
                status.text = "Mic start nahi hua. App reopen karo."
            }
        }, 800)
    }

    private fun repeatFunny(words: String) {
        val expressions = listOf("😂", "😜", "🤪", "😎", "🤭", "😏")
        face.text = expressions.random()
        status.text = "Ab meri baari! 😁"

        tts?.setPitch(listOf(1.25f, 1.5f, 1.75f, 1.9f).random())
        tts?.setSpeechRate(listOf(0.85f, 1.0f, 1.15f, 1.25f).random())

        speaking = true
        tts?.speak(words, TextToSpeech.QUEUE_FLUSH, null, "MONA_FUNNY")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 100 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startMona()
        } else {
            status.text = "Mona ko microphone permission chahiye ❤️"
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopFaceAnimation()
        speech?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
