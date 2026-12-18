package com.sunny.talkingmona

import android.app.*
import android.os.*
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.*
import android.view.*
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var file: File? = null
    private var recording = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = 0xFF171329.toInt()
        window.navigationBarColor = 0xFF171329.toInt()

        val root = LinearLayout(this).apply {
            orientation = 1
            gravity = Gravity.CENTER
            setPadding(24, 20, 24, 20)
            setBackgroundColor(0xFF171329.toInt())
        }

        fun label(s: String, size: Float) = TextView(this).apply {
            text = s
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(-1)
            setPadding(8, 12, 8, 12)
        }

        root.addView(label("TALKING MONA ❤️", 27f))

        val character = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(assets.open("mona.jpg").use {
                BitmapFactory.decodeStream(it)
            })
        }
        root.addView(character, LinearLayout.LayoutParams(260, 340).apply {
            setMargins(0, 15, 0, 15)
        })

        status = label("Hi! Main Mona hoon 😁", 17f)
        root.addView(status)

        fun button(name: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = name
                textSize = 16f
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(-1, 58).apply {
                setMargins(0, 7, 0, 7)
            })
        }

        button("🎙 Start / Stop Recording") { toggleRecording() }
        button("😂 Repeat in Funny Voice") { playFunny() }

        setContentView(root)
    }

    private fun toggleRecording() {
        if (recording) {
            try {
                recorder?.stop()
                recorder?.release()
                recorder = null
                recording = false
                status.text = "Recording saved! Play me 😂"
            } catch (e: Exception) {
                status.text = "Recording failed. Try again."
            }
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 20)
            status.text = "Allow microphone, then tap Record again."
            return
        }

        try {
            file = File(cacheDir, "mona.m4a")
            recorder = if (Build.VERSION.SDK_INT >= 31)
                MediaRecorder(this) else MediaRecorder()

            recorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file!!.absolutePath)
                prepare()
                start()
            }
            recording = true
            status.text = "🔴 Recording... Tap again to stop!"
        } catch (e: Exception) {
            status.text = "Microphone error"
            recorder?.release()
            recorder = null
        }
    }

    private fun playFunny() {
        val audio = file
        if (audio == null || !audio.exists()) {
            status.text = "Record your voice first!"
            return
        }
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(audio.absolutePath)
                prepare()
                playbackParams = PlaybackParams().setPitch(1.5f)
                start()
                setOnCompletionListener {
                    it.release()
                    player = null
                    status.text = "Hahaha! 😂"
                }
            }
            status.text = "Mona is repeating you! 😂"
        } catch (e: Exception) {
            status.text = "Playback failed"
        }
    }

    override fun onDestroy() {
        recorder?.release()
        player?.release()
        super.onDestroy()
    }
}
