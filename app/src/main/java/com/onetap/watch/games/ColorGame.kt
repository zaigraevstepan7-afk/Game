package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * COLOR — balls of two colours fall toward your catcher. Tap to flip the
 * catcher's colour; it must match the ball it catches or it's game over.
 */
class ColorGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.COLOR, difficulty) {

    override val instructions = "Tap to match\nthe catcher to\nthe ball"

    private val colorA get() = accent
    private val colorB = Palette.CYAN

    private var ballX = 0f
    private var ballY = 0f
    private var ballR = 0f
    private var ballIsA = true
    private var fallSpeed = 0f
    private var catcherY = 0f
    private var catcherIsA = true

    override fun onResize() {
        ballR = radius * 0.085f
        catcherY = cy + radius * 0.55f
    }

    override fun reset() {
        catcherIsA = true
        fallSpeed = radius * 0.7f * diff
        spawnBall()
    }

    private fun spawnBall() {
        ballIsA = Math.random() < 0.5
        ballX = cx + (Math.random().toFloat() - 0.5f) * radius * 1.1f
        ballY = cy - radius * 0.7f
    }

    override fun onTapPlaying() {
        catcherIsA = !catcherIsA
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        ballY += fallSpeed * dt
        if (ballY >= catcherY - ballR) {
            if (ballIsA == catcherIsA) {
                score++
                fallSpeed += radius * 0.03f
                Haptics.tick(context)
                spawnBurst(ballX, catcherY, if (ballIsA) colorA else colorB, 12, radius * 1.6f)
                spawnBall()
            } else {
                spawnBurst(ballX, catcherY, Palette.RED, 24, radius * 2.6f)
                gameOver()
            }
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Catcher bar.
        val cCol = if (catcherIsA) colorA else colorB
        val cw = radius * 1.4f
        val ch = radius * 0.14f
        val r = ch * 0.4f
        glowStroke(canvas, cCol, radius * 0.012f) {
            canvas.drawRoundRect(cx - cw / 2f, catcherY - ch / 2f, cx + cw / 2f, catcherY + ch / 2f, r, r, it)
        }
        fill.maskFilter = null
        fill.color = blend(cCol, Palette.BG, 0.55f)
        canvas.drawRoundRect(cx - cw / 2f, catcherY - ch / 2f, cx + cw / 2f, catcherY + ch / 2f, r, r, fill)

        // Falling ball.
        drawGlowDot(canvas, ballX, ballY, ballR, if (ballIsA) colorA else colorB)

        // Colour legend dots near top.
        drawGlowDot(canvas, cx - radius * 0.18f, cy - radius * 0.78f, radius * 0.03f, colorA)
        drawGlowDot(canvas, cx + radius * 0.18f, cy - radius * 0.78f, radius * 0.03f, colorB)
    }
}
