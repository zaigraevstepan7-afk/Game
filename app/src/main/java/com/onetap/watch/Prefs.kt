package com.onetap.watch

import android.content.Context

/** Tiny persistence helper for per-game high scores. */
object Prefs {
    private const val FILE = "onetap_scores"

    fun best(ctx: Context, game: String): Int =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(game, 0)

    /** Stores [score] if it beats the stored best. Returns true if it was a new record. */
    fun submit(ctx: Context, game: String, score: Int): Boolean {
        val prefs = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val prev = prefs.getInt(game, 0)
        if (score > prev) {
            prefs.edit().putInt(game, score).apply()
            return true
        }
        return false
    }
}
