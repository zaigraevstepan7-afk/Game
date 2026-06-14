package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * JUMP — an endless runner. Tap to hop over the spikes scrolling toward you.
 * One point per spike cleared; it speeds up over time.
 */
class JumpGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.JUMP, difficulty) {

    override val instructions = "Tap to jump\nover the\nspikes"

    private class Spike(var x: Float, var passed: Boolean)

    private var groundY = 0f
    private var playerX = 0f
    private var playerR = 0f
    private var py = 0f
    private var vy = 0f
    private var onGround = true
    private var gravity = 0f
    private var jumpV = 0f
    private var scroll = 0f
    private var spacing = 0f
    private var obW = 0f
    private var obH = 0f
    private val spikes = ArrayList<Spike>()
    private val trail = Trail(10)

    override fun onResize() {
        groundY = cy + radius * 0.42f
        playerX = cx - radius * 0.35f
        playerR = radius * 0.085f
        gravity = radius * 9f
        jumpV = radius * 3.3f
        obW = radius * 0.13f
        obH = radius * 0.24f
    }

    override fun reset() {
        py = groundY - playerR
        vy = 0f
        onGround = true
        scroll = radius * 0.95f * diff
        spacing = radius * 1.4f
        spikes.clear()
        trail.clear()
    }

    override fun onTapPlaying() {
        if (onGround) {
            vy = -jumpV
            onGround = false
            Haptics.tick(context)
        }
    }

    override fun update(dt: Float) {
        scroll += dt * radius * 0.02f
        vy += gravity * dt
        py += vy * dt
        if (py >= groundY - playerR) {
            py = groundY - playerR
            vy = 0f
            onGround = true
        }
        trail.push(playerX, py)

        val last = spikes.lastOrNull()
        if (last == null || last.x < vw - spacing) {
            spikes.add(Spike(vw + radius * 0.3f, false))
            spacing = radius * (1.1f + Math.random().toFloat() * 0.7f) / diff
        }

        val it = spikes.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x -= scroll * dt
            val px0 = playerX - playerR * 0.7f
            val px1 = playerX + playerR * 0.7f
            if (px1 > s.x && px0 < s.x + obW && py + playerR > groundY - obH) {
                spawnBurst(playerX, py, Palette.RED, 24, radius * 2.6f)
                gameOver()
                return
            }
            if (!s.passed && s.x + obW < playerX) {
                s.passed = true
                score++
                Haptics.tick(context)
                spawnBurst(s.x, groundY, accent, 6, radius * 1.0f)
            }
            if (s.x + obW < 0f) it.remove()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        glowStroke(canvas, accent, radius * 0.012f) {
            canvas.drawLine(0f, groundY, vw, groundY, it)
        }
        for (s in spikes) {
            val path = Path().apply {
                moveTo(s.x, groundY)
                lineTo(s.x + obW / 2f, groundY - obH)
                lineTo(s.x + obW, groundY)
                close()
            }
            drawGlowPath(canvas, path, Palette.RED, radius * 0.02f)
        }
        drawTrail(canvas, trail, accent, playerR * 0.7f)
        drawGlowDot(canvas, playerX, py, playerR, accent)
    }
}
