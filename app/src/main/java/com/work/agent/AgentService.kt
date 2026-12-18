package com.work.agent

import android.app.*
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.Build
import android.os.BatteryManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject

class AgentService : Service() {
    private var ws: WebSocket? = null
    private val client = OkHttpClient()

    override fun onCreate() {
        super.onCreate()
        startForeground(1, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences("agent", Context.MODE_PRIVATE)
        val server = prefs.getString("server", "ws://127.0.0.1:8001")!!
        val deviceId = prefs.getString("deviceId", "")!!
        val token = prefs.getString("token", "")!!
        connect(server, deviceId, token)
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val chId = "agent"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Work Agent", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        return NotificationCompat.Builder(this, chId)
            .setContentTitle("Work Agent")
            .setContentText("متصل بالخادم")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setOngoing(true)
            .build()
    }

    private fun connect(server: String, deviceId: String, token: String) {
        val url = "$server?deviceId=$deviceId&token=$token"
        ws?.close()
        ws = client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val cmd = JSONObject(text)
                    when (cmd.optString("type")) {
                        "ping" -> reply(webSocket, cmd, JSONObject().put("pong", true))
                        "battery" -> reply(webSocket, cmd, batteryInfo())
                        "location" -> reply(webSocket, cmd, locationInfo())
                        "device_info" -> reply(webSocket, cmd, deviceInfo())
                        "sms_list" -> reply(webSocket, cmd, smsList())
                    }
                } catch (_: Exception) {}
            }
        })
    }

    private fun reply(ws: WebSocket, cmd: JSONObject, data: JSONObject) {
        val res = JSONObject()
            .put("type", "result")
            .put("id", cmd.optString("id"))
            .put("to", cmd.optString("from"))
            .put("data", data)
        ws.send(res.toString())
    }

    private fun batteryInfo(): JSONObject {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return JSONObject().put("level", bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
    }

    private fun locationInfo(): JSONObject {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        return JSONObject()
            .put("lat", loc?.latitude ?: 0.0)
            .put("lon", loc?.longitude ?: 0.0)
    }

    private fun deviceInfo(): JSONObject = JSONObject()
        .put("model", Build.MODEL)
        .put("android", Build.VERSION.RELEASE)
        .put("sdk", Build.VERSION.SDK_INT)

    private fun smsList(): JSONObject {
        val arr = JSONArray()
        contentResolver.query(
            android.net.Uri.parse("content://sms/inbox"),
            null, null, null, "date DESC"
        )?.use { c ->
            var i = 0
            while (c.moveToNext() && i < 20) {
                arr.put(JSONObject()
                    .put("address", c.getString(c.getColumnIndexOrThrow("address")))
                    .put("body", c.getString(c.getColumnIndexOrThrow("body")))
                    .put("date", c.getLong(c.getColumnIndexOrThrow("date"))))
                i++
            }
        }
        return JSONObject().put("messages", arr)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
