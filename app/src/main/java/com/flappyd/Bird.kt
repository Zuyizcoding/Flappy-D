package com.flappyd

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min

/**
 * Player bird drawn programmatically (yellow oval body, darker wing,
 * orange beak, black eye with white pupil).
 * Physics: velocity + gravity per frame; visual rotation follows velocity.
 */
class Bird(screenW: Int, screenH: Int) {

    var x = 0f
    var y = 0f
    var velocityY = 0f
    private var rotation = 0f
    private val size: Int = (screenW * 0.10f).toInt()
    
    private var gravity = 0f
    private var jumpForce = 0f
    private var maxFallSpeed = 0f

    private val bodyPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 210, 30) }
    private val wingPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(210, 160, 20) }
    private val beakPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 110, 0)  }
    private val eyePaint   = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK              }
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE              }

    init { reset(screenW, screenH) }

    fun reset(screenW: Int, screenH: Int) {
        // Base scale off a standard 1080x2400 device so physics stay 'floaty' as the user prefers
        val scaleY = screenH / 2400f
        gravity = 0.6f * scaleY
        jumpForce = -14f * scaleY
        maxFallSpeed = 20f * scaleY
        
        x = screenW / 4f; y = screenH / 2f; velocityY = 0f; rotation = 0f
    }

    fun update() {
        velocityY = min(velocityY + gravity, maxFallSpeed)
        y        += velocityY
        
        // Scale rotation speed somewhat relative to the base dimension
        val visualVel = velocityY / (maxFallSpeed / 20f)
        rotation  = max(-30f, min(90f, visualVel * 3f))
    }

    fun jump() { velocityY = jumpForce }

    /** Shrunk AABB for fair collision. */
    fun getHitbox(): RectF {
        val shrink = size * (1f - Constants.BIRD_HITBOX_SHRINK) / 2f
        val hs = size / 2f
        return RectF(x - hs + shrink, y - hs + shrink, x + hs - shrink, y + hs - shrink)
    }

    fun draw(canvas: Canvas) {
        canvas.save()
        canvas.rotate(rotation, x, y)
        val hs = size / 2f

        // Wing (behind body)
        canvas.drawOval(RectF(x - hs, y - size / 6f, x + hs * 0.4f, y + size / 3f), wingPaint)
        // Body
        canvas.drawOval(RectF(x - hs, y - hs, x + hs, y + hs), bodyPaint)
        // Eye
        val eyeX = x + hs * 0.5f; val eyeY = y - hs * 0.35f
        canvas.drawCircle(eyeX, eyeY, size / 8f, eyePaint)
        canvas.drawCircle(eyeX + size / 22f, eyeY - size / 22f, size / 16f, pupilPaint)
        // Beak
        canvas.drawOval(RectF(x + hs * 0.5f, y - hs * 0.2f, x + hs * 1.5f, y + hs * 0.2f), beakPaint)

        canvas.restore()
    }
}
