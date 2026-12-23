package com.fulldex.launcher

import java.nio.ByteBuffer

object NativeCore {
    init {
        System.loadLibrary("fulldex_core")
    }

    external fun initCore(): Boolean
    external fun stepFrame(touching: Boolean, tx: Float, ty: Float)
    external fun copyTopRgba(dst: ByteBuffer)
    external fun copyBotRgba(dst: ByteBuffer)
    external fun readBattleFlag(): Int
    external fun toggleSimulatedBattle()
}
