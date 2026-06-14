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
 * DEFEND — a turret spins at the centre while invaders close in from the rim.
 * Tap to fire along the barrel; time it so the barrel is aimed at an invader.
 * Let one reach the core and it's over.
 */
class DefendGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.DEFEND, difficulty) {

    override val instructions = "Tap to fire\nwhen aimed at\nan invader"

    private class Foe(var angle: Float, var dist: Float, var speed: Float)
    private class Bolt(val angle: Float, var dist: Float)

    private var coreR = 0f
    private var rimR = 0f
    private var turretAngle = 0f
    private var turretSpeed = 0f
    private var spawnTimer = 0f
    private var spawnInterval = 0f
    private var elapsed = 0f
    private var lastFire = -10f
    private val cd = 0.22f
    private val foes = ArrayList<Foe>()
    private val bolts = ArrayList<Bolt>()

    override fun onResize() {
        coreR = radius * 0.12f
        rimR = radius * 0.9f
    }

    override fun reset() {
        turretAngle = 0f
        turretSpeed = 1.4f * diff
        spawnTimer = 0f
        spawnInterval = 1.3f
        elapsed = 0f
        lastFire = -10f
        foes.clear()
        bolts.clear()
    }

    override fun onTapPlaying() {
        if (time - lastFire < cd) return
        lastFire = time
        bolts.add(Bolt(turretAngle, coreR))
        val tol = 0.24f
        var hit: Foe? = null
        var best = Float.MAX_VALUE
        for (f in foes) {
            if (angularDist(f.angle, turretAngle) < tol && f.dist < best) {
                hit = f; best = f.dist
            }
        }
        if (hit != null) {
            score++
            Haptics.tick(context)
            spawnBurst(cx + cos(hit.angle) * hit.dist, cy + sin(hit.angle) * hit.dist, accent, 12, radius * 1.6f)
            foes.remove(hit)
        }
    }

    override fun update(dt: Float) {
        elapsed += dt
        turretAngle = wrap(turretAngle + turretSpeed * dt)

        spawnTimer += dt
        if (spawnTimer >= spawnInterval) {
            spawnTimer = 0f
            foes.add(
                Foe(
                    (Math.random() * 2.0 * PI).toFloat(),
                    rimR,
                    radius * (0.16f + elapsed * 0.004f) * diff
                )
            )
            spawnInterval = (1.3f / diff - elapsed * 0.01f).coerceAtLeast(0.45f)
        }

        val fi = foes.iterator()
        while (fi.hasNext()) {
            val f = fi.next()
            f.dist -= f.speed * dt
            if (f.dist <= coreR) {
                spawnBurst(cx, cy, Palette.RED, 28, radius * 3.0f)
                gameOver()
                return
            }
        }

        val bi = bolts.iterator()
        while (bi.hasNext()) {
            val b = bi.next()
            b.dist += radius * 3.2f * dt
            if (b.dist > rimR) bi.remove()
        }
    }

    override fun drawGame(canvas: Canvas) {
        fill.maskFilter = null
        // Rim.
        stroke.maskFilter = null
        stroke.color = Palette.BG_SOFT
        stroke.strokeWidth = radius * 0.012f
        canvas.drawCircle(cx, cy, rimR, stroke)

        // Foes.
        for (f in foes) {
            val danger = f.dist < radius * 0.4f
            drawGlowDot(
                canvas, cx + cos(f.angle) * f.dist, cy + sin(f.angle) * f.dist,
                radius * 0.05f, if (danger) Palette.RED else Palette.ORANGE
            )
        }

        // Bolts.
        for (b in bolts) {
            drawGlowDot(canvas, cx + cos(b.angle) * b.dist, cy + sin(b.angle) * b.dist, radius * 0.025f, Palette.YELLOW)
        }

        // Turret barrel.
        val bx = cx + cos(turretAngle) * radius * 0.32f
        val by = cy + sin(turretAngle) * radius * 0.32f
        glowStroke(canvas, accent, radius * 0.025f) {
            canvas.drawLine(cx, cy, bx, by, it)
        }
        // Core.
        drawGlowDot(canvas, cx, cy, coreR, accent)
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
