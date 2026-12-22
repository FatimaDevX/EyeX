package com.eyex.app

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {

    private lateinit var diagnostics: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(25, 30, 25, 30)
            setBackgroundColor(Color.rgb(15, 20, 35))
        }

        val title = TextView(this).apply {
            text = "👁️ EyeX 1.1"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val subtitle = TextView(this).apply {
            text = "Diagnostic Detection Engine"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        val enable = Button(this).apply {
            text = "ACCESSIBILITY SETTINGS"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        val refresh = Button(this).apply {
            text = "REFRESH DIAGNOSTICS"

            setOnClickListener {
                loadDiagnostics()
            }
        }

        val clear = Button(this).apply {
            text = "CLEAR DIAGNOSTICS"

            setOnClickListener {
                getSharedPreferences(
                    "eyex_diagnostics",
                    MODE_PRIVATE
                ).edit().clear().apply()

                loadDiagnostics()
            }
        }

        diagnostics = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.GREEN)
            setPadding(10, 20, 10, 20)
        }

        val scroll = ScrollView(this).apply {
            addView(diagnostics)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(enable)
        layout.addView(refresh)
        layout.addView(clear)
        layout.addView(scroll)

        setContentView(layout)

        loadDiagnostics()
    }

    private fun loadDiagnostics() {

        val log = getSharedPreferences(
            "eyex_diagnostics",
            MODE_PRIVATE
        ).getString("log", "")

        diagnostics.text =
            log?.takeIf { it.isNotEmpty() }
                ?: "No diagnostic information yet.\n\nOpen a password screen to begin."
    }

    override fun onResume() {
        super.onResume()

        if (::diagnostics.isInitialized) {
            loadDiagnostics()
        }
    }
}
