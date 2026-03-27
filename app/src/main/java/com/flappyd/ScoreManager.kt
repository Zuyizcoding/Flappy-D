package com.flappyd

import android.content.Context

/** Tracks current score + high score; persists via SharedPreferences. */
class ScoreManager(context: Context) {

    var currentScore = 0
        private set
    var highScore = 0
        private set

    init { loadHighScore(context) }

    fun increment(points: Int) {
        currentScore += points
        if (currentScore > highScore) highScore = currentScore
    }

    fun reset() { currentScore = 0 }

    /** Call once on game-over — not every frame. */
    fun saveHighScore(context: Context) {
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(Constants.KEY_HIGH_SCORE, highScore)
            .apply()
    }

    private fun loadHighScore(context: Context) {
        highScore = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(Constants.KEY_HIGH_SCORE, 0)
    }
}
