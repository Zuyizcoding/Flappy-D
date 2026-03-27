package com.flappyd

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.random.Random

/**
 * A single pipe pair (top + bottom). Recycle via activate() — no new allocation.
 */
class Pipe(private val screenW: Int, private val screenH: Int) {

    var x = 0f
    var gapTop    = 0f   // bottom edge of top pipe
    var gapBottom = 0f   // top edge of bottom pipe

    private val scaleX = screenW / 1080f
    private val scaleY = screenH / 2400f
    val pipeWidth: Int = (194f * scaleX).toInt()

    var isActive   = false; private set
    var isNewScore = false; private set
    private var scored = false

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 184, 92) }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(40, 120, 40)
        strokeWidth = 4f
    }
    private val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(70, 160, 70) }

    fun activate(lastCenterY: Float? = null) {
        // Gap is fixed to ratio of original 400px on 2400h screen
        val gapSize = 400f * scaleY
        val margin = gapSize / 2f + 240f * scaleY
        
        var center = Random.nextInt(margin.toInt(), (screenH - margin).toInt()).toFloat()
        
        // Prevent impossible jumps by limiting max vertical delta (840px on 2400h)
        if (lastCenterY != null) {
            val maxDelta = 840f * scaleY 
            val minCenter = (lastCenterY - maxDelta).coerceAtLeast(margin)
            val maxCenter = (lastCenterY + maxDelta).coerceAtMost(screenH - margin)
            center = Random.nextInt(minCenter.toInt(), maxCenter.toInt() + 1).toFloat()
        }
        
        gapTop    = center - gapSize / 2f
        gapBottom = center + gapSize / 2f
        x         = screenW.toFloat()
        scored    = false
        isNewScore = false
        isActive  = true
    }

    fun deactivate()     { isActive = false }
    fun isOffScreen()    = x + pipeWidth < 0
    fun clearNewScore()  { isNewScore = false }

    fun checkScore(birdX: Float) {
        if (!scored && birdX > x + pipeWidth / 2f) { scored = true; isNewScore = true }
    }

    fun collidesWith(hitbox: RectF): Boolean {
        val top = RectF(x, 0f, x + pipeWidth, gapTop)
        val bot = RectF(x, gapBottom, x + pipeWidth, screenH.toFloat())
        return RectF.intersects(hitbox, top) || RectF.intersects(hitbox, bot)
    }

    fun draw(canvas: Canvas) {
        if (!isActive) return
        val cap = pipeWidth * 0.12f

        // Top pipe body + cap
        canvas.drawRect(x, 0f, x + pipeWidth, gapTop, bodyPaint)
        canvas.drawRect(x, 0f, x + pipeWidth, gapTop, borderPaint)
        canvas.drawRect(x - cap, gapTop - pipeWidth * 0.3f, x + pipeWidth + cap, gapTop, capPaint)
        canvas.drawRect(x - cap, gapTop - pipeWidth * 0.3f, x + pipeWidth + cap, gapTop, borderPaint)

        // Bottom pipe body + cap
        canvas.drawRect(x, gapBottom, x + pipeWidth, screenH.toFloat(), bodyPaint)
        canvas.drawRect(x, gapBottom, x + pipeWidth, screenH.toFloat(), borderPaint)
        canvas.drawRect(x - cap, gapBottom, x + pipeWidth + cap, gapBottom + pipeWidth * 0.3f, capPaint)
        canvas.drawRect(x - cap, gapBottom, x + pipeWidth + cap, gapBottom + pipeWidth * 0.3f, borderPaint)
    }
}
