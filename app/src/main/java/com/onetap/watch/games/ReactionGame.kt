package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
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
class ReactionGame(context: Context) : GameView(context, Games.REACTION) {

    override val instructions = "Tap when the\npointer hits\nthe target"

    private var pointerDeg = 0f
    private var sweepSpeed = 0f          // degrees / second
    private var dir = 1f
    private var targetDeg = 0f
    private var targetHalf = 0f          // half-width of the target arc, in degrees
    private var ringR = 0f
    private val ringRect = RectF()

    override fun onResize() {
        ringR = radius * 0.72f
        ringRect.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
    }

    override fun reset() {
        pointerDeg = 0f
        sweepSpeed = 150f
        dir = 1f
        targetHalf = 34f
        placeTarget()
    }

    private fun placeTarget() {
        // Keep the new target a sensible distance from the pointer.
        val offset = 80f + Math.random().toFloat() * 200f
        targetDeg = norm(pointerDeg + dir * offset)
    }

    override fun onTapPlaying() {
        if (arcDist(pointerDeg, targetDeg) <= targetHalf) {
            score++
            Haptics.tick(context)
            sweepSpeed = (sweepSpeed + 18f).coerceAtMost(520f)
            targetHalf = (targetHalf - 1.6f).coerceAtLeast(11f)
            // Occasionally flip direction to keep the player honest.
            if (Math.random() < 0.35) dir = -dir
            placeTarget()
        } else {
            gameOver()
        }
    }

    override fun update(dt: Float) {
        pointerDeg = norm(pointerDeg + dir * sweepSpeed * dt)
    }

    override fun drawGame(canvas: Canvas) {
        // Base dial.
        stroke.strokeWidth = radius * 0.05f
        stroke.color = Palette.BG_SOFT
        canvas.drawArc(ringRect, 0f, 360f, false, stroke)

        // Target zone.
        val glowCol = if (sweepSpeed > 380f) Palette.YELLOW else accent
        stroke.color = glowCol
        canvas.drawArc(ringRect, targetDeg - targetHalf, targetHalf * 2f, false, stroke)

        // Soft inner ring decoration.
        stroke.strokeWidth = radius * 0.006f
        stroke.color = Color.argb(40, 255, 255, 255)
        canvas.drawCircle(cx, cy, ringR - radius * 0.06f, stroke)

        // Pointer.
        val rad = Math.toRadians(pointerDeg.toDouble())
        val inner = ringR - radius * 0.12f
        val outer = ringR + radius * 0.02f
        stroke.strokeWidth = radius * 0.03f
        stroke.color = Palette.TEXT
        canvas.drawLine(
            cx + (cos(rad) * inner).toFloat(),
            cy + (sin(rad) * inner).toFloat(),
            cx + (cos(rad) * outer).toFloat(),
            cy + (sin(rad) * outer).toFloat(),
            stroke
        )
        drawGlowDot(
            canvas,
            cx + (cos(rad) * ringR).toFloat(),
            cy + (sin(rad) * ringR).toFloat(),
            radius * 0.05f,
            Palette.TEXT
        )

        // Centre core hint.
        drawGlowDot(canvas, cx, cy, radius * 0.05f, glowCol)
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
