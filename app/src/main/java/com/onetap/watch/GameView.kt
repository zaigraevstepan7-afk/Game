package com.onetap.watch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/**
 * Base class for every one-tap mini-game.
 *
 * Responsibilities shared by all games:
 *  - A delta-time game loop driven by [Choreographer] (smooth, vsync-aligned).
 *  - A simple state machine: READY -> PLAYING -> OVER -> (tap) -> PLAYING.
 *  - Single-tap input dispatch.
 *  - HUD (live score), the start card and the game-over card.
 *  - High-score persistence + haptics.
 *
 * Subclasses implement the actual game in [reset], [onStart], [update] and
 * [drawGame], and react to a tap during play via [onTapPlaying].
 */
abstract class GameView(context: Context, val gameId: String) : View(context) {

    protected enum class State { READY, PLAYING, OVER }

    protected var state = State.READY
        private set

    /** Live geometry, updated on every size change. */
    protected var vw = 0f
    protected var vh = 0f
    protected var cx = 0f
    protected var cy = 0f
    protected var radius = 0f

    protected var score = 0
    protected var best = Prefs.best(context, gameId)
    private var newRecord = false

    protected val accent = Palette.accent(gameId)

    // ---- Paints reused across frames (never allocate in onDraw) ----
    protected val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    protected val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    protected val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    protected val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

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
            if (state == State.PLAYING && clamped > 0f) update(clamped)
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
        onResize()
        reset()
        state = State.READY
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
        state = State.PLAYING
        onStart()
    }

    /** Subclasses call this when the player loses. */
    protected fun gameOver() {
        if (state != State.PLAYING) return
        state = State.OVER
        newRecord = Prefs.submit(context, gameId, score)
        best = Prefs.best(context, gameId)
        if (newRecord) Haptics.pop(context) else Haptics.crash(context)
    }

    // ---- Rendering ----

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Palette.BG)
        drawGame(canvas)
        when (state) {
            State.READY -> drawReadyCard(canvas)
            State.PLAYING -> drawHud(canvas)
            State.OVER -> drawOverCard(canvas)
        }
    }

    private fun drawHud(canvas: Canvas) {
        text.textAlign = Paint.Align.CENTER
        text.color = Color.WHITE
        text.textSize = radius * 0.22f
        canvas.drawText(score.toString(), cx, cy - radius * 0.62f, text)
    }

    private fun drawReadyCard(canvas: Canvas) {
        dimBackground(canvas, 150)
        text.textAlign = Paint.Align.CENTER

        text.color = accent
        text.textSize = radius * 0.22f
        canvas.drawText(Games.title(gameId), cx, cy - radius * 0.30f, text)

        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.105f
        drawMultiline(canvas, instructions, cx, cy - radius * 0.02f, radius * 0.16f)

        text.color = Palette.TEXT
        text.textSize = radius * 0.12f
        canvas.drawText("TAP TO START", cx, cy + radius * 0.52f, text)

        if (best > 0) {
            text.color = Palette.TEXT_DIM
            text.textSize = radius * 0.10f
            canvas.drawText("BEST $best", cx, cy + radius * 0.70f, text)
        }
    }

    private fun drawOverCard(canvas: Canvas) {
        dimBackground(canvas, 175)
        text.textAlign = Paint.Align.CENTER

        text.color = if (newRecord) Palette.YELLOW else Palette.RED
        text.textSize = radius * 0.17f
        canvas.drawText(if (newRecord) "NEW BEST!" else "GAME OVER", cx, cy - radius * 0.34f, text)

        text.color = Palette.TEXT
        text.textSize = radius * 0.40f
        canvas.drawText(score.toString(), cx, cy + radius * 0.06f, text)

        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.10f
        canvas.drawText("BEST $best", cx, cy + radius * 0.30f, text)

        text.color = accent
        text.textSize = radius * 0.105f
        canvas.drawText("TAP TO RETRY", cx, cy + radius * 0.52f, text)
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.085f
        canvas.drawText("swipe → menu", cx, cy + radius * 0.68f, text)
    }

    private fun dimBackground(canvas: Canvas, alpha: Int) {
        fill.color = Color.argb(alpha, 5, 7, 12)
        canvas.drawRect(0f, 0f, vw, vh, fill)
    }

    private fun drawMultiline(
        canvas: Canvas,
        s: String,
        x: Float,
        firstY: Float,
        lineHeight: Float
    ) {
        val lines = s.split("\n")
        var y = firstY
        for (line in lines) {
            canvas.drawText(line, x, y, text)
            y += lineHeight
        }
    }

    // ---- Small drawing helpers for subclasses ----

    /** Draws a soft glowing filled circle (a cheap bloom effect). */
    protected fun drawGlowDot(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        glow.color = Color.argb(70, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x, y, r * 1.9f, glow)
        fill.color = color
        canvas.drawCircle(x, y, r, fill)
    }

    // ---- Contract for subclasses ----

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
