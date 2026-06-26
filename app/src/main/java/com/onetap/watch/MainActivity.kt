package com.onetap.watch

import android.app.Activity
import android.os.Bundle
import androidx.wear.widget.SwipeDismissFrameLayout

/** Single-screen launcher hosting the Neon Bird game. */
class MainActivity : Activity() {

    private lateinit var game: FlappyView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        game = FlappyView(this)
        val swipe = SwipeDismissFrameLayout(this).apply {
            addCallback(object : SwipeDismissFrameLayout.Callback() {
                override fun onDismissed(layout: SwipeDismissFrameLayout) {
                    finish()
                }
            })
            addView(game)
        }
        setContentView(swipe)
    }

    override fun onResume() {
        super.onResume()
        game.resumeLoop()
    }

    override fun onPause() {
        super.onPause()
        game.pauseLoop()
    }
}
