package com.fulldex.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ResultReceiver
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.*
import io.github.pocketnative.Builder
import io.github.pocketnative.Game
import io.github.pocketnative.PocketNativeBridge
import java.io.File
import java.util.ArrayList

class MainActivity : Activity() {
    companion object {
        private const val REQ_PICK_ROM = 1001
        private const val PREFS_SETTINGS = "settings"
    }

    private var currentTab = 0
    private lateinit var contentFrame: FrameLayout
    private lateinit var tabButtons: Array<TextView>
    private var roms = mutableListOf<RomEntry>()

    // Estados del Builder 3DS
    private var buildLogText = "Esperando orden de compilacion..."
    private var isBuilding = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        roms = LibraryStore.load(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0E17")) // Fondo obsidiana Pokédex
        }

        // 1. Cabecera estilo Pokédex FullDex
        root.addView(createPokedexHeader())

        // 2. Contenedor central dinámico según pestaña
        contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(contentFrame)

        // 3. Barra de navegación inferior FullDex
        root.addView(createBottomBar())

        setContentView(root)
        switchTab(0)
    }

    // ================= HEADER POKÉDEX =================
    private fun createPokedexHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#D62839")) // Rojo Pokédex
            setPadding(dp(16), dp(32), dp(16), dp(12))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Gran lente azul Pokédex
        val lens = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#38B6FF"))
                setStroke(dp(3), Color.WHITE)
            }
        }
        topRow.addView(lens)

        // Mini LEDs rojo, amarillo y verde
        val leds = arrayOf("#FF3B30", "#FFCC00", "#34C759")
        for (col in leds) {
            topRow.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(12), dp(12)).apply { leftMargin = dp(8) }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(col))
                }
            })
        }

        val title = TextView(this).apply {
            text = "FULLDEX RECOMP"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        topRow.addView(title)
        header.addView(topRow)

        // Borde biselado metálico inferior
        val bevel = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(4)).apply { topMargin = dp(8) }
            setBackgroundColor(Color.parseColor("#8B0000"))
        }
        header.addView(bevel)
        return header
    }

    // ================= BARRA INFERIOR =================
    private fun createBottomBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#121824"))
            setPadding(0, dp(6), 0, dp(10))
            weightSum = 4f
        }

        val titles = arrayOf("JUEGOS", "BUILD 3DS", "AJUSTES", "MOTORES")
        val icons = arrayOf("🎮", "⚡", "⚙", "🧩")
        tabButtons = Array(4) { idx ->
            TextView(this).apply {
                text = "${icons[idx]}\n${titles[idx]}"
                textSize = 10f
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (idx == 0) Color.parseColor("#38B6FF") else Color.parseColor("#7A8A9E"))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setOnClickListener { switchTab(idx) }
            }
        }
        tabButtons.forEach { bar.addView(it) }
        return bar
    }

    private fun switchTab(idx: Int) {
        currentTab = idx
        for (i in tabButtons.indices) {
            tabButtons[i].setTextColor(if (i == idx) Color.parseColor("#38B6FF") else Color.parseColor("#7A8A9E"))
        }
        contentFrame.removeAllViews()
        when (idx) {
            0 -> renderGamesTab()
            1 -> renderBuildTab()
            2 -> renderSettingsTab()
            3 -> renderCoresTab()
        }
    }

    // ================= ENCONTRAR JUEGOS 3DS COMPILADOS =================
    private fun findCompiled3dsGame(): File? {
        val rootDir = getExternalFilesDir(null) ?: filesDir
        val gamesFolder = PocketNativeBridge.getGamesFolder(rootDir)
        if (!gamesFolder.isDirectory) return null
        val list = gamesFolder.listFiles() ?: return null
        // Busca cualquier carpeta de juego válida (ignora temporales que empiezan con punto)
        return list.firstOrNull { it.isDirectory && !it.name.startsWith(".") }
    }

    // ================= PESTAÑA 1: JUEGOS =================
    private fun renderGamesTab() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(80))
        }

        val addBtn = Button(this).apply {
            text = "+ AGREGAR ROM (3DS / NDS / GBA)"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D62839"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener { pickRomFile() }
        }
        col.addView(addBtn)

        val compiledGame = findCompiled3dsGame()

        // Banner si hay un juego ya compilado listo para jugar
        if (compiledGame != null) {
            val banner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#152C1D"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#34C759"))
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
            }
            banner.addView(TextView(this).apply {
                text = "✓ JUEGO 3DS COMPILADO LISTO"
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#34C759"))
            })
            banner.addView(TextView(this).apply {
                text = "Carpeta: ${compiledGame.name}"
                textSize = 13f
                setTextColor(Color.WHITE)
            })

            val btnLaunch = Button(this).apply {
                text = "▶ INICIAR JUEGO (3DS POCKET NATIVE)"
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#34C759"))
                    cornerRadius = dp(10).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                setOnClickListener { launch3dsGame(compiledGame) }
            }
            banner.addView(btnLaunch)
            col.addView(banner)
        }

        // Corregido: Si roms está vacío, muestra el texto solo. Si NO está vacío, solo muestra las tarjetas
        if (roms.isEmpty()) {
            col.addView(TextView(this).apply {
                text = "\n\nTu Pokédex de juegos esta vacia.\nToca el boton rojo para seleccionar un juego desde tu telefono."
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#7A8A9E"))
            })
        } else {
            col.addView(TextView(this).apply {
                text = "\nBIBLIOTECA DETECTADA (${roms.size})"
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#38B6FF"))
            })

            for ((pos, rom) in roms.withIndex()) {
                col.addView(createRomCard(pos, rom, compiledGame))
            }
        }

        scroll.addView(col)
        contentFrame.addView(scroll)
    }

    private fun createRomCard(pos: Int, rom: RomEntry, compiledGame: File?): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#151D2A"))
                cornerRadius = dp(14).toFloat()
                val strokeColor = when (rom.system) {
                    "3DS" -> if (compiledGame != null) "#34C759" else "#D62839"
                    "NDS" -> "#38B6FF"
                    "GBA" -> "#34C759"
                    else -> "#555F73"
                }
                setStroke(dp(1), Color.parseColor(strokeColor))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }

        val icon = TextView(this).apply {
            text = when (rom.system) {
                "3DS" -> "3D"
                "NDS" -> "DS"
                "GBA" -> "GB"
                else -> "ROM"
            }
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(when (rom.system) {
                    "3DS" -> Color.parseColor("#D62839")
                    "NDS" -> Color.parseColor("#1E88E5")
                    "GBA" -> Color.parseColor("#2E7D32")
                    else -> Color.parseColor("#37474F")
                })
            }
        }
        card.addView(icon)

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
        }
        info.addView(TextView(this).apply {
            text = rom.name
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        info.addView(TextView(this).apply {
            text = if (rom.system == "3DS" && compiledGame != null) "Sistema: 3DS (¡Compilado!)" else "Sistema: ${rom.system}"
            textSize = 11f
            setTextColor(if (rom.system == "3DS" && compiledGame != null) Color.parseColor("#34C759") else Color.parseColor("#8E9DB2"))
        })
        card.addView(info)

        val btnAction = Button(this).apply {
            text = if (rom.system == "3DS" && compiledGame != null) "JUGAR" else if (rom.system == "3DS") "BUILD" else "JUGAR"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(if (rom.system == "3DS" && compiledGame != null) Color.parseColor("#2E7D32") else Color.parseColor("#223048"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { handleGameAction(rom, compiledGame) }
        }
        card.addView(btnAction)

        val btnDel = Button(this).apply {
            text = "✕"
            textSize = 13f
            setTextColor(Color.parseColor("#FF5C5C"))
            background = null
            setOnClickListener {
                roms.removeAt(pos)
                LibraryStore.save(this@MainActivity, roms)
                renderGamesTab()
            }
        }
        card.addView(btnDel)

        return card
    }

    private fun handleGameAction(rom: RomEntry, compiledGame: File?) {
        when (rom.system) {
            "3DS" -> {
                if (compiledGame != null) {
                    launch3dsGame(compiledGame)
                } else {
                    switchTab(1)
                    Toast.makeText(this, "Seleccionado para compilar: ${rom.name}", Toast.LENGTH_SHORT).show()
                }
            }
            "NDS" -> {
                startActivity(Intent(this, BattleDemoActivity::class.java))
                Toast.makeText(this, "NDS Battle Merge (Core NooDS entra en Hito 5)", Toast.LENGTH_SHORT).show()
            }
            "GBA" -> {
                Toast.makeText(this, "GBA Recomp (Core entra en Hito 6)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun launch3dsGame(gameFolder: File) {
        val prefs = getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
        val intent = Intent(this, Game::class.java).apply {
            putExtra("game", gameFolder.absolutePath)
            putExtra("root", PocketNativeBridge.getRootFolder(gameFolder).absolutePath)
            putExtra("orientation", prefs.getString("orientation", "auto"))
        }
        startActivity(intent)
    }

    // ================= PESTAÑA 2: COMPILADOR 3DS =================
    private fun renderBuildTab() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(80))
        }

        col.addView(TextView(this).apply {
            text = "RECOMPILADOR 3DS (POCKET NATIVE NATIVE)"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38B6FF"))
        })

        // Diagnóstico de CPU con tu parche
        val verdictStr = try { PocketNativeBridge.judge() } catch (_: Exception) { "warned\n2\nDiagnostico activo" }
        val parts = verdictStr.split("\n")
        val tier = if (parts.isNotEmpty()) parts[0].lowercase() else "warned"
        val jobs = if (parts.size > 1) parts[1] else "2"
        val why = if (parts.size > 2) parts[2] else ""

        val diagCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#151D2A"))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor(if (tier == "fine") "#34C759" else "#FFCC00"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        diagCard.addView(TextView(this).apply {
            text = "ESTADO DE HARDWARE: ${tier.uppercase()}"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(if (tier == "fine") "#34C759" else "#FFCC00"))
        })
        diagCard.addView(TextView(this).apply {
            text = "Hilos de compilacion: $jobs\n$why\n(Parche activo: CPUs lentas desbloqueadas a Warned)"
            textSize = 11f
            setTextColor(Color.parseColor("#A4B3C6"))
        })
        col.addView(diagCard)

        val roms3ds = roms.filter { it.system == "3DS" }
        col.addView(TextView(this).apply {
            text = "\nROMs 3DS listas para compilar: ${roms3ds.size}"
            textSize = 13f
            setTextColor(Color.WHITE)
        })

        val btnBuild = Button(this).apply {
            text = if (tier == "fine") "INICIAR COMPILACION NATIVA" else "⚡ COMPILAR DE TODOS MODOS (BUILD ANYWAY)"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D62839"))
                cornerRadius = dp(14).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
            isEnabled = !isBuilding && roms3ds.isNotEmpty()
            setOnClickListener {
                start3dsBuild(roms3ds)
            }
        }
        col.addView(btnBuild)

        val logBox = TextView(this).apply {
            text = "\n[LOG DE COMPILACION]\n$buildLogText"
            textSize = 11f
            setTextColor(Color.parseColor("#7A8A9E"))
        }
        col.addView(logBox)

        scroll.addView(col)
        contentFrame.addView(scroll)
    }

    private fun start3dsBuild(romList: List<RomEntry>) {
        isBuilding = true
        buildLogText = "Iniciando servicio de construccion nativa (NDK + LLVM 18)...\n"
        switchTab(1)

        val rootDir = getExternalFilesDir(null) ?: filesDir
        val romUris = ArrayList<String>()
        val romNames = ArrayList<String>()
        romList.forEach {
            romUris.add(it.uriString)
            romNames.add(it.name)
        }

        val receiver = object : ResultReceiver(Handler(Looper.getMainLooper())) {
            override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                val err = resultData?.getString("error")
                val built = resultData?.getInt("built", 0) ?: 0
                if (err != null && err.isNotEmpty()) {
                    buildLogText += "Error: $err\n"
                } else if (resultCode == 3) { // FINISHED
                    buildLogText += "¡Compilacion completada con exito! Juegos listos: $built\n"
                    isBuilding = false
                    Toast.makeText(this@MainActivity, "¡Juego compilado listo! Ve a la pestaña Juegos para jugar.", Toast.LENGTH_LONG).show()
                } else {
                    buildLogText += "Progreso de recompilacion...\n"
                }
                if (currentTab == 1) switchTab(1)
            }
        }

        val buildIntent = Intent(this, Builder::class.java).apply {
            putStringArrayListExtra("roms", romUris)
            putStringArrayListExtra("names", romNames)
            putExtra("root", rootDir.absolutePath)
            putExtra("jobs", 2)
            putExtra("precache", true)
            putExtra("receiver", receiver)
        }
        startForegroundService(buildIntent)
    }

    // ================= PESTAÑA 3: AJUSTES (SECCIONES SEPARADAS) =================
    private fun renderSettingsTab() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(80))
        }

        col.addView(TextView(this).apply {
            text = "CENTRO DE AJUSTES FULLDEX"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38B6FF"))
        })

        val prefs = getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)

        // ---------------- SECCIÓN 1: 3DS POCKET NATIVE ----------------
        col.addView(createSectionHeader("AJUSTES DE NINTENDO 3DS (POCKET NATIVE)", "#D62839"))

        // Opción OpenGL ES / Vulkan (oficial de Pocket Native v0.7.1)
        val currentRenderer = prefs.getString("renderer", "vulkan") ?: "vulkan"
        col.addView(createSettingSelector(
            "Backend Grafico (Motor 3DS)",
            arrayOf("Vulkan (Por defecto)", "OpenGL ES (GLES)"),
            if (currentRenderer == "gles") 1 else 0
        ) { pos ->
            val choice = if (pos == 1) "gles" else "vulkan"
            prefs.edit().putString("renderer", choice).apply()
            try {
                // Configura en settings.toml a través de la API oficial de Drivers
                io.github.pocketnative.PocketNativeBridge.useRenderer(this, choice)
                Toast.makeText(this, "Motor grafico cambiado a: ${choice.uppercase()}", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {}
        })

        // Selector Resolución
        col.addView(createSettingSelector(
            "Resolucion de Renderizado (PICA200)",
            arrayOf("1.0x (Nativa 240p)", "2.0x (480p HD)", "3.0x (720p)", "4.0x (1080p)"),
            prefs.getInt("res_idx", 1)
        ) { pos ->
            prefs.edit().putInt("res_idx", pos).apply()
        })

        // Selector Orientación
        col.addView(createSettingSelector(
            "Orientacion de Pantalla 3DS",
            arrayOf("Auto (Sensor)", "Landscape (Horizontal)", "Portrait (Vertical)"),
            when (prefs.getString("orientation", "auto")) {
                "landscape" -> 1
                "portrait" -> 2
                else -> 0
            }
        ) { pos ->
            val v = when (pos) { 1 -> "landscape"; 2 -> "portrait"; else -> "auto" }
            prefs.edit().putString("orientation", v).apply()
        })

        // Drivers Vulkan / Turnip
        val drivers = PocketNativeBridge.listDrivers(this)
        val driverNames = if (drivers.isNotEmpty()) drivers.toTypedArray() else arrayOf("Vulkan del Sistema", "Turnip Adreno")
        col.addView(createSettingSelector(
            "Driver Vulkan GPU",
            driverNames,
            0
        ) { pos ->
            PocketNativeBridge.chooseDriver(this, driverNames[pos])
        })

        // ---------------- SECCIÓN 2: BATTLE MERGE POKÉMON ----------------
        col.addView(createSectionHeader("PANTALLA & BATTLE MERGE (POKÉMON)", "#E03A4E"))
        val btnMerge = Button(this).apply {
            text = "🎮 ABRIR EDITOR TACTIL BATTLE MERGE"
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E03A4E"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
            setOnClickListener { startActivity(Intent(this@MainActivity, BattleDemoActivity::class.java)) }
        }
        col.addView(btnMerge)

        // ---------------- SECCIÓN 3: NINTENDO DS ----------------
        col.addView(createSectionHeader("AJUSTES DE NINTENDO DS", "#38B6FF"))
        col.addView(createSettingSelector(
            "Renderizador 3D DS (Core NooDS)",
            arrayOf("Software 3D (Preciso)", "Hardware OpenGL (Rapido)"),
            0
        ) { /* se guardará al activar NooDS */ })

        // ---------------- SECCIÓN 4: GAME BOY ADVANCE ----------------
        col.addView(createSectionHeader("AJUSTES DE GAME BOY ADVANCE (GBARECOMP)", "#34C759"))
        col.addView(createSettingSelector(
            "Filtro de Color GBA",
            arrayOf("Color LCD Original", "Realce Saturado (Moderno)"),
            0
        ) { /* se guardará con gbarecomp */ })

        scroll.addView(col)
        contentFrame.addView(scroll)
    }

    private fun createSectionHeader(title: String, colorHex: String): View {
        return TextView(this).apply {
            text = "\n$title"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(colorHex))
            setPadding(0, dp(10), 0, dp(4))
        }
    }

    private fun createSettingSelector(title: String, options: Array<String>, current: Int, onSelect: (Int) -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#151D2A"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        box.addView(TextView(this).apply {
            text = title
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, options)
            setSelection(current)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p0: AdapterView<*>?, p1: View?, pos: Int, p3: Long) {
                    onSelect(pos)
                }
                override fun onNothingSelected(p0: AdapterView<*>?) {}
            }
        }
        box.addView(spinner)
        return box
    }

    // ================= PESTAÑA 4: MOTORES =================
    private fun renderCoresTab() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(80))
        }

        col.addView(TextView(this).apply {
            text = "HUB DE MOTORES FULLDEX RECOMP"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#38B6FF"))
        })

        col.addView(createCoreStatusCard(
            "NINTENDO 3DS",
            "Pocket Native (3dsrecomp + Zakuro)",
            "Libreria libpocketnative.so compilada e integrada en el APK. Parche phone.rs activo, shaders LARGEST a 2GB y soporte Vulkan/GLES.",
            "#D62839",
            true
        ))

        col.addView(createCoreStatusCard(
            "NINTENDO DS",
            "Core Emulador NooDS / melonDS",
            "Compilacion como modulo libnoods_core.so directo para correr dentro de BattleMergeRenderer sin apps externas.",
            "#38B6FF",
            false
        ))

        col.addView(createCoreStatusCard(
            "GAME BOY ADVANCE",
            "GBARecomp (mstan/gbarecomp)",
            "Compilacion nativa estatica C++ juego por juego conectada al motor de renderizado.",
            "#34C759",
            false
        ))

        scroll.addView(col)
        contentFrame.addView(scroll)
    }

    private fun createCoreStatusCard(title: String, subtitle: String, desc: String, colorHex: String, integrated: Boolean): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#151D2A"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor(colorHex))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }

            addView(TextView(this@MainActivity).apply {
                text = "$title • ${if (integrated) "INTEGRADO ✅" else "PROXIMO HITO ⏳"}"
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(colorHex))
                textSize = 13f
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, dp(2), 0, dp(4))
            })
            addView(TextView(this@MainActivity).apply {
                text = desc
                textSize = 11f
                setTextColor(Color.parseColor("#8FA3D0"))
            })
        }
    }

    // ================= SELECTOR DE ARCHIVOS =================
    private fun pickRomFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_PICK_ROM)
    }

    @Deprecated("Compatibilidad")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_ROM && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {}

            val fileName = queryFileName(uri)
            val sys = LibraryStore.detectSystem(fileName)
            if (roms.none { it.uriString == uri.toString() }) {
                roms.add(RomEntry(fileName, uri.toString(), sys))
                LibraryStore.save(this, roms)
                renderGamesTab()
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

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
