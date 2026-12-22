package com.eyex.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(35, 35, 35, 35)
            setBackgroundColor(Color.rgb(15, 20, 35))
        }

        val title = TextView(this).apply {
            text = "👁️ EyeX"
            textSize = 34f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Automatic Password Visibility Controller"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val information = TextView(this).apply {
            text = """
                EyeX automatically activates accessible password visibility buttons.

                • No keystroke recording
                • No password storage
                • No screenshots
                • No internet permission
                • No root required

                Enable the Accessibility Service below to activate EyeX.
            """.trimIndent()

            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, 35, 0, 35)
        }

        val button = Button(this).apply {
            text = "ENABLE EYEX SERVICE"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(information)
        layout.addView(button)

        setContentView(layout)
    }
}
