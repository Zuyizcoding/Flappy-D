package com.flappyd

import android.graphics.Canvas
import android.graphics.RectF

/** Manages a pool of Pipe objects — spawn timing, scrolling, speed scaling, score. */
class PipeManager(private val screenW: Int, private val screenH: Int) {

    private val pool = Array(Constants.PIPE_POOL_SIZE) { Pipe(screenW, screenH) }
    
    // Proportional speed scaling based on original 1080x2400 floaty physics
    private val scaleX = screenW / 1080f
    private val baseSpeed = 6f * scaleX
    private val speedInc  = 0.3f * scaleX
    private var currentSpeed = baseSpeed
    
    // Distance-based spawning (matches original 720px distance on 1080 width)
    private var lastSpawnedPipe: Pipe? = null
    private val spawnDistance = 720f * scaleX

    init { spawnPipe() }

    fun update(bird: Bird) {
        for (p in pool) {
            if (!p.isActive) continue
            p.x -= currentSpeed
            p.checkScore(bird.x)
            if (p.isOffScreen()) p.deactivate()
        }
        
        // Spawn based on exact pixel distance travelled by the last pipe
        if (lastSpawnedPipe == null || !lastSpawnedPipe!!.isActive || (screenW - lastSpawnedPipe!!.x) >= spawnDistance) {
            spawnPipe()
        }
    }

    private fun spawnPipe() {
        val p = pool.firstOrNull { !it.isActive }
        if (p != null) {
            val lastCenter = lastSpawnedPipe?.let { (it.gapTop + it.gapBottom) / 2f }
            p.activate(lastCenter)
            lastSpawnedPipe = p
        }
    }

    /** Returns points earned this frame (0 or 1). Must be called every update tick. */
    fun collectScore(): Int {
        var pts = 0
        for (p in pool) if (p.isActive && p.isNewScore) { p.clearNewScore(); pts++ }
        return pts
    }

    fun syncSpeed(score: Int) {
        currentSpeed = baseSpeed + (score / 5) * speedInc
    }

    fun checkCollision(hitbox: RectF) = pool.any { it.isActive && it.collidesWith(hitbox) }

    fun getNextPipe(birdX: Float): Pipe? =
        pool.filter { it.isActive && it.x + it.pipeWidth > birdX }.minByOrNull { it.x }

    fun draw(canvas: Canvas) = pool.forEach { if (it.isActive) it.draw(canvas) }

    fun reset() {
        pool.forEach { it.deactivate() }
        currentSpeed  = baseSpeed
        lastSpawnedPipe = null
        spawnPipe()
    }

    fun getCurrentSpeed() = currentSpeed
}
