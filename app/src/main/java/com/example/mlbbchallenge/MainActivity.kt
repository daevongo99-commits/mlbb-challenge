package com.example.mlbbchallenge

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        val info = TextView(this).apply {
            text = "1. Allow 'Display over other apps'\n2. Tap Start Overlay\n3. Open MLBB!"
            textSize = 18f
        }

        val startBtn = Button(this).apply {
            text = "START CHALLENGE OVERLAY"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    startService(Intent(this@MainActivity, ChallengeOverlayService::class.java))
                    finish()
                }
            }
        }

        layout.addView(info)
        layout.addView(startBtn)
        setContentView(layout)
    }
}
