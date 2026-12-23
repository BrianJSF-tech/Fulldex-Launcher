package com.fulldex.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    companion object {
        private const val REQ_PICK_ROM = 1001
        private const val PKG_POCKET_NATIVE = "io.github.pocketnative"
        private const val PKG_MELONDS = "me.magnum.melonds"
        private const val PKG_WATERMELON = "me.magnum.melondualds"
        private const val PKG_WATERMELON_PLAY = "me.magnum.melondualds.playstore"
        private const val PKG_EMERALD_RECOMP = "com.mstan.emeraldrecomp"
    }

    private lateinit var romListContainer: LinearLayout
    private var roms = mutableListOf<RomEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        roms = LibraryStore.load(this)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1020"))
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(28))
        }

        col.addView(TextView(this).apply {
            text = "FULLDEX LAUNCHER"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F5F7FF"))
        })
        col.addView(TextView(this).apply {
            text = "Hito 2 • Biblioteca Real + Editor Battle Merge"
            textSize = 13f
            setTextColor(Color.parseColor("#8FA3D0"))
            setPadding(0, dp(4), 0, dp(16))
        })

        // Estado de motores instalados
        val melonPkg = findInstalledMelonDs()
        val hasPn = isInstalled(PKG_POCKET_NATIVE)
        val hasGba = isInstalled(PKG_EMERALD_RECOMP)
        val statusText = buildString {
            append(if (hasPn) "● 3DS Pocket Native: Instalado\n" else "○ 3DS Pocket Native: No instalado\n")
            append(if (melonPkg != null) "● DS $melonPkg: Instalado\n" else "○ DS melonDS/WatermelonDS: No instalado\n")
            append(if (hasGba) "● GBA EmeraldRecomp: Instalado" else "○ GBA EmeraldRecomp: No instalado")
        }
        col.addView(statusCard(statusText))

        // Tarjeta 3DS + Editor Battle Merge
        col.addView(consoleCard(
            badge = "3DS • BATTLE MERGE & POCKET NATIVE",
            color = "#E03A4E",
            desc = "Abre el editor interactivo para mover y escalar los botones de combate (Luchar/Bolsa/Team/Huir) con recorte de fondo y guardado automatico.",
            btnText = "Abrir Editor Battle Merge",
            onClick = { startActivity(Intent(this, BattleDemoActivity::class.java)) },
            extraBtnText = if (hasPn) "Abrir Pocket Native" else null,
            extraOnClick = { launchPackage(PKG_POCKET_NATIVE, "Pocket Native") }
        ))

        // Tarjeta Biblioteca Real
        val libCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#141C33"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#3A86E0"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16)
            }
        }
        libCard.addView(TextView(this).apply {
            text = "MI BIBLIOTECA (.3ds / .cia / .nds / .gba)"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#5CA8FF"))
        })
        libCard.addView(Button(this).apply {
            text = "+ Agregar ROM desde el telefono"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#3A86E0"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(10)
                bottomMargin = dp(10)
            }
            setOnClickListener { pickRomFile() }
        })
        romListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        libCard.addView(romListContainer)
        col.addView(libCard)

        // Tarjeta GBA gbarecomp
        col.addView(consoleCard(
            badge = "GBA • GBARECOMP",
            color = "#2AA86B",
            desc = "Soporte para ports estaticos gbarecomp (ej. EmeraldRecomp). Los juegos .gba agregados arriba se muestran en tu biblioteca.",
            btnText = if (hasGba) "Abrir EmeraldRecomp" else "Abrir melonDS / Apps",
            onClick = {
                if (hasGba) launchPackage(PKG_EMERALD_RECOMP, "EmeraldRecomp")
                else if (melonPkg != null) launchPackage(melonPkg, "melonDS")
                else Toast.makeText(this, "Instala EmeraldRecomp o melonDS para lanzar juegos.", Toast.LENGTH_LONG).show()
            },
            extraBtnText = null,
            extraOnClick = null
        ))

        renderRomList()
        scroll.addView(col)
        setContentView(scroll)
    }

    private fun statusCard(text: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10172A"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#2A3555"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(16)
            }
            addView(TextView(this@MainActivity).apply {
                this.text = text
                textSize = 12f
                setTextColor(Color.parseColor("#B8C8EB"))
                setLineSpacing(6f, 1f)
            })
        }
    }

    private fun consoleCard(
        badge: String,
        color: String,
        desc: String,
        btnText: String,
        onClick: () -> Unit,
        extraBtnText: String?,
        extraOnClick: (() -> Unit)?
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
        card.addView(TextView(this).apply {
            text = badge
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(color))
        })
        card.addView(TextView(this).apply {
            text = desc
            textSize = 13f
            setTextColor(Color.parseColor("#C7D2EE"))
            setPadding(0, dp(6), 0, dp(12))
        })
        card.addView(Button(this).apply {
            text = btnText
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(color))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { onClick() }
        })
        if (extraBtnText != null && extraOnClick != null) {
            card.addView(Button(this).apply {
                text = extraBtnText
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2A3555"))
                    cornerRadius = dp(12).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                setOnClickListener { extraOnClick() }
            })
        }
        return card
    }

    private fun pickRomFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_PICK_ROM)
    }

    @Deprecated("Usado para evitar dependencia AndroidX")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_ROM && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            val fileName = queryFileName(uri)
            val sys = LibraryStore.detectSystem(fileName)
            if (roms.none { it.uriString == uri.toString() }) {
                roms.add(RomEntry(fileName, uri.toString(), sys))
                LibraryStore.save(this, roms)
                renderRomList()
                Toast.makeText(this, "Agregado ($sys): $fileName", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun queryFileName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx) ?: "juego.rom"
            }
        }
        return uri.lastPathSegment ?: "juego.rom"
    }

    private fun renderRomList() {
        romListContainer.removeAllViews()
        if (roms.isEmpty()) {
            romListContainer.addView(TextView(this).apply {
                text = "Aun no agregaste ROMs. Toca el boton de arriba para elegir un .3ds, .cia, .nds o .gba."
                textSize = 12f
                setTextColor(Color.parseColor("#8FA3D0"))
            })
            return
        }

        for ((index, entry) in roms.withIndex()) {
            val color = when (entry.system) {
                "3DS" -> "#E03A4E"
                "NDS" -> "#3A86E0"
                "GBA" -> "#2AA86B"
                else -> "#7B87A8"
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#0E1529"))
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), Color.parseColor(color))
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            }

            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            infoCol.addView(TextView(this).apply {
                text = entry.system
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(color))
            })
            infoCol.addView(TextView(this).apply {
                text = entry.name
                textSize = 12f
                setTextColor(Color.WHITE)
            })

            val btnPlay = Button(this).apply {
                text = "JUGAR"
                textSize = 11f
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(2), dp(12), dp(2))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(color))
                    cornerRadius = dp(8).toFloat()
                }
                setOnClickListener { launchRom(entry) }
            }

            val btnDel = Button(this).apply {
                text = "X"
                textSize = 11f
                setTextColor(Color.parseColor("#FF8896"))
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = null
                setOnClickListener {
                    roms.removeAt(index)
                    LibraryStore.save(this@MainActivity, roms)
                    renderRomList()
                }
            }

            row.addView(infoCol)
            row.addView(btnPlay)
            row.addView(btnDel)
            romListContainer.addView(row)
        }
    }

    private fun launchRom(entry: RomEntry) {
        val uri = Uri.parse(entry.uriString)
        when (entry.system) {
            "NDS" -> {
                val pkg = findInstalledMelonDs()
                if (pkg == null) {
                    Toast.makeText(this, "Instala melonDS-android o WatermelonDS primero.", Toast.LENGTH_LONG).show()
                    return
                }
                try {
                    val action = if (pkg == PKG_MELONDS) Intent.ACTION_VIEW else "$pkg.LAUNCH_ROM"
                    val intent = Intent(action).apply {
                        setClassName(pkg, "me.magnum.melonds.ui.emulator.EmulatorActivity")
                        data = uri
                        putExtra("uri", uri.toString())
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(this, "Asegurate de haber escaneado la carpeta de ROMs dentro de melonDS.", Toast.LENGTH_LONG).show()
                }
            }
            "3DS" -> {
                if (isInstalled(PKG_POCKET_NATIVE)) {
                    launchPackage(PKG_POCKET_NATIVE, "Pocket Native")
                } else {
                    startActivity(Intent(this, BattleDemoActivity::class.java))
                }
            }
            "GBA" -> {
                if (isInstalled(PKG_EMERALD_RECOMP)) {
                    launchPackage(PKG_EMERALD_RECOMP, "EmeraldRecomp")
                } else {
                    Toast.makeText(this, "Instala EmeraldRecomp u otro port gbarecomp para jugar.", Toast.LENGTH_LONG).show()
                }
            }
            else -> Toast.makeText(this, "Formato no reconocido.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findInstalledMelonDs(): String? {
        return listOf(PKG_MELONDS, PKG_WATERMELON, PKG_WATERMELON_PLAY).firstOrNull { isInstalled(it) }
    }

    private fun isInstalled(pkg: String): Boolean {
        return packageManager.getLaunchIntentForPackage(pkg) != null
    }

    private fun launchPackage(pkg: String, label: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) startActivity(intent)
        else Toast.makeText(this, "$label no esta instalado.", Toast.LENGTH_SHORT).show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
