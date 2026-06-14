package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.cos
import kotlin.math.sin

/**
 * REACTION — a pointer sweeps around the dial. Tap the instant it crosses the
 * glowing target zone. Each hit moves the target, shrinks the zone and speeds
 * the pointer up. One miss ends the run.
 */
class ReactionGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.REACTION, difficulty) {

    override val instructions = "Tap when the\npointer hits\nthe target"

    private var pointerDeg = 0f
    private var sweepSpeed = 0f
    private var dir = 1f
    private var targetDeg = 0f
    private var targetHalf = 0f
    private var ringR = 0f
    private val ringRect = RectF()
    private val trail = Trail(12)
    private var hitFlash = 0f

    override fun onResize() {
        ringR = radius * 0.72f
        ringRect.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
    }

    override fun reset() {
        pointerDeg = 0f
        sweepSpeed = 150f * diff
        dir = 1f
        targetHalf = (40f / diff).coerceAtMost(48f)
        hitFlash = 0f
        trail.clear()
        placeTarget()
    }

    private fun placeTarget() {
        val offset = 80f + Math.random().toFloat() * 200f
        targetDeg = norm(pointerDeg + dir * offset)
    }

    private fun pointAt(deg: Float, r: Float): FloatArray {
        val rad = Math.toRadians(deg.toDouble())
        return floatArrayOf(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat())
    }

    override fun onTapPlaying() {
        val tip = pointAt(pointerDeg, ringR)
        if (arcDist(pointerDeg, targetDeg) <= targetHalf) {
            score++
            hitFlash = 1f
            Haptics.tick(context)
            spawnBurst(tip[0], tip[1], accent, 14, radius * 2.0f)
            sweepSpeed = (sweepSpeed + 18f).coerceAtMost(520f)
            targetHalf = (targetHalf - 1.6f).coerceAtLeast(11f)
            if (Math.random() < 0.35) dir = -dir
            placeTarget()
        } else {
            spawnBurst(tip[0], tip[1], Palette.RED, 22, radius * 2.6f)
            gameOver()
        }
    }

    override fun update(dt: Float) {
        pointerDeg = norm(pointerDeg + dir * sweepSpeed * dt)
        val tip = pointAt(pointerDeg, ringR)
        trail.push(tip[0], tip[1])
        if (hitFlash > 0f) hitFlash = (hitFlash - dt * 2.4f).coerceAtLeast(0f)
    }

    override fun drawGame(canvas: Canvas) {
        // Base dial track.
        stroke.maskFilter = null
        stroke.color = Palette.BG_SOFT
        stroke.strokeWidth = radius * 0.05f
        canvas.drawArc(ringRect, 0f, 360f, false, stroke)

        // Glowing target zone — pulses, turns yellow when the sweep is fast.
        val fast = sweepSpeed > 380f
        val zoneCol = if (fast) Palette.YELLOW else accent
        val pulse = radius * 0.05f * (1f + 0.18f * sin(time * 6f) + hitFlash * 0.6f)
        glowStroke(canvas, zoneCol, pulse) {
            canvas.drawArc(ringRect, targetDeg - targetHalf, targetHalf * 2f, false, it)
        }

        // Faint inner decoration ring.
        stroke.maskFilter = null
        stroke.color = Color.argb(45, 255, 255, 255)
        stroke.strokeWidth = radius * 0.006f
        canvas.drawCircle(cx, cy, ringR - radius * 0.07f, stroke)

        // Pointer: glowing trail + line + tip.
        drawTrail(canvas, trail, Palette.TEXT, radius * 0.04f)
        val inner = pointAt(pointerDeg, ringR - radius * 0.13f)
        val outer = pointAt(pointerDeg, ringR + radius * 0.02f)
        glowStroke(canvas, Palette.TEXT, radius * 0.025f) {
            canvas.drawLine(inner[0], inner[1], outer[0], outer[1], it)
        }
        val tip = pointAt(pointerDeg, ringR)
        drawGlowDot(canvas, tip[0], tip[1], radius * 0.05f, Palette.TEXT)

        // Centre core echoes the target colour.
        drawGlowDot(canvas, cx, cy, radius * 0.055f, zoneCol)
    }

    private fun norm(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return d
    }

    private fun arcDist(a: Float, b: Float): Float {
        var d = Math.abs(a - b) % 360f
        if (d > 180f) d = 360f - d
        return d
    }
}
