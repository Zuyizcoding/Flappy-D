package com.flappyd

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

/**
 * Two-layer parallax background: sky gradient + scrolling clouds + ground strip.
 */
class Background(private val screenW: Int, private val screenH: Int) {

    private var farOffset  = 0f
    private var nearOffset = 0f

    private val skyPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, screenH.toFloat(),
            Color.rgb(70, 130, 200), Color.rgb(135, 206, 235),
            Shader.TileMode.CLAMP
        )
    }
    private val cloudPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 220 }
    private val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(139, 105, 20) }
    private val grassPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(60, 160, 60)  }

    // Cloud positions (x %, y %) relative to screen
    private val clouds = arrayOf(
        floatArrayOf(0.10f, 0.12f), floatArrayOf(0.45f, 0.08f),
        floatArrayOf(0.72f, 0.18f), floatArrayOf(0.25f, 0.25f),
        floatArrayOf(0.88f, 0.10f)
    )

    fun update(pipeSpeed: Float) {
        farOffset  = (farOffset  + pipeSpeed * 0.5f) % screenW
        nearOffset = (nearOffset + pipeSpeed)         % screenW
    }

    fun reset() { farOffset = 0f; nearOffset = 0f }

    fun draw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), skyPaint)

        val groundH = screenH / 12
        val skyH    = (screenH - groundH).toFloat()
        for (cp in clouds) {
            val cx = (cp[0] * screenW - farOffset + screenW) % screenW
            val cy = cp[1] * skyH
            val cw = screenW * 0.22f; val ch = screenH * 0.05f
            // Draw twice for seamless horizontal loop
            for (offset in intArrayOf(0, screenW)) {
                canvas.drawOval(cx - cw/2 + offset, cy - ch/2,
                                cx + cw/2 + offset, cy + ch/2, cloudPaint)
            }
        }
        canvas.drawRect(0f, skyH, screenW.toFloat(), screenH.toFloat(), groundPaint)
        canvas.drawRect(0f, skyH, screenW.toFloat(), skyH + groundH / 3f, grassPaint)
    }
}
