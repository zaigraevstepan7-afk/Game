package com.onetap.watch

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Launcher screen — shows the game grid. */
class MainActivity : Activity() {

    private lateinit var menu: MenuView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        menu = MenuView(this) { gameId ->
            startActivity(
                Intent(this, GameActivity::class.java)
                    .putExtra(GameActivity.EXTRA_GAME, gameId)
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
