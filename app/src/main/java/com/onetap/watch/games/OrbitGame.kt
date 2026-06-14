package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import com.onetap.watch.Games
import com.onetap.watch.GameView
import com.onetap.watch.Haptics
import com.onetap.watch.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * ORBIT — a dot circles a planet on a fixed ring. Spikes grow inward from the
 * rim at random angles; tap to reverse your spin and dodge them. Every spike
 * you dodge is a point. It speeds up the longer you survive.
 */
class OrbitGame(context: Context) : GameView(context, Games.ORBIT) {

    override val instructions = "Tap to flip\nspin & dodge\nthe spikes"

    private class Spike(var angle: Float, var progress: Float, var speed: Float)

    private var playerAngle = -PI.toFloat() / 2f   // start at the top
    private var dir = 1f
    private var angSpeed = 2.0f                     // radians / second
    private var ringR = 0f

    private val spikes = ArrayList<Spike>()
    private var spawnTimer = 0f
    private var spawnInterval = 1.4f
    private var elapsed = 0f

    private val dangerArc = 0.42f   // radians: how close to a landed spike is fatal

    override fun onResize() {
        ringR = radius * 0.60f
    }

    override fun reset() {
        playerAngle = -PI.toFloat() / 2f
        dir = 1f
        angSpeed = 2.0f
        spawnTimer = 0f
        spawnInterval = 1.4f
        elapsed = 0f
        spikes.clear()
    }

    override fun onTapPlaying() {
        dir = -dir
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        elapsed += dt
        // Gentle difficulty ramp.
        angSpeed = 2.0f + elapsed * 0.06f
        spawnInterval = (1.4f - elapsed * 0.02f).coerceAtLeast(0.55f)

        playerAngle += dir * angSpeed * dt
        playerAngle = wrap(playerAngle)

        spawnTimer += dt
        if (spawnTimer >= spawnInterval) {
            spawnTimer = 0f
            spawnSpike()
        }

        val it = spikes.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.progress += s.speed * dt
            if (s.progress >= 1f) {
                // Spike has reached the ring band — resolve hit or dodge.
                if (angularDist(s.angle, playerAngle) < dangerArc) {
                    gameOver()
                    return
                }
                score++
                Haptics.tick(context)
                it.remove()
            }
        }
    }

    private fun spawnSpike() {
        // Bias spikes towards (but not exactly on) the player so the player has
        // to actually react, while keeping every spike dodgeable.
        val ahead = playerAngle + dir * (0.9f + Math.random().toFloat() * 1.6f)
        val angle = wrap(ahead + (Math.random().toFloat() - 0.5f) * 1.2f)
        spikes.add(Spike(angle, 0f, 0.55f + elapsed * 0.01f))
    }

    override fun drawGame(canvas: Canvas) {
        // Orbit ring.
        stroke.color = Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent))
        stroke.strokeWidth = radius * 0.018f
        canvas.drawCircle(cx, cy, ringR, stroke)

        // Central planet.
        drawGlowDot(canvas, cx, cy, radius * 0.10f, Palette.PURPLE)

        // Spikes travelling inward from the rim.
        for (s in spikes) {
            val outerR = radius * 0.96f
            val tipR = outerR - (outerR - ringR) * s.progress
            val baseR = tipR + radius * 0.10f
            val near = s.progress > 0.75f
            val col = if (near) Palette.RED else Palette.ORANGE
            fill.color = col
            val half = 0.16f
            val ax = cx + cos(s.angle - half) * baseR
            val ay = cy + sin(s.angle - half) * baseR
            val bx = cx + cos(s.angle + half) * baseR
            val by = cy + sin(s.angle + half) * baseR
            val tx = cx + cos(s.angle) * tipR
            val ty = cy + sin(s.angle) * tipR
            val path = android.graphics.Path()
            path.moveTo(ax, ay)
            path.lineTo(tx, ty)
            path.lineTo(bx, by)
            path.close()
            canvas.drawPath(path, fill)
        }

        // Player dot on the ring.
        val px = cx + cos(playerAngle) * ringR
        val py = cy + sin(playerAngle) * ringR
        drawGlowDot(canvas, px, py, radius * 0.065f, accent)

        // Tiny direction arrow on the player to make the spin readable.
        fill.color = Palette.BG
        val lead = playerAngle + dir * 0.20f
        canvas.drawCircle(
            cx + cos(lead) * ringR,
            cy + sin(lead) * ringR,
            radius * 0.018f,
            fill
        )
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
