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
import android.animation.PropertyValuesHolder
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var image: ImageView
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ready = false
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.navigationBarColor = Color.rgb(25, 18, 42)

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.rgb(25, 18, 42))

        image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(assets.open("mona.jpg").use {
                BitmapFactory.decodeStream(it)
            })
        }
        root.addView(image, FrameLayout.LayoutParams(-1, -1))

        status = TextView(this).apply {
            text = "Mona sun rahi hai... ❤️"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(12, 16, 12, 24)
            setBackgroundColor(0x55000000)
        }
        val lp = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM)
        root.addView(status, lp)

        setContentView(root)

        tts = TextToSpeech(this, this)

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 100
            )
        } else {
            startMona()
        }
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            tts?.setPitch(1.65f)
            tts?.setSpeechRate(1.12f)
            ready = true
            startMona()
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
                    status.text = "Mona sun rahi hai... ❤️"
                }

                override fun onBeginningOfSpeech() {
                    status.text = "Bol bol, main sun rahi hoon! 😁"
                }

                override fun onEndOfSpeech() {
                    listening = false
                    status.text = "Mona soch rahi hai..."
                }

                override fun onResults(results: Bundle?) {
                    listening = false
                    val words = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )?.firstOrNull()

                    if (!words.isNullOrBlank()) {
                        repeatWords(words)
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
        if (!ready || isFinishing || listening) return
        handler.postDelayed({
            if (isFinishing || listening) return@postDelayed
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                speech?.startListening(intent)
            } catch (e: Exception) {
                status.text = "Mona microphone start nahi kar paayi."
            }
        }, 900)
    }

    private fun repeatWords(words: String) {
        status.text = words
        val pulseX = PropertyValuesHolder.ofFloat(
            View.SCALE_X, 1f, 1.035f, 1f
        )
        val pulseY = PropertyValuesHolder.ofFloat(
            View.SCALE_Y, 1f, 1.035f, 1f
        )
        ObjectAnimator.ofPropertyValuesHolder(image, pulseX, pulseY).apply {
            duration = 450
            repeatCount = 2
            start()
        }

        tts?.setPitch(1.65f)
        tts?.speak(words, TextToSpeech.QUEUE_FLUSH, null, "MONA_REPEAT")
        tts?.setOnUtteranceProgressListener(
            object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    runOnUiThread {
                        status.text = "Mona: $words 😂"
                    }
                }
                override fun onDone(id: String?) {
                    runOnUiThread { listenAgain() }
                }
                override fun onError(id: String?) {
                    runOnUiThread { listenAgain() }
                }
            }
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startMona()
        } else {
            status.text = "Mona ko microphone permission chahiye ❤️"
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        speech?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
