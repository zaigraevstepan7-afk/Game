package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * STACK — a block slides back and forth above the tower. Tap to drop it; any
 * overhang is sliced off and the next block is only as wide as what lined up.
 * Miss completely and it's game over. Nail it dead-centre for a "perfect" that
 * keeps your full width.
 */
class StackGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.STACK, difficulty) {

    override val instructions = "Tap to drop\nthe block in\nline"

    private class Block(var left: Float, var width: Float)

    private val placed = ArrayList<Block>()   // index 0 = bottom of the tower
    private var blockH = 0f
    private var activeLeft = 0f
    private var activeWidth = 0f
    private var moveDir = 1f
    private var moveSpeed = 0f
    private var activeScreenY = 0f
    private val perfectTol = 0.04f
    private var perfectFlash = 0f

    override fun onResize() {
        blockH = radius * 0.20f
        activeScreenY = vh * 0.30f
        moveSpeed = radius * 1.7f * diff
    }

    override fun reset() {
        placed.clear()
        val w = radius * 0.9f
        placed.add(Block(cx - w / 2f, w))
        moveSpeed = radius * 1.7f * diff
        perfectFlash = 0f
        spawnActive()
    }

    private fun spawnActive() {
        val top = placed.last()
        activeWidth = top.width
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
            spawnBurst(activeLeft + activeWidth / 2f, activeScreenY + blockH / 2f, Palette.RED, 24, radius * 2.6f)
            gameOver()
            return
        }

        val perfect = abs(activeLeft - top.left) <= activeWidth * perfectTol
        val color = hueFor(placed.size)
        if (perfect) {
            placed.add(Block(top.left, top.width))
            perfectFlash = 1f
            spawnBurst(top.left + top.width / 2f, activeScreenY + blockH / 2f, color, 16, radius * 1.8f)
            Haptics.pop(context)
        } else {
            placed.add(Block(newLeft, overlap))
            // Spark off whichever side got sliced.
            val cutX = if (activeLeft < top.left) activeLeft + (top.left - activeLeft) / 2f
            else activeLeft + activeWidth
            spawnBurst(cutX, activeScreenY + blockH / 2f, color, 10, radius * 1.4f)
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
        if (perfectFlash > 0f) perfectFlash = (perfectFlash - dt * 2.2f).coerceAtLeast(0f)
    }

    override fun drawGame(canvas: Canvas) {
        val activeLevel = placed.size
        for (i in placed.indices) {
            val b = placed[i]
            val y = activeScreenY + (activeLevel - i) * blockH
            if (y > vh + blockH) continue
            drawBlock(canvas, b.left, y, b.width, hueFor(i), glowEdge = false)
        }
        if (state == State.PLAYING) {
            drawBlock(canvas, activeLeft, activeScreenY, activeWidth, hueFor(activeLevel), glowEdge = true)
        }
    }

    private fun drawBlock(canvas: Canvas, left: Float, top: Float, width: Float, color: Int, glowEdge: Boolean) {
        val r = blockH * 0.18f
        val bottom = top + blockH * 0.92f

        if (glowEdge || perfectFlash > 0f) {
            glowStroke(canvas, color, blockH * 0.06f) {
                canvas.drawRoundRect(left, top, left + width, bottom, r, r, it)
            }
        }

        fill.maskFilter = null
        fill.color = color
        canvas.drawRoundRect(left, top, left + width, bottom, r, r, fill)
        // Top sheen.
        fill.color = Color.argb(70, 255, 255, 255)
        canvas.drawRoundRect(left, top, left + width, top + blockH * 0.28f, r, r, fill)
    }

    private fun hueFor(level: Int): Int {
        val hue = (level * 24f) % 360f
        return Color.HSVToColor(floatArrayOf(hue, 0.55f, 1f))
    }
}
