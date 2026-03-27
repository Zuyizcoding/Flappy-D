package com.flappyd

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_AI_MODE = "ai_mode"
    }

    private lateinit var gameView: GameView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        val aiMode = intent.getBooleanExtra(EXTRA_AI_MODE, false)
        gameView = GameView(this, aiMode)
        setContentView(gameView)

        @Suppress("DEPRECATION")
        gameView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )
    }

    override fun onResume() { super.onResume(); gameView.resumeGame() }
    override fun onPause()  { super.onPause();  gameView.pauseGame()  }
}
