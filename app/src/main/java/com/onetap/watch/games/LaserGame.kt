package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import com.onetap.watch.Difficulty
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * LASER — a beam sweeps around the dial. Your dot sits on the ring; tap to jump
 * to the opposite side and let the beam pass through empty space. Each beam you
 * dodge scores.
 */
class LaserGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.LASER, difficulty) {

    override val instructions = "Tap to jump\nacross, dodge\nthe beam"

    private var ringR = 0f
    private var playerAngle = -PI.toFloat() / 2f
    private var laserAngle = 0f
    private var laserSpeed = 0f
    private var armed = false
    private var elapsed = 0f
    private val warnArc = 0.55f
    private val dangerArc = 0.20f
    private val trail = Trail(14)

    override fun onResize() {
        ringR = radius * 0.62f
    }

    override fun reset() {
        playerAngle = -PI.toFloat() / 2f
        laserAngle = playerAngle + PI.toFloat()
        laserSpeed = 1.7f * diff
        armed = false
        elapsed = 0f
        trail.clear()
    }

    override fun onTapPlaying() {
        playerAngle = wrap(playerAngle + PI.toFloat())
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        elapsed += dt
        laserSpeed = (1.7f + elapsed * 0.05f) * diff
        laserAngle = wrap(laserAngle + laserSpeed * dt)

        val d = angularDist(laserAngle, playerAngle)
        if (!armed && d < warnArc) armed = true
        if (armed) {
            if (d < dangerArc) {
                spawnBurst(
                    cx + cos(playerAngle) * ringR,
                    cy + sin(playerAngle) * ringR,
                    Palette.RED, 26, radius * 3.2f
                )
                gameOver()
                return
            }
            if (d > warnArc) {
                armed = false
                score++
                Haptics.tick(context)
                spawnBurst(cx + cos(playerAngle) * ringR, cy + sin(playerAngle) * ringR, accent, 8, radius * 1.4f)
            }
        }

        trail.push(cx + cos(playerAngle) * ringR, cy + sin(playerAngle) * ringR)
    }

    override fun drawGame(canvas: Canvas) {
        // Ring.
        glowStroke(canvas, withAlpha(accent, 80), radius * 0.01f) {
            canvas.drawCircle(cx, cy, ringR, it)
        }
        // Core.
        drawGlowDot(canvas, cx, cy, radius * 0.08f, Palette.PURPLE)

        // Laser beam.
        val ex = cx + cos(laserAngle) * radius * 0.98f
        val ey = cy + sin(laserAngle) * radius * 0.98f
        val danger = angularDist(laserAngle, playerAngle) < warnArc
        val beamCol = if (danger) Palette.RED else Palette.ORANGE
        glowStroke(canvas, beamCol, radius * 0.02f) {
            canvas.drawLine(cx, cy, ex, ey, it)
        }
        drawGlowDot(canvas, ex, ey, radius * 0.035f, beamCol)

        // Player.
        drawTrail(canvas, trail, accent, radius * 0.045f)
        drawGlowDot(canvas, cx + cos(playerAngle) * ringR, cy + sin(playerAngle) * ringR, radius * 0.065f, accent)
    }

    private fun wrap(a: Float): Float {
        var x = a
        val twoPi = (2f * PI).toFloat()
        while (x < 0f) x += twoPi
        while (x >= twoPi) x -= twoPi
        return x
    }

    private fun angularDist(a: Float, b: Float): Float {
        val twoPi = (2f * PI).toFloat()
        var d = abs(a - b) % twoPi
        if (d > PI) d = twoPi - d
        return d
    }
}
