package com.onetap.watch

/**
 * Difficulty levels. [factor] scales speed / spawn-rate across every game:
 * multiply speeds by it, divide spawn intervals by it.
 */
enum class Difficulty(val key: String, val label: String, val factor: Float, val color: Int) {
    EASY("easy", "ЛЕГКО", 0.80f, Palette.GREEN),
    HARD("hard", "СЛОЖНО", 1.25f, Palette.ORANGE),
    IMPOSSIBLE("imp", "НЕВОЗМОЖНО", 1.70f, Palette.RED);

    companion object {
        fun fromKey(key: String?): Difficulty = entries.firstOrNull { it.key == key } ?: EASY
    }
}
