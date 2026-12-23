package com.fulldex.launcher

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class BattleDemoActivity : Activity() {
    companion object {
        private const val PREFS = "fulldex_hud"
    }

    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: BattleMergeRenderer

    private fun loadHudPrefs() {
        val p = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        renderer.overlayOpacity = p.getFloat("opacity", 0.90f)
        renderer.chromaCut = p.getFloat("chroma", 0.16f)
        renderer.overlayCenterX = p.getFloat("cx", 0.50f)
        renderer.overlayCenterY = p.getFloat("cy", 0.75f)
        renderer.overlayScale = p.getFloat("scale", 0.52f)
    }

    private fun saveHudPrefs() {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("opacity", renderer.overlayOpacity)
            .putFloat("chroma", renderer.chromaCut)
            .putFloat("cx", renderer.overlayCenterX)
            .putFloat("cy", renderer.overlayCenterY)
            .putFloat("scale", renderer.overlayScale)
            .apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        renderer = BattleMergeRenderer()
        loadHudPrefs()

        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            setOnTouchListener { v, event ->
                val nx = if (v.width > 0) event.x / v.width else 0f
                val ny = if (v.height > 0) event.y / v.height else 0f
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        renderer.updateTouch(true, nx, ny) { saveHudPrefs() }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        renderer.updateTouch(false, nx, ny)
                }
                true
            }
        }

        val root = FrameLayout(this)
        root.addView(glView, FrameLayout.LayoutParams(-1, -1))

        val barScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 6, 12, 6)
            background = GradientDrawable().apply {
                setColor(Color.argb(185, 12, 16, 28))
                cornerRadius = 18f
            }
        }

        val btnBack = smallBtn("Volver") { finish() }
        val btnMode = smallBtn("Modo: Merge") {}
        btnMode.setOnClickListener {
            renderer.editHud = false
            renderer.autoBattle = false
            renderer.mode = (renderer.mode + 1) % 3
            btnMode.text = when (renderer.mode) {
                BattleMergeRenderer.MODE_CLASSIC -> "Modo: Clasico"
                BattleMergeRenderer.MODE_FULLSCREEN -> "Modo: FullDex"
                else -> "Modo: Merge"
            }
        }

        val btnEdit = smallBtn("Mover HUD: OFF") {}
        btnEdit.setOnClickListener {
            renderer.editHud = !renderer.editHud
            btnEdit.text = if (renderer.editHud) "Mover HUD: ON" else "Mover HUD: OFF"
            btnEdit.background = GradientDrawable().apply {
                setColor(if (renderer.editHud) Color.argb(230, 22, 165, 125) else Color.argb(210, 38, 92, 168))
                cornerRadius = 12f
            }
        }

        val btnAuto = smallBtn("Auto: ON") {}
        btnAuto.setOnClickListener {
            renderer.autoBattle = !renderer.autoBattle
            btnAuto.text = if (renderer.autoBattle) "Auto: ON" else "Auto: OFF"
        }

        val btnToggleBattle = smallBtn("Sim. Batalla") {
            NativeCore.toggleSimulatedBattle()
        }

        bar.addView(btnBack)
        bar.addView(btnMode)
        bar.addView(btnEdit)
        bar.addView(btnAuto)
        bar.addView(btnToggleBattle)
        bar.addView(sliderLabel("Tam"))
        bar.addView(makeSeek(60, ((renderer.overlayScale - 0.28f) * 100f).toInt().coerceIn(0, 60)) { p ->
            renderer.overlayScale = 0.28f + p / 100f
            saveHudPrefs()
        }, LinearLayout.LayoutParams(120, -2))
        bar.addView(sliderLabel("Recorte"))
        bar.addView(makeSeek(40, (renderer.chromaCut * 100f).toInt().coerceIn(0, 40)) { p ->
            renderer.chromaCut = p / 100f
            saveHudPrefs()
        }, LinearLayout.LayoutParams(120, -2))
        bar.addView(sliderLabel("Opac"))
        bar.addView(makeSeek(100, (renderer.overlayOpacity * 100f).toInt().coerceIn(10, 100)) { p ->
            renderer.overlayOpacity = p / 100f
            saveHudPrefs()
        }, LinearLayout.LayoutParams(120, -2))

        barScroll.addView(bar)
        val barLp = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = 10
        }
        root.addView(barScroll, barLp)
        setContentView(root)
    }

    private fun sliderLabel(txt: String) = TextView(this).apply {
        text = txt
        setTextColor(Color.WHITE)
        textSize = 11f
        setPadding(12, 0, 4, 0)
    }

    private fun makeSeek(maxVal: Int, initVal: Int, onChange: (Int) -> Unit) = SeekBar(this).apply {
        max = maxVal
        progress = initVal
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                if (fromUser) onChange(p)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun smallBtn(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            setPadding(14, 4, 14, 4)
            background = GradientDrawable().apply {
                setColor(Color.argb(210, 38, 92, 168))
                cornerRadius = 12f
            }
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = 8 }
            setOnClickListener { onClick() }
        }
    }

    override fun onResume() { super.onResume(); glView.onResume() }
    override fun onPause()  { super.onPause();  saveHudPrefs(); glView.onPause() }
}
