package com.onetap.watch

import android.app.Activity
import android.os.Bundle
import androidx.wear.widget.SwipeDismissFrameLayout
import com.onetap.watch.games.FlappyGame
import com.onetap.watch.games.OrbitGame
import com.onetap.watch.games.ReactionGame
import com.onetap.watch.games.StackGame

/**
 * Hosts a single mini-game. Wrapping the game in a [SwipeDismissFrameLayout]
 * gives the standard Wear OS "swipe right to go back" gesture, returning the
 * player to the menu.
 */
class GameActivity : Activity() {

    private var gameView: GameView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val gameId = intent.getStringExtra(EXTRA_GAME) ?: Games.ORBIT
        val view = createGame(gameId)
        gameView = view

        val swipe = SwipeDismissFrameLayout(this).apply {
            addCallback(object : SwipeDismissFrameLayout.Callback() {
                override fun onDismissed(layout: SwipeDismissFrameLayout) {
                    finish()
                }
            })
            addView(view)
        }
        setContentView(swipe)
    }

    private fun createGame(gameId: String): GameView = when (gameId) {
        Games.FLAPPY -> FlappyGame(this)
        Games.STACK -> StackGame(this)
        Games.REACTION -> ReactionGame(this)
        else -> OrbitGame(this)
    }

    override fun onResume() {
        super.onResume()
        gameView?.resumeLoop()
    }

    override fun onPause() {
        super.onPause()
        gameView?.pauseLoop()
    }

    companion object {
        const val EXTRA_GAME = "game"
    }
}
