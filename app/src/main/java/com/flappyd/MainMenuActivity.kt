package com.flappyd

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainMenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_menu)
        refreshHighScore()
        findViewById<Button>(R.id.btn_play).setOnClickListener { startGame(false) }
        findViewById<Button>(R.id.btn_ai).setOnClickListener   { startGame(true)  }
    }

    override fun onResume() {
        super.onResume()
        refreshHighScore()
    }

    private fun refreshHighScore() {
        val score = ScoreManager(this).highScore
        findViewById<TextView>(R.id.tv_high_score)
            ?.text = getString(R.string.high_score_label, score)
    }

    private fun startGame(aiMode: Boolean) {
        startActivity(
            Intent(this, GameActivity::class.java)
                .putExtra(GameActivity.EXTRA_AI_MODE, aiMode)
        )
    }
}
