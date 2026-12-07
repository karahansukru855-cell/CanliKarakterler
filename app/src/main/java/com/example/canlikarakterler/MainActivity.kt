
package com.example.canlikarakterler

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {

    private val pickImage = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val title = TextView(this).apply {
            text = "CANLI KARAKTERLER"
            textSize = 25f
            gravity = Gravity.CENTER
        }

        val info = TextView(this).apply {
            text = "\nKendi GIF, WebP veya PNG görsellerini ekle.\nAnimasyonları diğer uygulamaların üzerinde göster."
            textSize = 16f
            gravity = Gravity.CENTER
        }

        val permission = Button(this).apply {
            text = "1. Üstte gösterme iznini ver"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "İzin zaten açık",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val add = Button(this).apply {
            text = "2. Karakter görseli ekle"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                startActivityForResult(intent, pickImage)
            }
        }

        val start = Button(this).apply {
            text = "3. Animasyonları başlat"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(
                        this@MainActivity,
                        "Önce üstte gösterme iznini ver.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                startForegroundService(
                    Intent(this@MainActivity, OverlayService::class.java)
                )
            }
        }

        val stop = Button(this).apply {
            text = "Animasyonları durdur"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, OverlayService::class.java)
                )
            }
        }

        val note = TextView(this).apply {
            text = "\nİpucu: Şeffaf arka planlı GIF, PNG veya WebP kullan."
            textSize = 13f
        }

        listOf(title, info, permission, add, start, stop, note).forEach {
            layout.addView(
                it,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (it is Button) {
                        setMargins(0, 16, 0, 0)
                    }
                }
            )
        }

        setContentView(layout)
    }

    @Deprecated("Deprecated Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == pickImage && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return

            try {
                val folder = File(filesDir, "characters")
                folder.mkdirs()

                val name = "character_${System.currentTimeMillis()}.${extension(uri)}"
                val outFile = File(folder, name)

                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }

                Toast.makeText(
                    this,
                    "Görsel eklendi: $name",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Görsel kopyalanamadı: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun extension(uri: Uri): String {
        return when (contentResolver.getType(uri)) {
            "image/gif" -> "gif"
            "image/webp" -> "webp"
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            else -> "img"
        }
    }
}
