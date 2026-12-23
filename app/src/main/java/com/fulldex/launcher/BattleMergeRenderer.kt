package com.fulldex.launcher

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class BattleMergeRenderer : GLSurfaceView.Renderer {
    companion object {
        const val MODE_CLASSIC = 0
        const val MODE_FULLSCREEN = 1
        const val MODE_BATTLE_MERGE = 2
        const val TOP_W = 400
        const val TOP_H = 240
        const val BOT_W = 320
        const val BOT_H = 240
    }

    @Volatile var mode = MODE_BATTLE_MERGE
    @Volatile var autoBattle = true
    @Volatile var editHud = false
    @Volatile var overlayOpacity = 0.90f
    @Volatile var chromaCut = 0.16f
    @Volatile var overlayCenterX = 0.50f
    @Volatile var overlayCenterY = 0.75f
    @Volatile var overlayScale = 0.52f

    @Volatile private var touching = false
    @Volatile private var touchX = 0f
    @Volatile private var touchY = 0f
    @Volatile private var dragging = false

    private var program = 0
    private var topTex = 0
    private var botTex = 0
    private var uTopTex = 0
    private var uBotTex = 0
    private var uMode = 0
    private var uTopRect = 0
    private var uBotRect = 0
    private var uOpacity = 0
    private var uChromaCut = 0
    private var uShowBorder = 0

    private val topBuf: ByteBuffer = ByteBuffer.allocateDirect(TOP_W * TOP_H * 4).order(ByteOrder.nativeOrder())
    private val botBuf: ByteBuffer = ByteBuffer.allocateDirect(BOT_W * BOT_H * 4).order(ByteOrder.nativeOrder())

    private val quadBuf: FloatBuffer = ByteBuffer.allocateDirect(4 * 4 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(
            -1f, -1f, 0f, 1f,
             1f, -1f, 1f, 1f,
            -1f,  1f, 0f, 0f,
             1f,  1f, 1f, 0f
        ))
        position(0)
    }

    private val botRect = floatArrayOf(0.24f, 0.55f, 0.76f, 0.97f)
    private val topRect = floatArrayOf(0f, 0f, 1f, 1f)

    private fun computeMergeRect(out: FloatArray) {
        val hw = (overlayScale * 0.5f).coerceIn(0.14f, 0.45f)
        val hh = (overlayScale * 0.39f).coerceIn(0.11f, 0.42f)
        val cx = overlayCenterX.coerceIn(hw, 1f - hw)
        val cy = overlayCenterY.coerceIn(hh, 1f - hh)
        out[0] = cx - hw
        out[1] = cy - hh
        out[2] = cx + hw
        out[3] = cy + hh
    }

    fun updateTouch(down: Boolean, nx: Float, ny: Float, onHudMoved: (() -> Unit)? = null) {
        if (!down) {
            touching = false
            dragging = false
            return
        }

        val eff = currentEffectiveMode()
        if (editHud && eff == MODE_BATTLE_MERGE) {
            touching = false
            dragging = true
            val hw = (overlayScale * 0.5f).coerceIn(0.14f, 0.45f)
            val hh = (overlayScale * 0.39f).coerceIn(0.11f, 0.42f)
            overlayCenterX = nx.coerceIn(hw, 1f - hw)
            overlayCenterY = ny.coerceIn(hh, 1f - hh)
            onHudMoved?.invoke()
            return
        }

        if (eff == MODE_FULLSCREEN) {
            touching = false
            return
        }
        val r = botRect
        if (nx >= r[0] && nx <= r[2] && ny >= r[1] && ny <= r[3]) {
            touchX = ((nx - r[0]) / (r[2] - r[0])).coerceIn(0f, 1f)
            touchY = ((ny - r[1]) / (r[3] - r[1])).coerceIn(0f, 1f)
            touching = true
        } else {
            touching = false
        }
    }

    private fun currentEffectiveMode(): Int {
        if (editHud) return MODE_BATTLE_MERGE
        if (autoBattle) {
            return if (NativeCore.readBattleFlag() == 1) MODE_BATTLE_MERGE else MODE_FULLSCREEN
        }
        return mode
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        NativeCore.initCore()
        GLES30.glClearColor(0.05f, 0.07f, 0.12f, 1f)

        val vsSrc = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUv;
            out vec2 vUv;
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
                vUv = aUv;
            }
        """.trimIndent()

        val fsSrc = """
            #version 300 es
            precision mediump float;
            in vec2 vUv;
            out vec4 fragColor;

            uniform sampler2D uTopTex;
            uniform sampler2D uBotTex;
            uniform int uMode;
            uniform vec4 uTopRect;
            uniform vec4 uBotRect;
            uniform float uOpacity;
            uniform float uChromaCut;
            uniform int uShowBorder;

            void main() {
                vec4 outCol = vec4(0.05, 0.07, 0.12, 1.0);

                if (vUv.x >= uTopRect.x && vUv.x <= uTopRect.z &&
                    vUv.y >= uTopRect.y && vUv.y <= uTopRect.w) {
                    vec2 tUv = vec2(
                        (vUv.x - uTopRect.x) / (uTopRect.z - uTopRect.x),
                        (vUv.y - uTopRect.y) / (uTopRect.w - uTopRect.y)
                    );
                    outCol = texture(uTopTex, tUv);
                }

                if (uMode != 1 &&
                    vUv.x >= uBotRect.x && vUv.x <= uBotRect.z &&
                    vUv.y >= uBotRect.y && vUv.y <= uBotRect.w) {
                    vec2 bUv = vec2(
                        (vUv.x - uBotRect.x) / (uBotRect.z - uBotRect.x),
                        (vUv.y - uBotRect.y) / (uBotRect.w - uBotRect.y)
                    );
                    vec4 botCol = texture(uBotTex, bUv);
                    float alpha = (uMode == 2) ? uOpacity : 1.0;

                    if (uMode == 2 && uChromaCut > 0.0) {
                        vec3 bgKey = texture(uBotTex, vec2(0.02, 0.02)).rgb;
                        float dist = distance(botCol.rgb, bgKey);
                        alpha *= smoothstep(uChromaCut * 0.5, uChromaCut * 1.3, dist);
                    }
                    outCol = mix(outCol, vec4(botCol.rgb, 1.0), alpha);

                    if (uShowBorder == 1) {
                        float edge = 0.015;
                        if (bUv.x < edge || bUv.x > 1.0 - edge || bUv.y < edge || bUv.y > 1.0 - edge) {
                            outCol = vec4(0.25, 0.90, 1.0, 1.0);
                        }
                    }
                }

                fragColor = outCol;
            }
        """.trimIndent()

        program = createProgram(vsSrc, fsSrc)
        uTopTex = GLES30.glGetUniformLocation(program, "uTopTex")
        uBotTex = GLES30.glGetUniformLocation(program, "uBotTex")
        uMode = GLES30.glGetUniformLocation(program, "uMode")
        uTopRect = GLES30.glGetUniformLocation(program, "uTopRect")
        uBotRect = GLES30.glGetUniformLocation(program, "uBotRect")
        uOpacity = GLES30.glGetUniformLocation(program, "uOpacity")
        uChromaCut = GLES30.glGetUniformLocation(program, "uChromaCut")
        uShowBorder = GLES30.glGetUniformLocation(program, "uShowBorder")

        val ids = IntArray(2)
        GLES30.glGenTextures(2, ids, 0)
        topTex = ids[0]
        botTex = ids[1]

        initTex(topTex, TOP_W, TOP_H, topBuf)
        initTex(botTex, BOT_W, BOT_H, botBuf)
    }

    private fun initTex(texId: Int, w: Int, h: Int, buf: ByteBuffer) {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        buf.position(0)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        NativeCore.stepFrame(touching, touchX, touchY)
        topBuf.position(0)
        botBuf.position(0)
        NativeCore.copyTopRgba(topBuf)
        NativeCore.copyBotRgba(botBuf)
        topBuf.position(0)
        botBuf.position(0)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, topTex)
        GLES30.glTexSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, TOP_W, TOP_H, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, topBuf)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, botTex)
        GLES30.glTexSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, BOT_W, BOT_H, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, botBuf)

        val effMode = currentEffectiveMode()
        if (effMode == MODE_CLASSIC) {
            topRect[0] = 0.02f; topRect[1] = 0.14f; topRect[2] = 0.54f; topRect[3] = 0.86f
            botRect[0] = 0.56f; botRect[1] = 0.18f; botRect[2] = 0.98f; botRect[3] = 0.82f
        } else {
            topRect[0] = 0f; topRect[1] = 0f; topRect[2] = 1f; topRect[3] = 1f
            computeMergeRect(botRect)
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(program)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, topTex)
        GLES30.glUniform1i(uTopTex, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, botTex)
        GLES30.glUniform1i(uBotTex, 1)

        GLES30.glUniform1i(uMode, effMode)
        GLES30.glUniform4fv(uTopRect, 1, topRect, 0)
        GLES30.glUniform4fv(uBotRect, 1, botRect, 0)
        GLES30.glUniform1f(uOpacity, overlayOpacity)
        GLES30.glUniform1f(uChromaCut, chromaCut)
        GLES30.glUniform1i(uShowBorder, if (editHud && effMode == MODE_BATTLE_MERGE) 1 else 0)

        quadBuf.position(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, quadBuf)
        GLES30.glEnableVertexAttribArray(0)
        quadBuf.position(2)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, quadBuf)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun compileShader(type: Int, src: String): Int {
        val sh = GLES30.glCreateShader(type)
        GLES30.glShaderSource(sh, src)
        GLES30.glCompileShader(sh)
        val ok = IntArray(1)
        GLES30.glGetShaderiv(sh, GLES30.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) Log.e("FullDexGL", "Shader error: ${GLES30.glGetShaderInfoLog(sh)}")
        return sh
    }

    private fun createProgram(vs: String, fs: String): Int {
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, compileShader(GLES30.GL_VERTEX_SHADER, vs))
        GLES30.glAttachShader(p, compileShader(GLES30.GL_FRAGMENT_SHADER, fs))
        GLES30.glLinkProgram(p)
        return p
    }
}
