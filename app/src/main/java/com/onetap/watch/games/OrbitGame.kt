package com.onetap.watch.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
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
 * ORBIT — a dot circles a planet on a fixed ring. Spikes grow inward from the
 * rim at random angles; tap to reverse your spin and dodge them. Every spike
 * you dodge is a point. It speeds up the longer you survive.
 */
class OrbitGame(context: Context, difficulty: Difficulty) :
    GameView(context, Games.ORBIT, difficulty) {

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

    private val dangerArc = 0.42f
    private val trail = Trail(16)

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
        trail.clear()
    }

    override fun onTapPlaying() {
        dir = -dir
        Haptics.tick(context)
    }

    override fun update(dt: Float) {
        elapsed += dt
        angSpeed = (2.0f + elapsed * 0.06f) * diff
        spawnInterval = ((1.4f - elapsed * 0.02f) / diff).coerceAtLeast(0.4f)

        playerAngle = wrap(playerAngle + dir * angSpeed * dt)
        trail.push(cx + cos(playerAngle) * ringR, cy + sin(playerAngle) * ringR)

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
                if (angularDist(s.angle, playerAngle) < dangerArc) {
                    spawnBurst(
                        cx + cos(playerAngle) * ringR,
                        cy + sin(playerAngle) * ringR,
                        Palette.RED, 26, radius * 3.2f
                    )
                    gameOver()
                    return
                }
                score++
                Haptics.tick(context)
                spawnBurst(cx + cos(s.angle) * ringR, cy + sin(s.angle) * ringR, accent, 10, radius * 1.6f)
                it.remove()
            }
        }
    }

    private fun spawnSpike() {
        val ahead = playerAngle + dir * (0.9f + Math.random().toFloat() * 1.6f)
        val angle = wrap(ahead + (Math.random().toFloat() - 0.5f) * 1.2f)
        spikes.add(Spike(angle, 0f, (0.55f + elapsed * 0.01f) * diff))
    }

    override fun drawGame(canvas: Canvas) {
        // Glowing orbit ring.
        glowStroke(canvas, withAlpha(accent, 90), radius * 0.012f) {
            canvas.drawCircle(cx, cy, ringR, it)
        }

        // Central planet with a slow pulse.
        val pulse = 1f + 0.06f * sin(time * 2.2f)
        drawGlowDot(canvas, cx, cy, radius * 0.10f * pulse, Palette.PURPLE)

        // Spikes travelling inward from the rim.
        for (s in spikes) {
            val outerR = radius * 0.96f
            val tipR = outerR - (outerR - ringR) * s.progress
            val baseR = tipR + radius * 0.11f
            val col = if (s.progress > 0.75f) Palette.RED else Palette.ORANGE
            val half = 0.16f
            val path = Path().apply {
                moveTo(cx + cos(s.angle - half) * baseR, cy + sin(s.angle - half) * baseR)
                lineTo(cx + cos(s.angle) * tipR, cy + sin(s.angle) * tipR)
                lineTo(cx + cos(s.angle + half) * baseR, cy + sin(s.angle + half) * baseR)
                close()
            }
            drawGlowPath(canvas, path, col, radius * 0.03f)
        }

        // Player trail + dot.
        drawTrail(canvas, trail, accent, radius * 0.05f)
        val px = cx + cos(playerAngle) * ringR
        val py = cy + sin(playerAngle) * ringR
        drawGlowDot(canvas, px, py, radius * 0.065f, accent)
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
