package com.flappyd

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Core SurfaceView game engine.
 * State machine: WAITING → PLAYING → DEAD.
 * In AI mode the game auto-starts/restarts; AIController decides jumps.
 */
class GameView(context: Context, private val aiMode: Boolean) :
    SurfaceView(context), Runnable {

    private enum class State { WAITING, PLAYING, PAUSED, DEAD }

    @Volatile private var state     = State.WAITING
    @Volatile private var isRunning = false
    @Volatile private var jumpFlag  = false
    private var gameThread: Thread? = null
    private var aiDeadTicks = 0

    private var screenW = 0; private var screenH = 0
    private var surfaceReady = false

    // Game objects (initialised after surface size is known)
    private lateinit var bird        : Bird
    private lateinit var pipeManager : PipeManager
    private lateinit var background  : Background
    private lateinit var scoreManager: ScoreManager
    private lateinit var aiController: AIController

    // ── Pre-allocated paints ──────────────────────────────────────────────────
    private val overlayPaint  = Paint().apply { color = Color.argb(160, 0, 0, 0) }
    private val titlePaint    = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val scorePaint    = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 2f, 2f, Color.argb(120, 0, 0, 0))
    }
    private val hintPaint     = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; alpha = 210
    }
    private val btnGreenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(76, 175, 80) }
    private val btnRedPaint   = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(198, 40, 40) }
    private val btnTextPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }

    private var restartRect = RectF()
    private var menuRect    = RectF()
    private var pauseRect   = RectF()

    // ── SurfaceHolder callback ────────────────────────────────────────────────
    init {
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(h: SurfaceHolder) {}
            override fun surfaceChanged(h: SurfaceHolder, fmt: Int, w: Int, ht: Int) {
                if (!surfaceReady && w > 0 && ht > 0) {
                    screenW = w; screenH = ht
                    initGame()
                    surfaceReady = true
                }
            }
            override fun surfaceDestroyed(h: SurfaceHolder) = pauseGame()
        })
    }

    private fun initGame() {
        bird         = Bird(screenW, screenH)
        pipeManager  = PipeManager(screenW, screenH)
        background   = Background(screenW, screenH)
        scoreManager = ScoreManager(context)
        aiController = AIController(context)

        titlePaint.textSize   = screenH * 0.075f
        scorePaint.textSize   = screenH * 0.080f
        hintPaint.textSize    = screenH * 0.042f
        btnTextPaint.textSize = screenH * 0.038f

        val btnW = screenW * 0.36f; val btnH = screenH * 0.075f
        val btnY = screenH * 0.63f; val gap  = screenW * 0.04f
        val mid  = screenW / 2f
        restartRect = RectF(mid - btnW - gap/2, btnY, mid - gap/2,       btnY + btnH)
        menuRect    = RectF(mid + gap/2,         btnY, mid + btnW + gap/2, btnY + btnH)
        
        val pauseBtnSize = screenW * 0.12f
        pauseRect = RectF(screenW - pauseBtnSize - gap, gap, screenW - gap, gap + pauseBtnSize)
    }

    // ── Game loop ─────────────────────────────────────────────────────────────
    override fun run() {
        while (isRunning) {
            val t0 = System.currentTimeMillis()
            update(); render(); sleepForFPS(t0)
        }
    }

    private fun update() {
        if (!surfaceReady) return
        when (state) {
            State.WAITING -> { if (aiMode) state = State.PLAYING; return }
            State.DEAD    -> {
                if (aiMode && ++aiDeadTicks > 90) { resetGame(); aiDeadTicks = 0 }
                return
            }
            State.PAUSED  -> return
            State.PLAYING -> Unit
        }

        background.update(pipeManager.getCurrentSpeed())

        if (aiMode) {
            val next = pipeManager.getNextPipe(bird.x)
            if (aiController.shouldJump(bird, next, screenW, screenH)) bird.jump()
        } else if (jumpFlag) {
            bird.jump(); jumpFlag = false
        }

        bird.update()
        pipeManager.update(bird)

        val pts = pipeManager.collectScore()
        if (pts > 0) { scoreManager.increment(pts); pipeManager.syncSpeed(scoreManager.currentScore) }

        val hb = bird.getHitbox()
        if (hb.top <= 0 || hb.bottom >= screenH || pipeManager.checkCollision(hb)) {
            state = State.DEAD
            scoreManager.saveHighScore(context)
        }
    }

    private fun render() {
        val sh = holder
        if (!sh.surface.isValid) return
        val canvas: Canvas = sh.lockCanvas() ?: return
        try {
            if (!surfaceReady) { canvas.drawColor(Color.rgb(135, 206, 235)); return }
            background.draw(canvas)
            pipeManager.draw(canvas)
            bird.draw(canvas)
            drawScore(canvas)
            when (state) {
                State.WAITING -> drawWaiting(canvas)
                State.PLAYING -> drawPlaying(canvas)
                State.PAUSED  -> drawPaused(canvas)
                State.DEAD    -> drawGameOver(canvas)
                else          -> Unit
            }
        } finally {
            sh.unlockCanvasAndPost(canvas)
        }
    }

    // ── Draw helpers ──────────────────────────────────────────────────────────
    private fun drawScore(c: Canvas) =
        c.drawText(scoreManager.currentScore.toString(), screenW / 2f, screenH * 0.10f, scorePaint)

    private fun drawWaiting(c: Canvas) =
        c.drawText(if (aiMode) "AI Mode  •  Starting…" else "Tap to Start!",
                   screenW / 2f, screenH * 0.88f, hintPaint)

    private fun drawPlaying(c: Canvas) {
        c.drawRoundRect(pauseRect, 16f, 16f, overlayPaint)
        c.drawText("||", pauseRect.centerX(), pauseRect.centerY() + btnTextPaint.textSize/3f, btnTextPaint)
    }

    private fun drawPaused(c: Canvas) {
        // Semi-transparent dimming background
        c.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), overlayPaint)
        val cy = screenH / 2f
        c.drawText("PAUSED", screenW/2f, cy - screenH*0.10f, titlePaint)
        
        c.drawRoundRect(restartRect, 24f, 24f, btnGreenPaint)
        c.drawText("RESUME", restartRect.centerX(), restartRect.centerY() + btnTextPaint.textSize/3f, btnTextPaint)
        
        c.drawRoundRect(menuRect, 24f, 24f, btnRedPaint)
        c.drawText("MENU", menuRect.centerX(), menuRect.centerY() + btnTextPaint.textSize/3f, btnTextPaint)
    }

    private fun drawGameOver(c: Canvas) {
        c.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), overlayPaint)
        val cy = screenH / 2f
        c.drawText("GAME OVER",                       screenW/2f, cy - screenH*0.10f, titlePaint)
        c.drawText("Score: ${scoreManager.currentScore}", screenW/2f, cy,              scorePaint)
        c.drawText("Best:  ${scoreManager.highScore}",    screenW/2f, cy + screenH*0.07f, scorePaint)
        c.drawRoundRect(restartRect, 24f, 24f, btnGreenPaint)
        c.drawText("RESTART", restartRect.centerX(),
                   restartRect.centerY() + btnTextPaint.textSize/3f, btnTextPaint)
        c.drawRoundRect(menuRect, 24f, 24f, btnRedPaint)
        c.drawText("MENU", menuRect.centerX(),
                   menuRect.centerY() + btnTextPaint.textSize/3f, btnTextPaint)
    }

    private fun sleepForFPS(start: Long) {
        val sleep = 1000L / Constants.TARGET_FPS - (System.currentTimeMillis() - start)
        if (sleep > 0) try { Thread.sleep(sleep) } catch (e: InterruptedException) { Thread.currentThread().interrupt() }
    }

    // ── Touch ─────────────────────────────────────────────────────────────────
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action != MotionEvent.ACTION_DOWN) return true
        when (state) {
            State.WAITING -> { state = State.PLAYING; jumpFlag = true }
            State.PLAYING -> {
                if (pauseRect.contains(ev.x, ev.y)) state = State.PAUSED
                else jumpFlag = true
            }
            State.PAUSED  -> when {
                restartRect.contains(ev.x, ev.y) -> state = State.PLAYING
                menuRect.contains(ev.x, ev.y)    -> (context as? GameActivity)?.finish()
            }
            State.DEAD    -> when {
                restartRect.contains(ev.x, ev.y) -> resetGame()
                menuRect.contains(ev.x, ev.y)    -> (context as? GameActivity)?.finish()
            }
        }
        return true
    }

    // ── Public lifecycle ───────────────────────────────────────────────────────
    fun resetGame() {
        if (!surfaceReady) return
        bird.reset(screenW, screenH); pipeManager.reset()
        scoreManager.reset(); background.reset()
        jumpFlag = false; state = State.PLAYING
    }

    fun resumeGame() { isRunning = true; gameThread = Thread(this).also { it.start() } }

    fun pauseGame() {
        isRunning = false
        gameThread?.join(1000)
        gameThread = null
    }
}
