package com.onetap.watch

import android.graphics.Color

/**
 * Shared neon colour palette used across the menu and every mini-game so the
 * whole app feels like one cohesive arcade.
 */
object Palette {
    val BG = Color.parseColor("#0B0E16")
    val BG_SOFT = Color.parseColor("#141A28")
    val TEXT = Color.parseColor("#EAF2FF")
    val TEXT_DIM = Color.parseColor("#8A97B0")

    val CYAN = Color.parseColor("#19E3FF")
    val PURPLE = Color.parseColor("#7C4DFF")
    val GREEN = Color.parseColor("#3DFF9E")
    val YELLOW = Color.parseColor("#FFD54A")
    val ORANGE = Color.parseColor("#FF8A3D")
    val RED = Color.parseColor("#FF4D6D")
    val PINK = Color.parseColor("#FF5CC8")

    /** Accent colour per game, keyed by the game id. */
    fun accent(game: String): Int = when (game) {
        Games.ORBIT -> CYAN
        Games.FLAPPY -> YELLOW
        Games.STACK -> GREEN
        Games.REACTION -> PINK
        else -> CYAN
    }
}

object Games {
    const val ORBIT = "orbit"
    const val FLAPPY = "flappy"
    const val STACK = "stack"
    const val REACTION = "reaction"

    val ALL = listOf(ORBIT, FLAPPY, STACK, REACTION)

    fun title(game: String): String = when (game) {
        ORBIT -> "ORBIT"
        FLAPPY -> "FLAPPY"
        STACK -> "STACK"
        REACTION -> "REACTION"
        else -> game.uppercase()
    }
}
