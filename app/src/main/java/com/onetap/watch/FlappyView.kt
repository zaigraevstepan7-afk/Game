package com.onetap.watch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * NEON BIRD — a fully self-contained one-tap Flappy game tuned for the round
 * Wear OS screen. Tap to flap through the neon pipes. Pick a difficulty on the
 * home / game-over screen to start a run.
 *
 * Everything (game loop, physics, parallax background, particles, glow text,
 * difficulty selection and high-score persistence) lives in this one view so
 * the app stays small and predictable.
 */
class FlappyView(context: Context) : View(context) {

    private enum class State { HOME, PLAYING, DEAD }

    private var state = State.HOME

    // ---- Geometry ----
    private var vw = 0f
    private var vh = 0f
    private var cx = 0f
    private var cy = 0f
    private var radius = 0f
    private var groundY = 0f
    private var groundH = 0f

    // ---- Time / loop ----
    private var time = 0f
    private var running = false
    private var lastFrameNanos = 0L

    // ---- Bird ----
    private var birdX = 0f
    private var birdY = 0f
    private var birdVy = 0f
    private var birdR = 0f
    private var birdRot = 0f
    private var wingPhase = 0f

    // ---- Physics (constant across difficulties for consistent control) ----
    private var gravity = 0f
    private var flapV = 0f

    // ---- Pipes ----
    private class Pipe(var x: Float, var gapY: Float, var passed: Boolean)
    private val pipes = ArrayList<Pipe>()
    private var pipeW = 0f
    private var gapH = 0f
    private var spacing = 0f
    private var scrollSpeed = 0f

    // ---- Parallax ----
    private var groundOffset = 0f
    private var skyOffset = 0f
    private var skyShader: Shader? = null

    // ---- Score ----
    private var score = 0
    private var best = 0
    private var difficulty = Difficulty.EASY

    // ---- Stars ----
    private class Star(val x: Float, val y: Float, val r: Float, val ph: Float, val sp: Float)
    private val stars = ArrayList<Star>()

    // ---- Particles ----
    private class Particle {
        var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
        var life = 0f; var maxLife = 1f; var size = 0f; var color = 0; var alive = false
    }
    private val particles = ArrayList<Particle>()

    // ---- Difficulty pills (home / dead overlay) ----
    private val pillRects = ArrayList<RectF>()

    // ---- Paints ----
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val sky = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            val dt = if (lastFrameNanos == 0L) 0f else (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
            lastFrameNanos = frameTimeNanos
            val cdt = if (dt > 0.05f) 0.05f else dt
            time += cdt
            if (state == State.PLAYING && cdt > 0f) update(cdt)
            updateParticles(cdt)
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        keepScreenOn = true
        difficulty = Prefs.difficulty(context)
    }

    // ============================================================ lifecycle

