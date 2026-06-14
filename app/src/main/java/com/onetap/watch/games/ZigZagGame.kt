package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.abs
import kotlin.math.floor

/**
 * ZIGZAG — climb the winding path. The ball auto-travels diagonally; tap at each
 * bend to flip direction and stay inside the corridor. Drift off and you fall.
 */
class ZigZagGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.ZIGZAG, difficulty) {

    override val instructions = "Tap to turn\nat the bends,\nstay on path"

    private var period = 0f
    private var amplitude = 0f
    private var halfW = 0f
    private var vy = 0f
    private var vx = 0f
    private var ballScreenY = 0f
    private var climbed = 0f
    private var bx = 0f
    private var dir = 1f
    private var lastCorner = 0
    private val trail = Trail(16)

    /** Triangle wave in [-1, 1], starting at -1 with corners every half period. */
    private fun tri(t: Float): Float {
        var p = (t / period) % 1f
        if (p < 0f) p += 1f
        return if (p < 0.5f) -1f + 4f * p else 3f - 4f * p
    }

    private fun centerX(worldY: Float): Float = cx + amplitude * tri(worldY)

    override fun onResize() {
        period = radius * 1.7f
        amplitude = radius * 0.46f
        halfW = radius * 0.19f
        ballScreenY = cy + radius * 0.22f
    }

    override fun reset() {
        vy = radius * 0.9f * diff
        vx = vy * 4f * amplitude / period
        climbed = 0f
        dir = 1f
        bx = centerX(0f)
        lastCorner = 0
        trail.clear()
    }

    override fun onTapPlaying() {
        dir = -dir
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        climbed += vy * dt
        bx += dir * vx * dt

        if (abs(bx - centerX(climbed)) > halfW) {
            spawnBurst(bx, ballScreenY, Palette.RED, 24, radius * 2.6f)
            gameOver()
            return
        }

        val corner = floor(climbed / (period / 2f)).toInt()
        if (corner > lastCorner) {
            lastCorner = corner
            score++
            Haptics.tick(context)
        }
        trail.push(bx, ballScreenY)
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Build the corridor centerline across the screen.
        val path = Path()
        var first = true
        var y = -radius * 0.2f
        while (y <= vh + radius * 0.2f) {
            val worldY = climbed + (ballScreenY - y)
            val xx = centerX(worldY)
            if (first) { path.moveTo(xx, y); first = false } else path.lineTo(xx, y)
            y += radius * 0.06f
        }
        // Corridor body (thick translucent stroke).
        stroke.maskFilter = null
        stroke.color = withAlpha(accent, 45)
        stroke.strokeWidth = halfW * 2f
        canvas.drawPath(path, stroke)
        // Corridor edges.
        stroke.color = withAlpha(accent, 130)
        stroke.strokeWidth = radius * 0.01f
        canvas.drawPath(path, stroke)

        // Ball.
        drawTrail(canvas, trail, accent, radius * 0.05f)
        drawGlowDot(canvas, bx, ballScreenY, radius * 0.07f, accent)
    }
}
