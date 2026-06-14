package com.onetap.watch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Base class for every one-tap mini-game.
 *
 * Responsibilities shared by all games:
 *  - A delta-time game loop driven by [Choreographer] (smooth, vsync-aligned).
 *  - A simple state machine: READY -> PLAYING -> OVER -> (tap) -> PLAYING.
 *  - Single-tap input dispatch.
 *  - Shared neon visuals: gradient + starfield background, real bloom glow
 *    (via [BlurMaskFilter]), a particle system, neon text, a death flash.
 *  - HUD (live score), the start card and the game-over card.
 *  - High-score persistence + haptics.
 *
 * Subclasses implement the actual game in [reset], [onStart], [update] and
 * [drawGame], and react to a tap during play via [onTapPlaying].
 */
abstract class GameView(
    context: Context,
    val gameId: String,
    private val difficulty: Difficulty
) : View(context) {

    protected enum class State { READY, PLAYING, OVER }

    protected var state = State.READY
        private set

    /** Difficulty speed/spawn multiplier (0.8 easy, 1.25 hard, 1.7 impossible). */
    protected val diff = difficulty.factor

    /** High-score key is per game AND per difficulty. */
    private val scoreKey = "${gameId}_${difficulty.key}"

    /** Live geometry, updated on every size change. */
    protected var vw = 0f
    protected var vh = 0f
    protected var cx = 0f
    protected var cy = 0f
    protected var radius = 0f

    /** Seconds since the view appeared — handy for pulsing/animated glow. */
    protected var time = 0f
        private set

    protected var score = 0
    protected var best = Prefs.best(context, scoreKey)
    private var newRecord = false

    protected val accent = Palette.accent(gameId)

    // ---- Paints reused across frames (never allocate in onDraw) ----
    protected val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    protected val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    protected val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    // ---- Background (gradient + starfield) ----
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float)
    private val stars = ArrayList<Star>()

    // ---- Particle system ----
    private class Particle {
        var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
        var life = 0f; var maxLife = 1f; var size = 0f; var color = 0
        var alive = false
    }
    private val particles = ArrayList<Particle>()

    /** Red→accent screen flash, 1f right after death, decays to 0. */
    private var flash = 0f

    // ---- Loop bookkeeping ----
    private var running = false
    private var lastFrameNanos = 0L

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            val dt = if (lastFrameNanos == 0L) 0f
            else (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
            lastFrameNanos = frameTimeNanos
            // Clamp dt so a hiccup or a paused screen can't teleport entities.
            val clamped = if (dt > 0.05f) 0.05f else dt
            time += clamped
            if (state == State.PLAYING && clamped > 0f) update(clamped)
            updateParticles(clamped)
            if (flash > 0f) flash = (flash - clamped * 1.6f).coerceAtLeast(0f)
            invalidate()
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        keepScreenOn = true
    }

    // ---- Lifecycle / loop control (driven by GameActivity + window state) ----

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

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        resumeLoop()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pauseLoop()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) resumeLoop() else pauseLoop()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        vw = w.toFloat()
        vh = h.toFloat()
        cx = vw / 2f
        cy = vh / 2f
        radius = min(vw, vh) / 2f
        text.textSize = radius * 0.13f
        buildBackground()
        onResize()
        reset()
        state = State.READY
    }

    private fun buildBackground() {
        // Subtle radial vignette tinted toward the game's accent in the centre.
        val center = blend(Palette.BG_SOFT, accent, 0.18f)
        val edge = Color.rgb(4, 5, 9)
        bgPaint.shader = RadialGradient(
            cx, cy, radius * 1.2f,
            intArrayOf(center, Palette.BG, edge),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        // Scatter a faint starfield inside the round face.
        stars.clear()
        val rnd = Random(gameId.hashCode().toLong())
        repeat(46) {
            val ang = rnd.nextFloat() * 6.2832f
            val dist = radius * (0.12f + rnd.nextFloat() * 0.86f)
            stars.add(
                Star(
                    cx + (sin(ang) * dist),
                    cy + (sin(ang + 1.57f) * dist),
                    radius * (0.004f + rnd.nextFloat() * 0.012f),
                    rnd.nextFloat() * 6.2832f,
                    0.6f + rnd.nextFloat() * 1.8f
                )
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            handleTap()
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun handleTap() {
        when (state) {
            State.READY -> startGame()
            State.PLAYING -> onTapPlaying()
            State.OVER -> startGame() // instant retry
        }
    }

    private fun startGame() {
        reset()
        score = 0
        newRecord = false
        particles.forEach { it.alive = false }
        state = State.PLAYING
        onStart()
    }

    /** Subclasses call this when the player loses. */
    protected fun gameOver() {
        if (state != State.PLAYING) return
        state = State.OVER
        flash = 1f
        newRecord = Prefs.submit(context, scoreKey, score)
        best = Prefs.best(context, scoreKey)
        if (newRecord) Haptics.pop(context) else Haptics.crash(context)
    }

    // ============================================================
    //  Rendering
    // ============================================================

    override fun onDraw(canvas: Canvas) {
        drawBackground(canvas)
        drawGame(canvas)
        drawParticles(canvas)
        if (flash > 0f) {
            val a = (flash * 120f).toInt().coerceIn(0, 255)
            fill.color = Color.argb(a, 255, 60, 90)
            fill.maskFilter = null
            fill.shader = null
            canvas.drawRect(0f, 0f, vw, vh, fill)
        }
        when (state) {
            State.READY -> drawReadyCard(canvas)
            State.PLAYING -> drawHud(canvas)
            State.OVER -> drawOverCard(canvas)
        }
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawColor(Palette.BG)
        bgPaint.maskFilter = null
        canvas.drawRect(0f, 0f, vw, vh, bgPaint)
        for (s in stars) {
            val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(time * s.speed + s.phase))
            starPaint.color = Color.argb((tw * 180).toInt(), 230, 240, 255)
            canvas.drawCircle(s.x, s.y, s.r, starPaint)
        }
    }

    private fun drawHud(canvas: Canvas) {
        neonText(canvas, score.toString(), cx, cy - radius * 0.58f, radius * 0.22f, Color.WHITE)
    }

    private fun drawReadyCard(canvas: Canvas) {
        dimBackground(canvas, 140)
        neonText(canvas, Games.title(gameId), cx, cy - radius * 0.40f, radius * 0.21f, accent)

        text.clearShadowLayer()
        text.color = difficulty.color
        text.textSize = radius * 0.10f
        canvas.drawText(difficulty.label, cx, cy - radius * 0.22f, text)

        text.maskFilter = null
        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.10f
        drawMultiline(canvas, instructions, cx, cy + radius * 0.0f, radius * 0.15f)

        val pulse = 0.5f + 0.5f * sin(time * 3.2f)
        neonText(
            canvas, "TAP TO START", cx, cy + radius * 0.52f, radius * 0.12f,
            Palette.TEXT, glowAlpha = 0.4f + pulse * 0.6f
        )

        if (best > 0) {
            text.clearShadowLayer()
            text.color = Palette.TEXT_DIM
            text.textSize = radius * 0.10f
            canvas.drawText("BEST $best", cx, cy + radius * 0.70f, text)
        }
    }

    private fun drawOverCard(canvas: Canvas) {
        dimBackground(canvas, 165)
        val headColor = if (newRecord) Palette.YELLOW else Palette.RED
        neonText(
            canvas, if (newRecord) "NEW BEST!" else "GAME OVER",
            cx, cy - radius * 0.34f, radius * 0.17f, headColor
        )

        neonText(canvas, score.toString(), cx, cy + radius * 0.08f, radius * 0.42f, Color.WHITE)

        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.10f
        canvas.drawText("BEST $best", cx, cy + radius * 0.32f, text)

        val pulse = 0.5f + 0.5f * sin(time * 3.2f)
        neonText(
            canvas, "TAP TO RETRY", cx, cy + radius * 0.53f, radius * 0.11f,
            accent, glowAlpha = 0.4f + pulse * 0.6f
        )
        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.085f
        canvas.drawText("swipe → menu", cx, cy + radius * 0.69f, text)
    }

    private fun dimBackground(canvas: Canvas, alpha: Int) {
        fill.maskFilter = null
        fill.color = Color.argb(alpha, 4, 6, 11)
        canvas.drawRect(0f, 0f, vw, vh, fill)
    }

    private fun drawMultiline(canvas: Canvas, s: String, x: Float, firstY: Float, lineH: Float) {
        var y = firstY
        for (line in s.split("\n")) {
            canvas.drawText(line, x, y, text)
            y += lineH
        }
    }

    // ============================================================
    //  Glow / neon helpers for subclasses
    // ============================================================

    /** Bloom dot: blurred halo + solid body + a hot white-ish core. */
    protected fun drawGlowDot(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        glow.color = withAlpha(color, 150)
        glow.maskFilter = BlurMaskFilter(r * 1.1f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(x, y, r * 1.25f, glow)

        glow.maskFilter = null
        fill.maskFilter = null
        fill.color = color
        canvas.drawCircle(x, y, r, fill)

        fill.color = withAlpha(blend(color, Color.WHITE, 0.7f), 235)
        canvas.drawCircle(x, y, r * 0.42f, fill)
    }

    /** Stroke with an outer glow of the same colour (e.g. a neon ring/arc). */
    protected fun glowStroke(canvas: Canvas, color: Int, width: Float, draw: (Paint) -> Unit) {
        stroke.color = withAlpha(color, 120)
        stroke.strokeWidth = width * 2.1f
        stroke.maskFilter = BlurMaskFilter(width * 1.6f, BlurMaskFilter.Blur.NORMAL)
        draw(stroke)
        stroke.maskFilter = null
        stroke.color = color
        stroke.strokeWidth = width
        draw(stroke)
    }

    /** Centred neon text with a soft same-colour glow. */
    protected fun neonText(
        canvas: Canvas, s: String, x: Float, y: Float, size: Float, color: Int,
        glowAlpha: Float = 0.85f
    ) {
        text.maskFilter = null
        text.textAlign = Paint.Align.CENTER
        text.textSize = size
        text.color = color
        text.setShadowLayer(size * 0.55f, 0f, 0f, withAlpha(color, (glowAlpha * 255).toInt()))
        canvas.drawText(s, x, y, text)
        text.clearShadowLayer()
    }

    /** Spawns a celebratory / explosive burst of particles. */
    protected fun spawnBurst(x: Float, y: Float, color: Int, count: Int, speed: Float) {
        repeat(count) {
            val p = freeParticle()
            val ang = Random.nextFloat() * 6.2832f
            val sp = speed * (0.35f + Random.nextFloat() * 0.85f)
            p.x = x; p.y = y
            p.vx = (sin(ang) * sp)
            p.vy = (sin(ang + 1.57f) * sp)
            p.maxLife = 0.35f + Random.nextFloat() * 0.5f
            p.life = p.maxLife
            p.size = radius * (0.012f + Random.nextFloat() * 0.03f)
            p.color = color
            p.alive = true
        }
    }

    private fun freeParticle(): Particle {
        for (p in particles) if (!p.alive) return p
        val p = Particle()
        particles.add(p)
        return p
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.alive) continue
            p.life -= dt
            if (p.life <= 0f) { p.alive = false; continue }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.90f
            p.vy *= 0.90f
        }
    }

    private fun drawParticles(canvas: Canvas) {
        fill.shader = null
        for (p in particles) {
            if (!p.alive) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            // Soft outer
            fill.maskFilter = null
            fill.color = withAlpha(p.color, (t * 90).toInt())
            canvas.drawCircle(p.x, p.y, p.size * (1f + (1f - t) * 1.6f), fill)
            // Bright core
            fill.color = withAlpha(blend(p.color, Color.WHITE, 0.4f), (t * 230).toInt())
            canvas.drawCircle(p.x, p.y, p.size * t, fill)
        }
    }

    // ---- Colour utilities ----

    protected fun withAlpha(color: Int, a: Int): Int =
        Color.argb(a.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    protected fun blend(a: Int, b: Int, t: Float): Int {
        val it = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * it).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * it).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * it).toInt()
        )
    }

    // ---- Motion trails ----

    /** A short ring buffer of recent positions, used to draw a glowing trail. */
    protected class Trail(private val cap: Int) {
        val xs = ArrayDeque<Float>()
        val ys = ArrayDeque<Float>()
        val size get() = xs.size
        fun push(x: Float, y: Float) {
            xs.addLast(x); ys.addLast(y)
            if (xs.size > cap) { xs.removeFirst(); ys.removeFirst() }
        }
        fun clear() { xs.clear(); ys.clear() }
    }

    /** Draws [trail] as fading dots, oldest faint/small, newest bright/large. */
    protected fun drawTrail(canvas: Canvas, trail: Trail, color: Int, headR: Float) {
        fill.maskFilter = null
        val n = trail.size
        for (i in 0 until n) {
            val t = (i + 1f) / n
            fill.color = withAlpha(color, (t * t * 150).toInt())
            canvas.drawCircle(trail.xs[i], trail.ys[i], headR * (0.25f + t * 0.75f), fill)
        }
    }

    /** Glowing filled path: a blurred pass under a crisp pass. */
    protected fun drawGlowPath(canvas: Canvas, path: android.graphics.Path, color: Int, blur: Float) {
        fill.color = withAlpha(color, 130)
        fill.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        canvas.drawPath(path, fill)
        fill.maskFilter = null
        fill.color = color
        canvas.drawPath(path, fill)
    }

    // ============================================================
    //  Contract for subclasses
    // ============================================================

    /** One-line-per-newline hint shown on the start card. */
    protected abstract val instructions: String

    /** Called once when geometry is known. Optional. */
    protected open fun onResize() {}

    /** Build / rebuild all game entities to their initial state. */
    protected abstract fun reset()

    /** Called right after the game flips to PLAYING. Optional. */
    protected open fun onStart() {}

    /** Advance the simulation by [dt] seconds. Only called while PLAYING. */
    protected abstract fun update(dt: Float)

    /** Draw the game world (called every frame, in every state). */
    protected abstract fun drawGame(canvas: Canvas)

    /** A tap that happened during PLAYING. */
    protected abstract fun onTapPlaying()
}
