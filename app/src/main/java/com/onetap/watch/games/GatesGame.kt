package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * GATES — walls scroll in with an opening at the top or bottom. Tap to toggle
 * your height and slip through the gap.
 */
class GatesGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.GATES, difficulty) {

    override val instructions = "Tap to move\nthrough the\nopen gap"

    private class Wall(var x: Float, val gapTop: Boolean, var passed: Boolean)

    private var topY = 0f
    private var botY = 0f
    private var midY = 0f
    private var edgeTop = 0f
    private var edgeBot = 0f
    private var playerX = 0f
    private var playerR = 0f
    private var dispY = 0f
    private var atTop = false
    private var wallW = 0f
    private var scroll = 0f
    private var spacing = 0f
    private val walls = ArrayList<Wall>()
    private val trail = Trail(10)

    override fun onResize() {
        midY = cy
        topY = cy - radius * 0.30f
        botY = cy + radius * 0.30f
        edgeTop = cy - radius * 0.62f
        edgeBot = cy + radius * 0.62f
        playerX = cx - radius * 0.28f
        playerR = radius * 0.08f
        wallW = radius * 0.2f
    }

    override fun reset() {
        atTop = false
        dispY = botY
        scroll = radius * 0.95f * diff
        spacing = radius * 1.5f
        walls.clear()
        trail.clear()
    }

    override fun onTapPlaying() {
        atTop = !atTop
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        scroll += dt * radius * 0.02f
        val target = if (atTop) topY else botY
        dispY += (target - dispY) * (1f - Math.pow(0.0006, dt.toDouble()).toFloat())
        trail.push(playerX, dispY)

        val last = walls.lastOrNull()
        if (last == null || last.x < vw - spacing) {
            walls.add(Wall(vw + radius * 0.3f, Math.random() < 0.5, false))
            spacing = radius * (1.25f + Math.random().toFloat() * 0.5f) / diff
        }

        val it = walls.iterator()
        while (it.hasNext()) {
            val w = it.next()
            w.x -= scroll * dt
            if (w.x <= playerX + playerR && w.x + wallW >= playerX - playerR) {
                val correct = if (w.gapTop) atTop else !atTop
                if (!correct) {
                    spawnBurst(playerX, dispY, Palette.RED, 24, radius * 2.6f)
                    gameOver()
                    return
                }
            }
            if (!w.passed && w.x + wallW < playerX) {
                w.passed = true
                score++
                Haptics.tick(context)
            }
            if (w.x + wallW < 0f) it.remove()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        for (w in walls) {
            // Solid part is on the side WITHOUT the gap.
            val top = if (w.gapTop) midY else edgeTop
            val bot = if (w.gapTop) edgeBot else midY
            fill.maskFilter = null
            fill.color = blend(accent, Palette.BG, 0.35f)
            val r = wallW * 0.18f
            canvas.drawRoundRect(w.x, top, w.x + wallW, bot, r, r, fill)
            glowStroke(canvas, accent, radius * 0.01f) {
                canvas.drawRoundRect(w.x, top, w.x + wallW, bot, r, r, it)
            }
        }
        drawTrail(canvas, trail, accent, playerR * 0.7f)
        drawGlowDot(canvas, playerX, dispY, playerR, accent)
    }
}
