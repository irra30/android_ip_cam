package com.example.homecam

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.net.Inet4Address

class MainActivity : ComponentActivity() {

    private lateinit var settings: Settings
    private lateinit var status: TextView
    private lateinit var port: EditText
    private lateinit var user: EditText
    private lateinit var password: EditText
    private lateinit var resolution: Spinner
    private lateinit var fps: EditText
    private lateinit var quality: EditText
    private lateinit var front: CheckBox
    private lateinit var toggle: Button

    private val resolutions = listOf(640 to 480, 1280 to 720, 1920 to 1080)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.CAMERA] == true) startStreaming()
            else Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)

        status = findViewById(R.id.status)
        port = findViewById(R.id.port)
        user = findViewById(R.id.user)
        password = findViewById(R.id.password)
        resolution = findViewById(R.id.resolution)
        fps = findViewById(R.id.fps)
        quality = findViewById(R.id.quality)
        front = findViewById(R.id.front)
        toggle = findViewById(R.id.toggle)

        resolution.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            resolutions.map { "${it.first} x ${it.second}" }
        )

        port.setText(settings.port.toString())
        user.setText(settings.user)
        password.setText(settings.password)
        fps.setText(settings.fps.toString())
        quality.setText(settings.quality.toString())
        front.isChecked = settings.frontCamera
        resolution.setSelection(
            resolutions.indexOf(settings.width to settings.height).coerceAtLeast(0)
        )

        toggle.setOnClickListener {
            if (CameraService.isRunning) stopService(Intent(this, CameraService::class.java))
            else requestPermissionsAndStart()
            toggle.postDelayed({ refresh() }, 300)
        }
        findViewById<Button>(R.id.battery).setOnClickListener { askIgnoreBatteryOptimizations() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun requestPermissionsAndStart() {
        saveSettings()
        val needed = buildList {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

        if (needed.isEmpty()) startStreaming() else permissionLauncher.launch(needed.toTypedArray())
    }

    private fun startStreaming() {
        ContextCompat.startForegroundService(this, Intent(this, CameraService::class.java))
        toggle.postDelayed({ refresh() }, 500)
    }

    private fun saveSettings() {
        settings.port = port.text.toString().toIntOrNull()?.coerceIn(1024, 65535) ?: 8080
        settings.user = user.text.toString().trim()
        settings.password = password.text.toString()
        settings.fps = fps.text.toString().toIntOrNull()?.coerceIn(1, 30) ?: 15
        settings.quality = quality.text.toString().toIntOrNull()?.coerceIn(10, 95) ?: 70
        settings.frontCamera = front.isChecked
        val (w, h) = resolutions[resolution.selectedItemPosition]
        settings.width = w
        settings.height = h
    }

    private fun refresh() {
        val running = CameraService.isRunning
        toggle.text = if (running) "Stop streaming" else "Start streaming"
        listOf(port, user, password, fps, quality, front, resolution).forEach { it.isEnabled = !running }

        val ip = localIpv4()
        status.text = when {
            !running -> "Stopped"
            ip == null -> "Streaming, but no Wi-Fi IP address found"
            else -> {
                val base = "http://$ip:${settings.port}"
                "Streaming\n\nViewer:  $base/\nStream:  $base/video\nSnapshot:  $base/shot.jpg"
            }
        }
    }

    private fun localIpv4(): String? {
        val cm = getSystemService(ConnectivityManager::class.java)
        val props = cm.getLinkProperties(cm.activeNetwork) ?: return null
        return props.linkAddresses
            .map { it.address }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }

    private fun askIgnoreBatteryOptimizations() {
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "Already exempt from battery optimization", Toast.LENGTH_SHORT).show()
            return
        }
        // Opens the system list; pick HomeCam and choose "Don't optimize" / "Unrestricted".
        startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}
