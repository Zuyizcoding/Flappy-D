package com.flappyd

/** All game tuning constants in one place. */
object Constants {
    const val GRAVITY               = 0.6f
    const val JUMP_FORCE            = -14f
    const val PIPE_SPEED_INIT       = 6f
    const val PIPE_SPEED_INC        = 0.3f    // added per 5 points
    const val PIPE_GAP_PX           = 400
    const val PIPE_SPAWN_INTERVAL_MS = 2000L
    const val BIRD_HITBOX_SHRINK    = 0.75f
    const val PREFS_NAME            = "flappyx_prefs"
    const val KEY_HIGH_SCORE        = "high_score"
    const val PLAYER_NAME           = "D"
    const val PIPE_POOL_SIZE        = 3
    const val TARGET_FPS            = 60
    const val NEAT_WINNER_ASSET     = "neat_winner.json"
}
