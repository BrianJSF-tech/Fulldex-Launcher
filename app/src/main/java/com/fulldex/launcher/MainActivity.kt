package com.fulldex.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1020"))
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(42), dp(20), dp(28))
        }

        val title = TextView(this).apply {
            text = "FULLDEX LAUNCHER"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F5F7FF"))
        }
        val sub = TextView(this).apply {
            text = "Hito 1 • 3DS (Pocket Native) + DS (melonDS) + GBA (gbarecomp)"
            textSize = 13f
            setTextColor(Color.parseColor("#8FA3D0"))
            setPadding(0, dp(4), 0, dp(18))
        }
        col.addView(title)
        col.addView(sub)

        col.addView(consoleCard(
            badge = "3DS • BATTLE MERGE",
            color = "#E03A4E",
            desc = "Prueba en vivo el shader OpenGL ES 3.0 que une la pantalla tactil (Luchar / Bolsa / Team / Huir) sobre la batalla con recorte de fondo.",
            btnText = "Abrir Demo Battle Merge",
            onClick = { startActivity(Intent(this, BattleDemoActivity::class.java)) }
        ))

        col.addView(consoleCard(
            badge = "NINTENDO DS • MELONDS",
            color = "#3A86E0",
            desc = "Conecta con melonDS-android (me.magnum.melonds). En el Hito 2 integraremos el core C++ o selector directo de ROMs .nds.",
            btnText = "Abrir melonDS",
            onClick = {
                val launch = packageManager.getLaunchIntentForPackage("me.magnum.melonds")
                if (launch != null) {
                    startActivity(launch)
                } else {
                    Toast.makeText(this, "melonDS-android aun no esta instalado en este telefono.", Toast.LENGTH_LONG).show()
                }
            }
        ))

        col.addView(consoleCard(
            badge = "GBA • GBARECCOMP",
            color = "#2AA86B",
            desc = "Listo para lanzar ports estaticos gbarecomp (ej. EmeraldRecomp) y conectar nuestro motor ARM64 en el Hito 2.",
            btnText = "Estado GBA",
            onClick = {
                Toast.makeText(this, "Integracion GBA lista para el Hito 2.", Toast.LENGTH_SHORT).show()
            }
        ))

        scroll.addView(col)
        setContentView(scroll)
    }

    private fun consoleCard(
        badge: String,
        color: String,
        desc: String,
        btnText: String,
        onClick: () -> Unit
    ): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#141C33"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor(color))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16)
            }
        }

        val tvBadge = TextView(this).apply {
            text = badge
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(color))
        }
        val tvDesc = TextView(this).apply {
            text = desc
            textSize = 13f
            setTextColor(Color.parseColor("#C7D2EE"))
            setPadding(0, dp(6), 0, dp(12))
        }
        val btn = Button(this).apply {
            text = btnText
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(color))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { onClick() }
        }

        card.addView(tvBadge)
        card.addView(tvDesc)
        card.addView(btn)
        return card
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
