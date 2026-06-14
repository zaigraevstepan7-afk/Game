package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette

/**
 * SWITCH — two lanes. Tap to swap lane and dodge the blocks racing toward you.
 */
class SwitchGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.SWITCH, difficulty) {

    override val instructions = "Tap to switch\nlane & dodge\nthe blocks"

    private class Block(var x: Float, val lane: Int, var passed: Boolean)

    private val laneY = FloatArray(2)
    private var playerLane = 1
    private var dispY = 0f
    private var playerX = 0f
    private var playerR = 0f
    private var obW = 0f
    private var obH = 0f
    private var scroll = 0f
    private var spacing = 0f
    private val blocks = ArrayList<Block>()
    private val trail = Trail(10)

    override fun onResize() {
        laneY[0] = cy - radius * 0.34f
        laneY[1] = cy + radius * 0.34f
        playerX = cx - radius * 0.33f
        playerR = radius * 0.09f
        obW = radius * 0.16f
        obH = radius * 0.22f
    }

    override fun reset() {
        playerLane = 1
        dispY = laneY[1]
        scroll = radius * 1.0f * diff
        spacing = radius * 1.3f
        blocks.clear()
        trail.clear()
    }

    override fun onTapPlaying() {
        playerLane = 1 - playerLane
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        scroll += dt * radius * 0.02f
        dispY += (laneY[playerLane] - dispY) * (1f - Math.pow(0.0008, dt.toDouble()).toFloat())
        trail.push(playerX, dispY)

        val last = blocks.lastOrNull()
        if (last == null || last.x < vw - spacing) {
            blocks.add(Block(vw + radius * 0.3f, if (Math.random() < 0.5) 0 else 1, false))
            spacing = radius * (1.0f + Math.random().toFloat() * 0.6f) / diff
        }

        val it = blocks.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.x -= scroll * dt
            if (b.lane == playerLane &&
                playerX + playerR * 0.7f > b.x && playerX - playerR * 0.7f < b.x + obW
            ) {
                spawnBurst(playerX, laneY[playerLane], Palette.RED, 24, radius * 2.6f)
                gameOver()
                return
            }
            if (!b.passed && b.x + obW < playerX) {
                b.passed = true
                score++
                Haptics.tick(context)
            }
            if (b.x + obW < 0f) it.remove()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Lane guides.
        stroke.maskFilter = null
        stroke.color = Palette.BG_SOFT
        stroke.strokeWidth = radius * 0.004f
        for (y in laneY) canvas.drawLine(0f, y, vw, y, stroke)

        for (b in blocks) {
            val y = laneY[b.lane]
            fill.maskFilter = null
            fill.color = Palette.ORANGE
            val r = obW * 0.25f
            canvas.drawRoundRect(b.x, y - obH / 2f, b.x + obW, y + obH / 2f, r, r, fill)
            glowStroke(canvas, Palette.RED, radius * 0.008f) {
                canvas.drawRoundRect(b.x, y - obH / 2f, b.x + obW, y + obH / 2f, r, r, it)
            }
        }
        drawTrail(canvas, trail, accent, playerR * 0.7f)
        drawGlowDot(canvas, playerX, dispY, playerR, accent)
    }
}
