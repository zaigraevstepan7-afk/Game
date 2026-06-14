package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.abs

/**
 * BOUNCE — keep the ball alive. It bounces off the walls and falls; tap to move
 * the paddle to the other half so it's under the ball when it lands.
 */
class BounceGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.BOUNCE, difficulty) {

    override val instructions = "Tap to move\nthe paddle\nunder the ball"

    private var left = 0f
    private var right = 0f
    private var top = 0f
    private var paddleY = 0f
    private var ballR = 0f
    private var bx = 0f
    private var by = 0f
    private var bvx = 0f
    private var bvy = 0f
    private var g = 0f
    private var bounceV = 0f
    private var paddleSide = 0
    private val trail = Trail(12)

    override fun onResize() {
        left = cx - radius * 0.62f
        right = cx + radius * 0.62f
        top = cy - radius * 0.62f
        paddleY = cy + radius * 0.55f
        ballR = radius * 0.07f
    }

    override fun reset() {
        g = radius * 4.5f * diff
        bounceV = radius * 3.0f
        bx = cx
        by = top + ballR * 2f
        bvx = radius * (0.45f + Math.random().toFloat() * 0.2f) * diff * (if (Math.random() < 0.5) 1f else -1f)
        bvy = 0f
        paddleSide = 0
        trail.clear()
    }

    override fun onTapPlaying() {
        paddleSide = 1 - paddleSide
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        bvy += g * dt
        bx += bvx * dt
        by += bvy * dt

        if (bx < left + ballR) { bx = left + ballR; bvx = abs(bvx) }
        if (bx > right - ballR) { bx = right - ballR; bvx = -abs(bvx) }
        if (by < top + ballR) { by = top + ballR; bvy = abs(bvy) }
        trail.push(bx, by)

        if (bvy > 0f && by >= paddleY) {
            val side = if (bx < cx) 0 else 1
            if (side == paddleSide) {
                by = paddleY
                bvy = -bounceV
                bvx += (Math.random().toFloat() - 0.5f) * radius * 0.4f
                bvx = bvx.coerceIn(-radius * 1.2f, radius * 1.2f)
                score++
                Haptics.tick(context)
                spawnBurst(bx, paddleY, accent, 10, radius * 1.5f)
            } else {
                spawnBurst(bx, paddleY, Palette.RED, 24, radius * 2.6f)
                gameOver()
            }
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Play box edges.
        stroke.maskFilter = null
        stroke.color = Palette.BG_SOFT
        stroke.strokeWidth = radius * 0.01f
        canvas.drawLine(left, top, left, paddleY, stroke)
        canvas.drawLine(right, top, right, paddleY, stroke)
        canvas.drawLine(left, top, right, top, stroke)

        // Paddle.
        val pw = (right - left) / 2f
        val px = if (paddleSide == 0) left else cx
        val ph = radius * 0.05f
        glowStroke(canvas, accent, radius * 0.012f) {
            canvas.drawRoundRect(px, paddleY, px + pw, paddleY + ph, ph * 0.5f, ph * 0.5f, it)
        }
        fill.color = blend(accent, Palette.BG, 0.5f)
        canvas.drawRoundRect(px, paddleY, px + pw, paddleY + ph, ph * 0.5f, ph * 0.5f, fill)

        // Ball.
        drawTrail(canvas, trail, accent, ballR * 0.7f)
        drawGlowDot(canvas, bx, by, ballR, accent)
    }
}
