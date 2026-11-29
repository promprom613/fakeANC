package com.promprom613.fakeanc

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Typeface
import kotlin.concurrent.thread
import kotlin.math.sqrt

class MainActivity : Activity() {
    private val requestCode = 41
    private var recorder: AudioRecord? = null
    @Volatile private var running = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var level: TextView
    private lateinit var details: TextView
    private lateinit var startButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestCode)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "FakeANC Lab"
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
        }
        status = TextView(this).apply {
            text = "Microphone test is stopped."
            textSize = 17f
            setPadding(0, 24, 0, 12)
        }
        level = TextView(this).apply {
            text = "Input level: —"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 12, 0, 12)
        }
        details = TextView(this).apply {
            text = "This first build checks whether Android can access your phone/USB-C microphone. It does not generate anti-noise or claim to provide ANC."
            textSize = 15f
            setPadding(0, 12, 0, 24)
        }
        startButton = Button(this).apply {
            text = "Start microphone test"
            setOnClickListener { if (running) stopTest() else startTest() }
        }
        root.addView(title)
        root.addView(status)
        root.addView(level)
        root.addView(startButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(details)
        setContentView(root)
    }

    private fun startTest() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestCode)
            return
        }
        val sampleRate = 48000
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuffer <= 0) {
            status.text = "This device did not provide a supported 48 kHz microphone format."
            return
        }
        val bufferSize = maxOf(minBuffer, sampleRate / 5 * 2)
        val source = if (android.os.Build.VERSION.SDK_INT >= 24)
            MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.MIC
        val candidate = try {
            AudioRecord(source, sampleRate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, bufferSize)
        } catch (_: Exception) { null }

        if (candidate == null || candidate.state != AudioRecord.STATE_INITIALIZED) {
            candidate?.release()
            status.text = "Could not initialize microphone. Check permissions and USB-C adapter support."
            return
        }
        recorder = candidate
        running = true
        startButton.text = "Stop microphone test"
        status.text = "Listening to microphone input…"
        candidate.startRecording()

        thread(name = "MicMeter") {
            val samples = ShortArray(2048)
            while (running) {
                val count = try { candidate.read(samples, 0, samples.size) } catch (_: Exception) { -1 }
                if (count > 0) {
                    var sum = 0.0
                    for (i in 0 until count) {
                        val v = samples[i].toDouble() / 32768.0
                        sum += v * v
                    }
                    val rms = sqrt(sum / count)
                    val db = if (rms > 0.000001) 20.0 * kotlin.math.log10(rms) else -120.0
                    handler.post { level.text = "Input level: ${"%.1f".format(db)} dBFS" }
                } else if (count < 0) {
                    handler.post { status.text = "Microphone read failed (code $count)." }
                    break
                }
            }
        }
    }

    private fun stopTest() {
        running = false
        try { recorder?.stop() } catch (_: Exception) {}
        recorder?.release()
        recorder = null
        startButton.text = "Start microphone test"
        status.text = "Microphone test is stopped."
        level.text = "Input level: —"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            status.text = "Microphone permission granted. Press Start microphone test."
        } else if (requestCode == this.requestCode) {
            status.text = "Microphone permission was denied."
        }
    }

    override fun onDestroy() {
        stopTest()
        super.onDestroy()
    }
}
