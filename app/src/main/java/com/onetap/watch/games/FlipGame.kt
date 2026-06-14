package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * FLIP — gravity runner. Tap to flip gravity between floor and ceiling and
 * dodge the blocks jutting out from each surface.
 */
class FlipGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.FLIP, difficulty) {

    override val instructions = "Tap to flip\ngravity, dodge\nthe blocks"

    private class Bar(var x: Float, val onFloor: Boolean, var passed: Boolean)

    private var floorY = 0f
    private var ceilY = 0f
    private var playerX = 0f
    private var playerR = 0f
    private var py = 0f
    private var vy = 0f
    private var g = 0f
    private var gdir = 1f
    private var scroll = 0f
    private var spacing = 0f
    private var barH = 0f
    private var barW = 0f
    private val bars = ArrayList<Bar>()
    private val trail = Trail(10)

    override fun onResize() {
        floorY = cy + radius * 0.5f
        ceilY = cy - radius * 0.5f
        playerX = cx - radius * 0.3f
        playerR = radius * 0.08f
        g = radius * 7.5f
        barH = radius * 0.26f
        barW = radius * 0.16f
    }

    override fun reset() {
        py = floorY - playerR
        vy = 0f
        gdir = 1f
        scroll = radius * 0.95f * diff
        spacing = radius * 1.4f
        bars.clear()
        trail.clear()
    }

    override fun onTapPlaying() {
        gdir = -gdir
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        scroll += dt * radius * 0.02f
        vy += gdir * g * dt
        py += vy * dt
        if (py > floorY - playerR) { py = floorY - playerR; vy = 0f }
        if (py < ceilY + playerR) { py = ceilY + playerR; vy = 0f }
        trail.push(playerX, py)

        val last = bars.lastOrNull()
        if (last == null || last.x < vw - spacing) {
            bars.add(Bar(vw + radius * 0.3f, Math.random() < 0.5, false))
            spacing = radius * (1.1f + Math.random().toFloat() * 0.6f) / diff
        }

        val it = bars.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.x -= scroll * dt
            val top = if (b.onFloor) floorY - barH else ceilY
            val bot = if (b.onFloor) floorY else ceilY + barH
            if (playerX + playerR * 0.7f > b.x && playerX - playerR * 0.7f < b.x + barW &&
                py + playerR > top && py - playerR < bot
            ) {
                spawnBurst(playerX, py, Palette.RED, 24, radius * 2.6f)
                gameOver()
                return
            }
            if (!b.passed && b.x + barW < playerX) {
                b.passed = true
                score++
                Haptics.tick(context)
            }
            if (b.x + barW < 0f) it.remove()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        glowStroke(canvas, accent, radius * 0.01f) {
            canvas.drawLine(0f, floorY, vw, floorY, it)
            canvas.drawLine(0f, ceilY, vw, ceilY, it)
        }
        for (b in bars) {
            val top = if (b.onFloor) floorY - barH else ceilY
            fill.maskFilter = null
            fill.color = Palette.ORANGE
            val r = barW * 0.2f
            canvas.drawRoundRect(b.x, top, b.x + barW, top + barH, r, r, fill)
            glowStroke(canvas, Palette.RED, radius * 0.008f) {
                canvas.drawRoundRect(b.x, top, b.x + barW, top + barH, r, r, it)
            }
        }
        drawTrail(canvas, trail, accent, playerR * 0.7f)
        drawGlowDot(canvas, playerX, py, playerR, accent)
    }
}
