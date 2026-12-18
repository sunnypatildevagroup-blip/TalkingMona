set -e

cat > settings.gradle.kts <<'EOT'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "TalkingMona"
include(":app")
EOT

cat > build.gradle.kts <<'EOT'
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}
EOT

cat > gradle.properties <<'EOT'
org.gradle.jvmargs=-Xmx2048m
android.useAndroidX=true
EOT

cat > app/build.gradle.kts <<'EOT'
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.sunny.talkingmona"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.sunny.talkingmona"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
EOT

cat > app/src/main/AndroidManifest.xml <<'EOT'
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.RECORD_AUDIO"/>
    <uses-permission android:name="android.permission.INTERNET"/>
    <application
        android:theme="@android:style/Theme.Material.Light.NoActionBar"
        android:label="Talking Mona"
        android:usesCleartextTraffic="false">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>
    </application>
</manifest>
EOT

cat > app/src/main/java/com/sunny/talkingmona/MainActivity.kt <<'EOT'
package com.sunny.talkingmona

import android.app.*
import android.os.*
import android.content.*
import android.graphics.*
import android.media.*
import android.net.Uri
import android.view.*
import android.widget.*
import android.provider.MediaStore
import android.Manifest
import android.content.pm.PackageManager
import android.media.PlaybackParams
import java.io.File

class MainActivity : Activity() {
    private lateinit var photo: ImageView
    private lateinit var status: TextView
    private var recorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var player: MediaPlayer? = null
    private var recording = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(22, 18, 38)
        window.navigationBarColor = Color.BLACK

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.rgb(22, 18, 38))
        }

        fun text(value: String, size: Float): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(8, 12, 8, 12)
            }

        fun button(value: String, action: () -> Unit) {
            val b = Button(this).apply {
                text = value
                textSize = 16f
                setOnClickListener { action() }
            }
            root.addView(b, LinearLayout.LayoutParams(-1, 58).apply {
                setMargins(0, 7, 0, 7)
            })
        }

        root.addView(text("🐵 TALKING MONA", 27f))
        root.addView(text("Your photo. Your voice. Funny reactions!", 14f))

        photo = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_menu_gallery)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(55, 45, 75))
        }
        root.addView(photo, LinearLayout.LayoutParams(230, 230).apply {
            setMargins(0, 12, 0, 12)
        })

        status = text("Choose your character to begin!", 15f)
        root.addView(status)

        button("🖼 Choose from Gallery") { choosePhoto() }
        button("🎙 Start Recording / Stop") { toggleRecording() }
        button("😂 Play Funny Voice") { playFunny() }
        button("🔄 Check App Updates") {
            startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("https://github.com/sunnypatildevagroup-blip/TalkingMona/releases")))
        }

        setContentView(root)
    }

    private fun choosePhoto() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, 10)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) {
            data?.data?.let {
                photo.setImageURI(it)
                status.text = "Character selected! Now record your voice."
            }
        }
    }

    private fun toggleRecording() {
        if (recording) {
            try {
                recorder?.stop()
                recorder?.release()
                recorder = null
                recording = false
                status.text = "Recording saved! Tap Play Funny Voice."
            } catch (e: Exception) {
                status.text = "Recording failed. Please try again."
            }
            return
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 20)
            return
        }

        try {
            audioFile = File(cacheDir, "mona_voice.m4a")
            recorder = if (Build.VERSION.SDK_INT >= 31)
                MediaRecorder(this) else MediaRecorder()
            recorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }
            recording = true
            status.text = "🔴 Recording... Tap again to stop."
        } catch (e: Exception) {
            status.text = "Microphone error: ${e.message}"
            recorder?.release()
            recorder = null
        }
    }

    private fun playFunny() {
        val file = audioFile
        if (file == null || !file.exists()) {
            status.text = "Record something first!"
            return
        }
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= 23) {
                    playbackParams = PlaybackParams().setPitch(1.5f).setSpeed(1f)
                }
                start()
                setOnCompletionListener {
                    it.release()
                    player = null
                    status.text = "😂 Mona finished repeating!"
                }
            }
            status.text = "😂 Mona is repeating you!"
        } catch (e: Exception) {
            status.text = "Playback error: ${e.message}"
        }
    }

    override fun onDestroy() {
        try { recorder?.release() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        super.onDestroy()
    }
}
EOT

cat > .github/workflows/android.yml <<'EOT'
name: Build Talking Mona APK

on:
  workflow_dispatch:
  push:
    branches: [main]

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
      - name: Build APK
        run: gradle assembleDebug
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: Talking-Mona-APK
          path: app/build/outputs/apk/debug/app-debug.apk
