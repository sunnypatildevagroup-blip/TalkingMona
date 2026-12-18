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
import android.graphics.Canvas
import android.graphics.Movie
import android.view.View
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var image: ImageView
    private lateinit var gifView: MonaGifView
    private lateinit var status: TextView
    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ready = false
    private var listening = false
    private var speaking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.navigationBarColor = Color.BLACK
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(assets.open("mona.jpg").use { BitmapFactory.decodeStream(it) })
        }
        root.addView(image, FrameLayout.LayoutParams(-1, -1))

        gifView = MonaGifView(this, assets.open("mona_talk.gif").use { it.readBytes() }).apply {
            visibility = View.GONE
        }
        root.addView(gifView, FrameLayout.LayoutParams(-1, -1))

        status = TextView(this).apply {
            text = "Mona aa gayi!"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(16, 22, 16, 30)
            setBackgroundColor(0x77000000)
        }
        root.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)
        tts = TextToSpeech(this, this)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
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
                    status.text = "Mona bol rahi hai..."
                    startFaceAnimation()
                }
            }
            override fun onDone(id: String?) {
                runOnUiThread {
                    speaking = false
                    stopFaceAnimation()
                    status.text = "Aur bolo!"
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
        if (!::gifView.isInitialized) return
        image.visibility = View.GONE
        gifView.visibility = View.VISIBLE
        gifView.startAnimation()
    }

    private fun stopFaceAnimation() {
        if (!::gifView.isInitialized) return
        gifView.stopAnimation()
        gifView.visibility = View.GONE
        image.visibility = View.VISIBLE
    }

    private fun startMona() {
        if (!ready || isFinishing) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition available nahi hai."
            return
        }
        if (speech == null) {
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    status.text = "Haan, bolo!"
                }
                override fun onBeginningOfSpeech() { status.text = "Sun rahi hoon..." }
                override fun onEndOfSpeech() {
                    listening = false
                    status.text = "Sochne do zara..."
                }
                override fun onResults(results: Bundle?) {
                    listening = false
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!words.isNullOrBlank()) repeatFunny(words) else listenAgain()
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
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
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
        status.text = "Ab Mona ki baari!"
        tts?.setPitch(listOf(1.05f, 1.12f, 1.2f).random())
        tts?.setSpeechRate(listOf(0.92f, 1.0f, 1.06f).random())
        speaking = true
        tts?.speak(words, TextToSpeech.QUEUE_FLUSH, null, "MONA_FUNNY")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startMona()
        } else {
            status.text = "Mona ko microphone permission chahiye."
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

private class MonaGifView(context: android.content.Context, data: ByteArray) : View(context) {
    private val movie: Movie? = Movie.decodeByteArray(data, 0, data.size)
    private var startedAt = 0L
    private var playing = false

    fun startAnimation() {
        startedAt = android.os.SystemClock.uptimeMillis()
        playing = true
        invalidate()
    }

    fun stopAnimation() {
        playing = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val gif = movie ?: return
        val duration = if (gif.duration() > 0) gif.duration() else 1000
        val elapsed = if (playing) (android.os.SystemClock.uptimeMillis() - startedAt).toInt() else 0
        gif.setTime(elapsed % duration)
        val scale = maxOf(width.toFloat() / gif.width(), height.toFloat() / gif.height())
        val drawWidth = gif.width() * scale
        val drawHeight = gif.height() * scale
        val save = canvas.save()
        canvas.translate((width - drawWidth) / 2f, (height - drawHeight) / 2f)
        canvas.scale(scale, scale)
        gif.draw(canvas, 0f, 0f)
        canvas.restoreToCount(save)
        if (playing) postInvalidateOnAnimation()
    }
}
