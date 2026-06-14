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
    val BLUE = Color.parseColor("#4D8BFF")
    val LIME = Color.parseColor("#B6FF3D")
    val TEAL = Color.parseColor("#2BE0C8")
    val AMBER = Color.parseColor("#FFB23D")
    val MAGENTA = Color.parseColor("#E24DFF")
    val AQUA = Color.parseColor("#3DF0FF")
    val CORAL = Color.parseColor("#FF6F5C")
    val VIOLET = Color.parseColor("#9B6CFF")

    /** Accent colour per game, keyed by the game id. */
    fun accent(game: String): Int = when (game) {
        Games.ORBIT -> CYAN
        Games.FLAPPY -> YELLOW
        Games.STACK -> GREEN
        Games.REACTION -> PINK
        Games.JUMP -> ORANGE
        Games.FLIP -> VIOLET
        Games.SWITCH -> AQUA
        Games.GATES -> LIME
        Games.LASER -> RED
        Games.COLOR -> MAGENTA
        Games.POP -> AMBER
        Games.BOUNCE -> TEAL
        Games.DEFEND -> BLUE
        Games.ZIGZAG -> CORAL
        else -> CYAN
    }
}

object Games {
    const val ORBIT = "orbit"
    const val FLAPPY = "flappy"
    const val STACK = "stack"
    const val REACTION = "reaction"
    const val JUMP = "jump"
    const val FLIP = "flip"
    const val SWITCH = "switch"
    const val GATES = "gates"
    const val LASER = "laser"
    const val COLOR = "color"
    const val POP = "pop"
    const val BOUNCE = "bounce"
    const val DEFEND = "defend"
    const val ZIGZAG = "zigzag"

    /** Order shown in the menu. */
    val ALL = listOf(
        ORBIT, FLAPPY, STACK, REACTION, JUMP, FLIP, SWITCH,
        GATES, LASER, COLOR, POP, BOUNCE, DEFEND, ZIGZAG
    )

    fun title(game: String): String = when (game) {
        ORBIT -> "ORBIT"
        FLAPPY -> "FLAPPY"
        STACK -> "STACK"
        REACTION -> "REACTION"
        JUMP -> "JUMP"
        FLIP -> "FLIP"
        SWITCH -> "SWITCH"
        GATES -> "GATES"
        LASER -> "LASER"
        COLOR -> "COLOR"
        POP -> "POP"
        BOUNCE -> "BOUNCE"
        DEFEND -> "DEFEND"
        ZIGZAG -> "ZIGZAG"
        else -> game.uppercase()
    }
}
