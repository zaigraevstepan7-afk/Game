package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * FLAPPY — tap to flap upward against gravity and thread the gaps between
 * scrolling pillars. One point per pillar cleared.
 */
class FlappyGame(context: Context) : GameView(context, Games.FLAPPY) {

    override val instructions = "Tap to flap\nthrough the\ngaps"

    private class Pipe(var x: Float, var gapY: Float, var passed: Boolean)

    private var birdY = 0f
    private var birdVy = 0f
    private var birdX = 0f
    private var birdR = 0f

    private var gravity = 0f
    private var flap = 0f
    private var scrollSpeed = 0f
    private var pipeW = 0f
    private var gapH = 0f
    private var spacing = 0f
    private var topWall = 0f
    private var bottomWall = 0f

    private val pipes = ArrayList<Pipe>()
    private var wingPhase = 0f

    override fun onResize() {
        birdX = cx - radius * 0.32f
        birdR = radius * 0.075f
        gravity = radius * 4.2f
        flap = radius * 1.55f
        scrollSpeed = radius * 0.95f
        pipeW = radius * 0.26f
        gapH = radius * 0.82f
        spacing = radius * 1.55f
        topWall = vh * 0.02f
        bottomWall = vh * 0.98f
    }

    override fun reset() {
        birdY = cy
        birdVy = 0f
        scrollSpeed = radius * 0.95f
        pipes.clear()
        var x = vw + radius * 0.4f
        repeat(4) {
            pipes.add(Pipe(x, randomGapY(), false))
            x += spacing
        }
    }

    override fun onStart() {
        birdVy = -flap * 0.5f
    }

    override fun onTapPlaying() {
        birdVy = -flap
        Haptics.tick(context)
    }

    private fun randomGapY(): Float {
        val margin = topWall + gapH / 2f + radius * 0.05f
        val range = (bottomWall - gapH / 2f - radius * 0.05f) - margin
        return margin + Math.random().toFloat() * range
    }

    override fun update(dt: Float) {
        birdVy += gravity * dt
        birdY += birdVy * dt
        wingPhase += dt * 12f
        scrollSpeed += dt * radius * 0.015f

        // Walls.
        if (birdY - birdR < topWall || birdY + birdR > bottomWall) {
            gameOver()
            return
        }

        for (p in pipes) {
            p.x -= scrollSpeed * dt
            if (!p.passed && p.x + pipeW < birdX) {
                p.passed = true
                score++
                Haptics.tick(context)
            }
            // Collision: inside the pillar's horizontal band but outside the gap.
            if (birdX + birdR > p.x && birdX - birdR < p.x + pipeW) {
                val gapTop = p.gapY - gapH / 2f
                val gapBottom = p.gapY + gapH / 2f
                if (birdY - birdR < gapTop || birdY + birdR > gapBottom) {
                    gameOver()
                    return
                }
            }
        }

        // Recycle pipes that scrolled off the left edge.
        val first = pipes.firstOrNull()
        if (first != null && first.x + pipeW < 0f) {
            pipes.removeAt(0)
            val lastX = pipes.lastOrNull()?.x ?: vw
            pipes.add(Pipe(lastX + spacing, randomGapY(), false))
        }
    }

    override fun drawGame(canvas: Canvas) {
        // Pillars.
        for (p in pipes) {
            val gapTop = p.gapY - gapH / 2f
            val gapBottom = p.gapY + gapH / 2f
            fill.color = Palette.GREEN
            // top pillar
            roundBar(canvas, p.x, topWall, p.x + pipeW, gapTop)
            // bottom pillar
            roundBar(canvas, p.x, gapBottom, p.x + pipeW, bottomWall)
            // rim highlight
            fill.color = Color.argb(120, 255, 255, 255)
            canvas.drawRect(p.x, gapTop - radius * 0.02f, p.x + pipeW, gapTop, fill)
            canvas.drawRect(p.x, gapBottom, p.x + pipeW, gapBottom + radius * 0.02f, fill)
        }

        // Bird.
        drawGlowDot(canvas, birdX, birdY, birdR, accent)
        // eye
        fill.color = Palette.BG
        canvas.drawCircle(birdX + birdR * 0.35f, birdY - birdR * 0.30f, birdR * 0.28f, fill)
        // beak
        fill.color = Palette.ORANGE
        canvas.drawCircle(birdX + birdR * 0.85f, birdY, birdR * 0.30f, fill)
    }

    private fun roundBar(canvas: Canvas, l: Float, t: Float, r: Float, b: Float) {
        if (b <= t) return
        val rad = pipeW * 0.25f
        canvas.drawRoundRect(l, t, r, b, rad, rad, fill)
    }
}
