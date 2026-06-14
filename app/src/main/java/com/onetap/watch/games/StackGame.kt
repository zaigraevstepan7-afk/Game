package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * STACK — a block slides back and forth above the tower. Tap to drop it; any
 * overhang is sliced off and the next block is only as wide as what lined up.
 * Miss completely and it's game over. Nail it dead-centre for a "perfect" that
 * keeps your full width.
 */
class StackGame(context: Context) : GameView(context, Games.STACK) {

    override val instructions = "Tap to drop\nthe block in\nline"

    private class Block(var left: Float, var width: Float)

    private val placed = ArrayList<Block>()   // index 0 = bottom of the tower
    private var blockH = 0f
    private var activeLeft = 0f
    private var activeWidth = 0f
    private var moveDir = 1f
    private var moveSpeed = 0f
    private var activeScreenY = 0f
    private val perfectTol = 0.04f             // fraction of width counted as perfect

    override fun onResize() {
        blockH = radius * 0.20f
        activeScreenY = vh * 0.30f
        moveSpeed = radius * 1.7f
    }

    override fun reset() {
        placed.clear()
        val w = radius * 0.9f
        placed.add(Block(cx - w / 2f, w))   // base block, centred
        moveSpeed = radius * 1.7f
        spawnActive()
    }

    private fun spawnActive() {
        val top = placed.last()
        activeWidth = top.width
        // Enter from whichever side keeps it on screen, alternating for variety.
        if (placed.size % 2 == 0) {
            activeLeft = 0f
            moveDir = 1f
        } else {
            activeLeft = vw - activeWidth
            moveDir = -1f
        }
    }

    override fun onTapPlaying() {
        val top = placed.last()
        val newLeft = max(activeLeft, top.left)
        val newRight = min(activeLeft + activeWidth, top.left + top.width)
        val overlap = newRight - newLeft

        if (overlap <= 0f) {
            // Missed the tower entirely.
            gameOver()
            return
        }

        val perfect = abs(activeLeft - top.left) <= activeWidth * perfectTol
        if (perfect) {
            // Snap to perfect: keep full width, grant a little extra feedback.
            placed.add(Block(top.left, top.width))
            Haptics.pop(context)
        } else {
            placed.add(Block(newLeft, overlap))
            Haptics.tick(context)
        }

        score++
        moveSpeed += radius * 0.05f
        spawnActive()
    }

    override fun update(dt: Float) {
        activeLeft += moveDir * moveSpeed * dt
        if (activeLeft <= 0f) {
            activeLeft = 0f
            moveDir = 1f
        } else if (activeLeft + activeWidth >= vw) {
            activeLeft = vw - activeWidth
            moveDir = -1f
        }
    }

    override fun drawGame(canvas: Canvas) {
        // The active block sits at a fixed screen row; placed blocks descend
        // below it so the tower appears to grow as the camera rises.
        val activeLevel = placed.size

        // Placed blocks.
        for (i in placed.indices) {
            val b = placed[i]
            val y = activeScreenY + (activeLevel - i) * blockH
            if (y > vh + blockH) continue            // fully below screen
            drawBlock(canvas, b.left, y, b.width, hueFor(i))
        }

        // Active moving block.
        if (state == State.PLAYING) {
            drawBlock(canvas, activeLeft, activeScreenY, activeWidth, hueFor(activeLevel))
        }
    }

    private fun drawBlock(canvas: Canvas, left: Float, top: Float, width: Float, color: Int) {
        fill.color = color
        val r = blockH * 0.18f
        canvas.drawRoundRect(left, top, left + width, top + blockH * 0.92f, r, r, fill)
        // top highlight
        fill.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(left, top, left + width, top + blockH * 0.30f, r, r, fill)
    }

    private fun hueFor(level: Int): Int {
        val hue = (level * 24f) % 360f
        return Color.HSVToColor(floatArrayOf(hue, 0.55f, 1f))
    }
}
