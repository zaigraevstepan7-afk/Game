package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * FLAPPY — tap to flap upward against gravity and thread the gaps between
 * scrolling pillars. One point per pillar cleared.
 */
class FlappyGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.FLAPPY, difficulty) {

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
    private val trail = Trail(14)
    private var pipeShader: Shader? = null

    override fun onResize() {
        birdX = cx - radius * 0.32f
        birdR = radius * 0.075f
        gravity = radius * 4.2f
        flap = radius * 1.55f
        scrollSpeed = radius * 0.95f * diff
        pipeW = radius * 0.26f
        gapH = radius * (1.06f - 0.33f * diff)
        spacing = radius * 1.55f
        topWall = vh * 0.02f
        bottomWall = vh * 0.98f
        pipeShader = LinearGradient(
            0f, 0f, 0f, vh,
            intArrayOf(blend(Palette.GREEN, Color.WHITE, 0.15f), Palette.GREEN, blend(Palette.GREEN, Color.BLACK, 0.45f)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun reset() {
        birdY = cy
        birdVy = 0f
        scrollSpeed = radius * 0.95f * diff
        pipes.clear()
        trail.clear()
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
        spawnBurst(birdX - birdR, birdY + birdR * 0.4f, accent, 5, radius * 0.9f)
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
        scrollSpeed += dt * radius * 0.015f
        trail.push(birdX, birdY)

        if (birdY - birdR < topWall || birdY + birdR > bottomWall) {
            spawnBurst(birdX, birdY, Palette.RED, 24, radius * 2.6f)
            gameOver()
            return
        }

        for (p in pipes) {
            p.x -= scrollSpeed * dt
            if (!p.passed && p.x + pipeW < birdX) {
                p.passed = true
                score++
                Haptics.tick(context)
                spawnBurst(birdX, birdY, accent, 8, radius * 1.4f)
            }
            if (birdX + birdR > p.x && birdX - birdR < p.x + pipeW) {
                val gapTop = p.gapY - gapH / 2f
                val gapBottom = p.gapY + gapH / 2f
                if (birdY - birdR < gapTop || birdY + birdR > gapBottom) {
                    spawnBurst(birdX, birdY, Palette.RED, 24, radius * 2.6f)
                    gameOver()
                    return
                }
            }
        }

        val first = pipes.firstOrNull()
        if (first != null && first.x + pipeW < 0f) {
            pipes.removeAt(0)
            val lastX = pipes.lastOrNull()?.x ?: vw
            pipes.add(Pipe(lastX + spacing, randomGapY(), false))
        }
    }

    override fun drawGame(canvas: Canvas) {
        for (p in pipes) {
            val gapTop = p.gapY - gapH / 2f
            val gapBottom = p.gapY + gapH / 2f
            val rad = pipeW * 0.25f

            fill.maskFilter = null
            fill.shader = pipeShader
            if (gapTop > topWall) canvas.drawRoundRect(p.x, topWall, p.x + pipeW, gapTop, rad, rad, fill)
            if (bottomWall > gapBottom) canvas.drawRoundRect(p.x, gapBottom, p.x + pipeW, bottomWall, rad, rad, fill)
            fill.shader = null

            // Glowing rims framing the gap.
            glowStroke(canvas, Palette.GREEN, radius * 0.012f) {
                canvas.drawLine(p.x, gapTop, p.x + pipeW, gapTop, it)
                canvas.drawLine(p.x, gapBottom, p.x + pipeW, gapBottom, it)
            }
        }

        // Bird trail + body.
        drawTrail(canvas, trail, accent, birdR * 0.8f)
        drawGlowDot(canvas, birdX, birdY, birdR, accent)
        fill.maskFilter = null
        fill.color = Palette.BG
        canvas.drawCircle(birdX + birdR * 0.35f, birdY - birdR * 0.30f, birdR * 0.26f, fill)
        fill.color = Palette.ORANGE
        canvas.drawCircle(birdX + birdR * 0.85f, birdY, birdR * 0.28f, fill)
    }
}
