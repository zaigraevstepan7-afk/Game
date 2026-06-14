package com.onetap.watch

import android.app.Activity
import android.os.Bundle
import androidx.wear.widget.SwipeDismissFrameLayout
import com.onetap.watch.games.BounceGame
import com.onetap.watch.games.ColorGame
import com.onetap.watch.games.DefendGame
import com.onetap.watch.games.FlappyGame
import com.onetap.watch.games.FlipGame
import com.onetap.watch.games.GatesGame
import com.onetap.watch.games.JumpGame
import com.onetap.watch.games.LaserGame
import com.onetap.watch.games.OrbitGame
import com.onetap.watch.games.PopGame
import com.onetap.watch.games.ReactionGame
import com.onetap.watch.games.StackGame
import com.onetap.watch.games.SwitchGame
import com.onetap.watch.games.ZigZagGame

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
        val difficulty = Difficulty.fromKey(intent.getStringExtra(EXTRA_DIFFICULTY))
        val view = createGame(gameId, difficulty)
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

    private fun createGame(gameId: String, d: Difficulty): GameView = when (gameId) {
        Games.FLAPPY -> FlappyGame(this, d)
        Games.STACK -> StackGame(this, d)
        Games.REACTION -> ReactionGame(this, d)
        Games.JUMP -> JumpGame(this, d)
        Games.FLIP -> FlipGame(this, d)
        Games.SWITCH -> SwitchGame(this, d)
        Games.GATES -> GatesGame(this, d)
        Games.LASER -> LaserGame(this, d)
        Games.COLOR -> ColorGame(this, d)
        Games.POP -> PopGame(this, d)
        Games.BOUNCE -> BounceGame(this, d)
        Games.DEFEND -> DefendGame(this, d)
        Games.ZIGZAG -> ZigZagGame(this, d)
        else -> OrbitGame(this, d)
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
        const val EXTRA_DIFFICULTY = "difficulty"
    }
}
