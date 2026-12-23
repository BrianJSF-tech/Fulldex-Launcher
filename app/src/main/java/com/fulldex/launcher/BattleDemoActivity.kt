package com.fulldex.launcher

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class BattleDemoActivity : Activity() {
    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: BattleMergeRenderer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        renderer = BattleMergeRenderer()
        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            setOnTouchListener { v, event ->
                val nx = if (v.width > 0) event.x / v.width else 0f
                val ny = if (v.height > 0) event.y / v.height else 0f
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> renderer.updateTouch(true, nx, ny)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> renderer.updateTouch(false, nx, ny)
                }
                true
            }
        }

        val root = FrameLayout(this)
        root.addView(glView, FrameLayout.LayoutParams(-1, -1))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 8, 16, 8)
            background = GradientDrawable().apply {
                setColor(Color.argb(170, 12, 16, 28))
                cornerRadius = 18f
            }
        }

        val btnBack = smallBtn("Volver") { finish() }
        val btnMode = smallBtn("Modo: Merge") {}
        btnMode.setOnClickListener {
            renderer.autoBattle = false
            renderer.mode = (renderer.mode + 1) % 3
            btnMode.text = when (renderer.mode) {
                BattleMergeRenderer.MODE_CLASSIC -> "Modo: Clasico"
                BattleMergeRenderer.MODE_FULLSCREEN -> "Modo: FullDex"
                else -> "Modo: Merge"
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

        val lblChroma = TextView(this).apply {
            text = "Recorte"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(14, 0, 6, 0)
        }
        val seekChroma = SeekBar(this).apply {
            max = 40
            progress = 16
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    renderer.chromaCut = p / 100f
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val lblAlpha = TextView(this).apply {
            text = "Opacidad"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(10, 0, 6, 0)
        }
        val seekAlpha = SeekBar(this).apply {
            max = 100
            progress = 90
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    renderer.overlayOpacity = p / 100f
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        bar.addView(btnBack)
        bar.addView(btnMode)
        bar.addView(btnAuto)
        bar.addView(btnToggleBattle)
        bar.addView(lblChroma)
        bar.addView(seekChroma, LinearLayout.LayoutParams(150, -2))
        bar.addView(lblAlpha)
        bar.addView(seekAlpha, LinearLayout.LayoutParams(150, -2))

        val barLp = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = 10
        }
        root.addView(bar, barLp)
        setContentView(root)
    }

    private fun smallBtn(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(Color.WHITE)
            setPadding(16, 4, 16, 4)
            background = GradientDrawable().apply {
                setColor(Color.argb(210, 38, 92, 168))
                cornerRadius = 12f
            }
            val lp = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = 8 }
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    override fun onResume() { super.onResume(); glView.onResume() }
    override fun onPause()  { super.onPause();  glView.onPause() }
}
