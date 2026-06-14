package com.onetap.watch

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Launcher screen — shows the scrollable game list + difficulty selector. */
class MainActivity : Activity() {

    private lateinit var menu: MenuView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        menu = MenuView(this) { gameId, difficulty ->
            startActivity(
                Intent(this, GameActivity::class.java)
                    .putExtra(GameActivity.EXTRA_GAME, gameId)
                    .putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.key)
            )
        }
        setContentView(menu)
    }

    override fun onResume() {
        super.onResume()
        // Refresh best scores that may have changed while playing.
        menu.invalidate()
    }
}
