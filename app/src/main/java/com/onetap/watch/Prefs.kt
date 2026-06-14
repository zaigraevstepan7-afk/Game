package com.onetap.watch

import android.content.Context

/** Tiny persistence helper for per-game high scores and the chosen difficulty. */
object Prefs {
    private const val FILE = "onetap_scores"
    private const val KEY_DIFFICULTY = "difficulty"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Best score for a given game id + difficulty key. */
    fun best(ctx: Context, scoreKey: String): Int = prefs(ctx).getInt(scoreKey, 0)

    /** Stores [score] if it beats the stored best. Returns true if it was a new record. */
    fun submit(ctx: Context, scoreKey: String, score: Int): Boolean {
        val p = prefs(ctx)
        if (score > p.getInt(scoreKey, 0)) {
            p.edit().putInt(scoreKey, score).apply()
            return true
        }
        return false
    }

    fun difficulty(ctx: Context): Difficulty =
        Difficulty.fromKey(prefs(ctx).getString(KEY_DIFFICULTY, Difficulty.EASY.key))

    fun setDifficulty(ctx: Context, d: Difficulty) {
        prefs(ctx).edit().putString(KEY_DIFFICULTY, d.key).apply()
    }
}
