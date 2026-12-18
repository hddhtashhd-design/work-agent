package com.work.agent

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest

object DeviceProof {
    fun generate(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ANDROID_ID
        ) ?: "no-id"
        val fp = "${Build.BRAND}|${Build.MODEL}|${Build.DEVICE}|${Build.FINGERPRINT}"
        val raw = "$androidId|$fp"
        val d = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return d.joinToString("") { "%02X".format(it) }.take(32)
    }

    fun display(id: String): String = id.chunked(4).joinToString("-")
}