    fun resumeLoop() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun pauseLoop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); resumeLoop() }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); pauseLoop() }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) resumeLoop() else pauseLoop()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        vw = w.toFloat(); vh = h.toFloat()
        cx = vw / 2f; cy = vh / 2f
        radius = min(vw, vh) / 2f
        groundH = radius * 0.14f
        groundY = vh - groundH

        birdX = cx - radius * 0.30f
        birdR = radius * 0.085f
        gravity = radius * 4.2f
        flapV = -radius * 1.55f
        pipeW = radius * 0.28f
        spacing = radius * 1.7f

        skyShader = LinearGradient(
            0f, 0f, 0f, vh,
            intArrayOf(Palette.SKY_TOP, Palette.SKY_MID, Palette.SKY_LOW),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        buildStars()
        layoutPills()
        resetToHome()
    }

    private fun buildStars() {
        stars.clear()
        val rnd = java.util.Random(42)
        repeat(40) {
            stars.add(
                Star(
                    rnd.nextFloat() * vw,
                    rnd.nextFloat() * (groundY * 0.9f),
                    radius * (0.004f + rnd.nextFloat() * 0.012f),
                    rnd.nextFloat() * 6.28f,
                    0.6f + rnd.nextFloat() * 1.8f
                )
            )
        }
    }

    private fun layoutPills() {
        pillRects.clear()
        val pillW = vw * 0.62f
        val pillH = radius * 0.28f
        val gap = radius * 0.09f
        val totalH = 3 * pillH + 2 * gap
        var y = cy - totalH / 2f + radius * 0.30f
        for (i in 0 until 3) {
            pillRects.add(RectF(cx - pillW / 2f, y, cx + pillW / 2f, y + pillH))
            y += pillH + gap
        }
    }

    // ============================================================ input

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        if (state == State.PLAYING) {
            flap()
        } else {
            // HOME or DEAD: tapping a difficulty pill starts a run.
            for (i in pillRects.indices) {
                if (pillRects[i].contains(event.x, event.y)) {
                    startGame(Difficulty.entries[i])
                    break
                }
            }
        }
        return true
    }

    private fun flap() {
        birdVy = flapV
        spawnBurst(birdX - birdR * 0.8f, birdY + birdR * 0.5f, Palette.CYAN, 5, radius * 0.9f)
        Haptics.tick(context)
    }

    // ============================================================ game flow

    private fun resetToHome() {
        state = State.HOME
        birdY = cy
        birdVy = 0f
        birdRot = 0f
        pipes.clear()
        best = Prefs.best(context, scoreKey())
    }

    private fun scoreKey() = "flappy_${difficulty.key}"

    private fun startGame(d: Difficulty) {
        difficulty = d
        Prefs.setDifficulty(context, d)
        // Difficulty only changes scroll speed and gap size — control stays equal.
        scrollSpeed = radius * 0.95f * d.factor
        gapH = radius * (1.05f - 0.32f * d.factor)
        best = Prefs.best(context, scoreKey())

        score = 0
        birdY = cy
        birdVy = flapV * 0.5f
        birdRot = 0f
        particles.forEach { it.alive = false }
        pipes.clear()
        var x = vw + radius * 0.6f
        repeat(4) { pipes.add(Pipe(x, randomGapY(), false)); x += spacing }
        state = State.PLAYING
        Haptics.tick(context)
    }

    private fun die() {
        if (state != State.PLAYING) return
        state = State.DEAD
        spawnBurst(birdX, birdY, Palette.RED, 26, radius * 3.0f)
        if (Prefs.submit(context, scoreKey(), score)) best = score
        Haptics.crash(context)
    }

    private fun randomGapY(): Float {
        val margin = gapH / 2f + radius * 0.12f
        val lo = margin
        val hi = groundY - margin
        return lo + Math.random().toFloat() * (hi - lo).coerceAtLeast(radius * 0.1f)
    }

    // ============================================================ update

    private fun update(dt: Float) {
        scrollSpeed += dt * radius * 0.012f
        groundOffset = (groundOffset + scrollSpeed * dt) % (radius * 0.2f)
        skyOffset += scrollSpeed * 0.25f * dt

        birdVy += gravity * dt
        birdY += birdVy * dt
        wingPhase += dt * 14f

        // Bird tilt follows vertical velocity.
        val targetRot = (birdVy / (radius * 2.4f)).coerceIn(-0.5f, 1.1f)
        birdRot += (targetRot - birdRot) * (1f - Math.pow(0.0001, dt.toDouble()).toFloat())

        // Ceiling clamp (no death), ground death.
        if (birdY - birdR < 0f) { birdY = birdR; if (birdVy < 0f) birdVy = 0f }
        if (birdY + birdR > groundY) { die(); return }

        for (p in pipes) {
            p.x -= scrollSpeed * dt
            if (!p.passed && p.x + pipeW < birdX) {
                p.passed = true
                score++
                Haptics.tick(context)
                spawnBurst(birdX, birdY, Palette.YELLOW, 8, radius * 1.3f)
            }
            if (birdX + birdR * 0.85f > p.x && birdX - birdR * 0.85f < p.x + pipeW) {
                val gapTop = p.gapY - gapH / 2f
                val gapBottom = p.gapY + gapH / 2f
                if (birdY - birdR < gapTop || birdY + birdR > gapBottom) { die(); return }
            }
        }

        val first = pipes.firstOrNull()
        if (first != null && first.x + pipeW < 0f) {
            pipes.removeAt(0)
            val lastX = pipes.lastOrNull()?.x ?: vw
            pipes.add(Pipe(lastX + spacing, randomGapY(), false))
        }
    }

    // ============================================================ drawing

    override fun onDraw(canvas: Canvas) {
        drawSky(canvas)
        drawSkyline(canvas)
        drawPipes(canvas)
        drawGround(canvas)
        drawBird(canvas)
        drawParticles(canvas)

        when (state) {
            State.PLAYING -> neonText(canvas, score.toString(), cx, cy - radius * 0.58f, radius * 0.26f, Color.WHITE)
            else -> drawOverlay(canvas)
        }
    }

    private fun drawSky(canvas: Canvas) {
        sky.shader = skyShader
        canvas.drawRect(0f, 0f, vw, vh, sky)
        sky.shader = null
        for (s in stars) {
            val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(time * s.sp + s.ph))
            fill.color = Color.argb((tw * 170).toInt(), 230, 240, 255)
            canvas.drawCircle(s.x, s.y, s.r, fill)
        }
    }

    /** Parallax neon skyline silhouette just above the ground. */
    private fun drawSkyline(canvas: Canvas) {
        val bw = radius * 0.26f
        val period = bw
        val off = (skyOffset % period)
        var i = -1
        var x = -off - period
        while (x < vw + period) {
            val idx = (i + (skyOffset / period).toInt())
            val hh = radius * (0.18f + 0.16f * abs(sin(idx * 1.7f)))
            val top = groundY - hh
            fill.maskFilter = null
            fill.color = Color.parseColor("#0E1530")
            canvas.drawRect(x, top, x + bw * 0.82f, groundY, fill)
            stroke.maskFilter = null
            stroke.color = withAlpha(Palette.CYAN, 60)
            stroke.strokeWidth = radius * 0.006f
            canvas.drawLine(x, top, x + bw * 0.82f, top, stroke)
            x += period
            i++
        }
    }

    private fun drawPipes(canvas: Canvas) {
        for (p in pipes) {
            val gapTop = p.gapY - gapH / 2f
            val gapBottom = p.gapY + gapH / 2f
            drawPipe(canvas, p.x, 0f, gapTop, true)
            drawPipe(canvas, p.x, gapBottom, groundY, false)
        }
    }

    private fun drawPipe(canvas: Canvas, x: Float, top: Float, bottom: Float, capAtBottom: Boolean) {
        if (bottom <= top) return
        val r = pipeW * 0.22f
        fill.maskFilter = null
        fill.color = blend(Palette.PIPE, Palette.BG, 0.45f)
        canvas.drawRoundRect(x, top, x + pipeW, bottom, r, r, fill)
        // Neon outline glow.
        glowStroke(canvas, Palette.PIPE, radius * 0.012f) {
            canvas.drawRoundRect(x, top, x + pipeW, bottom, r, r, it)
        }
        // Bright cap at the gap end.
        val capY = if (capAtBottom) bottom - pipeW * 0.45f else top
        val capH = pipeW * 0.45f
        fill.color = withAlpha(Palette.PIPE, 220)
        canvas.drawRoundRect(x - pipeW * 0.06f, capY, x + pipeW + pipeW * 0.06f, capY + capH, r, r, fill)
    }

    private fun drawGround(canvas: Canvas) {
        fill.maskFilter = null
        fill.color = Color.parseColor("#0A0F1E")
        canvas.drawRect(0f, groundY, vw, vh, fill)
        glowStroke(canvas, Palette.CYAN, radius * 0.012f) {
            canvas.drawLine(0f, groundY, vw, groundY, it)
        }
        // Scrolling dashes.
        fill.color = withAlpha(Palette.CYAN, 90)
        var x = -groundOffset
        while (x < vw) {
            canvas.drawRect(x, groundY + groundH * 0.45f, x + radius * 0.08f, groundY + groundH * 0.6f, fill)
            x += radius * 0.2f
        }
    }

    private fun drawBird(canvas: Canvas) {
        canvas.save()
        canvas.translate(birdX, birdY)
        canvas.rotate(Math.toDegrees(birdRot.toDouble()).toFloat())

        // Glow halo + solid body.
        fill.color = withAlpha(Palette.BIRD, 150)
        fill.maskFilter = BlurMaskFilter(birdR * 1.1f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(0f, 0f, birdR * 1.25f, fill)
        fill.maskFilter = null
        fill.color = Palette.BIRD
        canvas.drawCircle(0f, 0f, birdR, fill)
        // Belly.
        fill.color = blend(Palette.BIRD, Color.WHITE, 0.35f)
        canvas.drawCircle(0f, birdR * 0.2f, birdR * 0.6f, fill)
        // Wing (flaps).
        val wing = sin(wingPhase) * birdR * 0.5f
        fill.color = blend(Palette.ORANGE, Color.WHITE, 0.1f)
        canvas.drawOval(-birdR * 0.7f, -birdR * 0.1f + wing * 0.2f, birdR * 0.2f, birdR * 0.5f + wing, fill)
        // Beak.
        fill.color = Palette.ORANGE
        val beak = Path().apply {
            moveTo(birdR * 0.7f, -birdR * 0.1f)
            lineTo(birdR * 1.25f, birdR * 0.05f)
            lineTo(birdR * 0.7f, birdR * 0.25f)
            close()
        }
        canvas.drawPath(beak, fill)
        // Eye.
        fill.color = Color.WHITE
        canvas.drawCircle(birdR * 0.35f, -birdR * 0.3f, birdR * 0.28f, fill)
        fill.color = Palette.BG
        canvas.drawCircle(birdR * 0.45f, -birdR * 0.3f, birdR * 0.13f, fill)

        canvas.restore()
    }

    // ============================================================ overlay

    private fun drawOverlay(canvas: Canvas) {
        fill.maskFilter = null
        fill.shader = null
        fill.color = Color.argb(150, 4, 6, 11)
        canvas.drawRect(0f, 0f, vw, vh, fill)

        if (state == State.DEAD) {
            neonText(canvas, "SCORE", cx, cy - radius * 0.66f, radius * 0.10f, Palette.TEXT_DIM)
            neonText(canvas, score.toString(), cx, cy - radius * 0.40f, radius * 0.30f, Color.WHITE)
            text.color = Palette.YELLOW
            text.textSize = radius * 0.10f
            text.clearShadowLayer()
            canvas.drawText("BEST $best", cx, cy - radius * 0.20f, text)
        } else {
            neonText(canvas, "NEON BIRD", cx, cy - radius * 0.52f, radius * 0.18f, Palette.YELLOW)
            text.color = Palette.TEXT_DIM
            text.textSize = radius * 0.092f
            text.clearShadowLayer()
            canvas.drawText("выбери сложность", cx, cy - radius * 0.30f, text)
        }

        for (i in pillRects.indices) drawPill(canvas, i, pillRects[i])
    }

    private fun drawPill(canvas: Canvas, index: Int, r: RectF) {
        val d = Difficulty.entries[index]
        val selected = d == difficulty
        val rad = r.height() * 0.5f

        fill.maskFilter = null
        fill.color = if (selected) withAlpha(d.color, 45) else Color.parseColor("#10151F")
        canvas.drawRoundRect(r, rad, rad, fill)
        glowStroke(canvas, d.color, r.height() * (if (selected) 0.07f else 0.045f)) {
            canvas.drawRoundRect(r, rad, rad, it)
        }

        text.clearShadowLayer()
        text.color = d.color
        text.textAlign = Paint.Align.CENTER
        text.textSize = r.height() * 0.40f
        canvas.drawText(d.label, r.centerX(), r.centerY() + r.height() * 0.06f, text)

        val b = Prefs.best(context, "flappy_${d.key}")
        if (b > 0) {
            text.color = Palette.TEXT_DIM
            text.textSize = r.height() * 0.22f
            canvas.drawText("★ $b", r.right - r.height() * 0.7f, r.centerY() + r.height() * 0.30f, text)
        }
    }

    // ============================================================ particles

    private fun spawnBurst(x: Float, y: Float, color: Int, count: Int, speed: Float) {
        repeat(count) {
            val p = freeParticle()
            val ang = Math.random().toFloat() * 6.2832f
            val sp = speed * (0.35f + Math.random().toFloat() * 0.85f)
            p.x = x; p.y = y
            p.vx = sin(ang) * sp
            p.vy = sin(ang + 1.57f) * sp
            p.maxLife = 0.35f + Math.random().toFloat() * 0.45f
            p.life = p.maxLife
            p.size = radius * (0.012f + Math.random().toFloat() * 0.03f)
            p.color = color
            p.alive = true
        }
    }

    private fun freeParticle(): Particle {
        for (p in particles) if (!p.alive) return p
        val p = Particle(); particles.add(p); return p
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.alive) continue
            p.life -= dt
            if (p.life <= 0f) { p.alive = false; continue }
            p.x += p.vx * dt; p.y += p.vy * dt
            p.vx *= 0.9f; p.vy *= 0.9f
        }
    }

    private fun drawParticles(canvas: Canvas) {
        fill.shader = null
        for (p in particles) {
            if (!p.alive) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            fill.maskFilter = null
            fill.color = withAlpha(p.color, (t * 90).toInt())
            canvas.drawCircle(p.x, p.y, p.size * (1f + (1f - t) * 1.6f), fill)
            fill.color = withAlpha(blend(p.color, Color.WHITE, 0.4f), (t * 230).toInt())
            canvas.drawCircle(p.x, p.y, p.size * t, fill)
        }
    }

    // ============================================================ helpers

    private fun glowStroke(canvas: Canvas, color: Int, width: Float, draw: (Paint) -> Unit) {
        stroke.color = withAlpha(color, 120)
        stroke.strokeWidth = width * 2.1f
        stroke.maskFilter = BlurMaskFilter(width * 1.6f, BlurMaskFilter.Blur.NORMAL)
        draw(stroke)
        stroke.maskFilter = null
        stroke.color = color
        stroke.strokeWidth = width
        draw(stroke)
    }

    private fun neonText(canvas: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        text.maskFilter = null
        text.textAlign = Paint.Align.CENTER
        text.textSize = size
        text.color = color
        text.setShadowLayer(size * 0.5f, 0f, 0f, withAlpha(color, 200))
        canvas.drawText(s, x, y, text)
        text.clearShadowLayer()
    }

    private fun withAlpha(c: Int, a: Int) =
        Color.argb(a.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

    private fun blend(a: Int, b: Int, t: Float): Int {
        val it = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * it).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * it).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * it).toInt()
        )
    }
}
