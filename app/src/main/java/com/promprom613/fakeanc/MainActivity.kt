package com.promprom613.fakeanc

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Typeface
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.concurrent.thread
import kotlin.math.sqrt
import kotlin.math.log10

class MainActivity : Activity() {
    private val permissionRequest = 41
    private var recorder: AudioRecord? = null
    @Volatile private var running = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var level: TextView
    private lateinit var inputRoute: TextView
    private lateinit var outputRoute: TextView
    private lateinit var details: TextView
    private lateinit var startButton: Button
    private lateinit var audioManager: AudioManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        buildUi()
        refreshRoutes()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), permissionRequest)
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 30, 28, 24)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "FakeANC Lab 0.3"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
        }
        status = TextView(this).apply {
            text = "Ready. Connect your wired headphones."
            textSize = 16f
            setPadding(0, 20, 0, 12)
        }
        inputRoute = TextView(this).apply {
            textSize = 15f
            setPadding(0, 8, 0, 8)
        }
        outputRoute = TextView(this).apply {
            textSize = 15f
            setPadding(0, 8, 0, 16)
        }
        level = TextView(this).apply {
            text = "Phone mic level: —"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 12, 0, 12)
        }
        startButton = Button(this).apply {
            text = "Start phone microphone test"
            setOnClickListener { if (running) stopTest() else startTest() }
        }
        val refreshButton = Button(this).apply {
            text = "Refresh audio routes"
            setOnClickListener { refreshRoutes() }
        }
        details = TextView(this).apply {
            textSize = 14f
            setPadding(0, 18, 0, 0)
            text = "This build requests the Galaxy's built-in microphone and checks whether a wired headphone output is detected. It does not play microphone audio, generate anti-noise, or provide ANC."
        }
        root.addView(title)
        root.addView(status)
        root.addView(inputRoute)
        root.addView(outputRoute)
        root.addView(level)
        root.addView(startButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(refreshButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(details)
        setContentView(root)
    }

    private fun refreshRoutes() {
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val builtInMic = inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        inputRoute.text = if (builtInMic != null) {
            "Requested input: built-in phone microphone\\nDetected: ${builtInMic.productName}"
        } else {
            "Requested input: built-in phone microphone\\nDetected: not listed by Android"
        }

        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val wired = outputs.filter {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        outputRoute.text = if (wired.isNotEmpty()) {
            "Wired output: DETECTED\\n" + wired.joinToString("\\n") { "${it.productName} (type ${it.type})" }
        } else {
            "Wired output: NOT DETECTED\\nConnect the USB-C audio adapter, then refresh."
        }
    }

    private fun startTest() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), permissionRequest)
            return
        }
        val sampleRate = 48000
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            status.text = "48 kHz mono input is unavailable. Trying 44.1 kHz is a future test."
            return
        }
        val bufferSize = maxOf(minBuffer, sampleRate / 5 * 2)
        val source = if (Build.VERSION.SDK_INT >= 24) MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.MIC
        val candidate = try {
            AudioRecord(source, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize)
        } catch (_: Exception) { null }

        if (candidate == null || candidate.state != AudioRecord.STATE_INITIALIZED) {
            candidate?.release()
            status.text = "Could not initialize the phone microphone."
            return
        }

        val builtInMic = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        if (builtInMic != null && Build.VERSION.SDK_INT >= 23) {
            val accepted = candidate.setPreferredDevice(builtInMic)
            if (!accepted) {
                candidate.release()
                status.text = "Android rejected the built-in microphone route. Test stopped."
                return
            }
        }

        recorder = candidate
        running = true
        startButton.text = "Stop microphone test"
        status.text = "Capturing from the requested phone microphone…"
        try {
            candidate.startRecording()
        } catch (e: Exception) {
            running = false
            candidate.release()
            recorder = null
            startButton.text = "Start phone microphone test"
            status.text = "Could not start recording: ${e.javaClass.simpleName}"
            return
        }

        if (Build.VERSION.SDK_INT >= 29) {
            val actual = candidate.routedDevice
            inputRoute.text = "Requested input: built-in phone microphone\\nActive input: " +
                (actual?.productName?.toString() ?: "Android has not reported an active route")
        }

        thread(name = "PhoneMicMeter") {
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
                    val db = if (rms > 0.000001) 20.0 * log10(rms) else -120.0
                    handler.post { level.text = "Phone mic level: ${"%.1f".format(db)} dBFS" }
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
        if (::startButton.isInitialized) startButton.text = "Start phone microphone test"
        if (::status.isInitialized) status.text = "Microphone test stopped."
        if (::level.isInitialized) level.text = "Phone mic level: —"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            status.text = "Microphone permission granted. Connect wired headphones and start the test."
        } else if (requestCode == permissionRequest) {
            status.text = "Microphone permission denied."
        }
    }

    override fun onDestroy() {
        stopTest()
        super.onDestroy()
    }
}
