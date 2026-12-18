package com.work.agent

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val proof = DeviceProof.generate(this)
        val display = DeviceProof.display(proof)
        layout.addView(TextView(this).apply {
            text = "Device Proof ID:\n$display"
            textSize = 16f
        })

        val prefs = getSharedPreferences("agent", MODE_PRIVATE)
        val deviceIdInput = EditText(this).apply {
            hint = "deviceId (من الخادم)"
            setText(prefs.getString("deviceId", ""))
        }
        val tokenInput = EditText(this).apply {
            hint = "token"
            setText(prefs.getString("token", ""))
        }
        val serverInput = EditText(this).apply {
            hint = "ws://server:8001"
            setText(prefs.getString("server", "ws://127.0.0.1:8001"))
        }
        layout.addView(deviceIdInput)
        layout.addView(tokenInput)
        layout.addView(serverInput)

        layout.addView(Button(this).apply {
            text = "طلب الصلاحيات"
            setOnClickListener {
                val perms = arrayOf(
                    Manifest.permission.POST_NOTIFICATIONS,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                ActivityCompat.requestPermissions(this@MainActivity, perms, 100)
            }
        })

        layout.addView(Button(this).apply {
            text = "حفظ وتشغيل الخدمة"
            setOnClickListener {
                prefs.edit()
                    .putString("deviceId", deviceIdInput.text.toString())
                    .putString("token", tokenInput.text.toString())
                    .putString("server", serverInput.text.toString())
                    .apply()
                startForegroundService(Intent(this@MainActivity, AgentService::class.java))
                Toast.makeText(this@MainActivity, "تم التشغيل", Toast.LENGTH_SHORT).show()
            }
        })

        setContentView(layout)
    }
}
