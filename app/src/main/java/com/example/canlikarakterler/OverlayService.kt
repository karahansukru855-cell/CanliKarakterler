
package com.example.canlikarakterler

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import org.json.JSONArray
import java.io.File

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlay: WebView? = null

    override fun onCreate() {
        super.onCreate()

        createNotification()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        showOverlay()
    }

    private fun createNotification() {
        val channelId = "character_overlay"

        val manager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Karakter animasyonları",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }

        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val notification = builder
            .setContentTitle("Canlı Karakterler aktif")
            .setContentText("Animasyonlar çalışıyor.")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(open)
            .setOngoing(true)
            .build()

        startForeground(7, notification)
    }

    private fun showOverlay() {
        val web = WebView(this)
        overlay = web

        web.setBackgroundColor(android.graphics.Color.TRANSPARENT)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = false
        web.settings.allowFileAccess = true
        web.settings.cacheMode = WebSettings.LOAD_NO_CACHE

        web.addJavascriptInterface(
            CharacterBridge(),
            "NativeBridge"
        )

        web.loadUrl("file:///android_asset/overlay.html")

        val flags =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        windowManager.addView(web, params)
    }

    inner class CharacterBridge {

        @JavascriptInterface
        fun getImages(): String {
            val folder = File(filesDir, "characters")

            val files = folder.listFiles()
                ?.filter { it.isFile }
                ?: emptyList()

            val json = JSONArray()

            files.forEach {
                json.put("file://${it.absolutePath}")
            }

            return json.toString()
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        overlay?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }

            it.destroy()
        }

        overlay = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
