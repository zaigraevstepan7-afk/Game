package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * POP — a bubble keeps growing. Tap to pop it once it has entered the green
 * band, but before it bursts past the outer ring. Pop too early or let it burst
 * and the run ends. The band shrinks as you score.
 */
class PopGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.POP, difficulty) {

    override val instructions = "Tap to pop\ninside the\ngreen band"

    private var r = 0f
    private var growth = 0f
    private var maxR = 0f
    private var goodMin = 0f
    private var popped = 0

    override fun onResize() {
        maxR = radius * 0.72f
    }

    override fun reset() {
        popped = 0
        configureBand()
        r = 0f
    }

    private fun configureBand() {
        // Band tightens as you pop more; bubble grows faster on higher difficulty.
        val bandFrac = (0.42f + popped * 0.015f).coerceAtMost(0.80f)
        goodMin = maxR * bandFrac
        growth = radius * (0.45f + popped * 0.012f) * diff
    }

    override fun onTapPlaying() {
        if (r >= goodMin) {
            score++
            popped++
            Haptics.tick(context)
            spawnBurst(cx, cy, accent, 16, radius * 2.0f)
            configureBand()
            r = 0f
        } else {
            spawnBurst(cx, cy, Palette.RED, 22, radius * 2.4f)
            gameOver()
        }
    }

    override fun update(dt: Float) {
        r += growth * dt
        if (r >= maxR) {
            spawnBurst(cx, cy, Palette.RED, 26, radius * 3.0f)
            gameOver()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Burst threshold ring.
        stroke.maskFilter = null
        stroke.color = withAlpha(Palette.RED, 150)
        stroke.strokeWidth = radius * 0.012f
        canvas.drawCircle(cx, cy, maxR, stroke)

        // Green good band (from goodMin to maxR).
        stroke.color = withAlpha(Palette.GREEN, 60)
        stroke.strokeWidth = maxR - goodMin
        canvas.drawCircle(cx, cy, (goodMin + maxR) / 2f, stroke)

        // The growing bubble.
        val inBand = r >= goodMin
        val col = if (inBand) Palette.GREEN else accent
        drawGlowDot(canvas, cx, cy, r.coerceAtLeast(radius * 0.03f), col)
    }
}
