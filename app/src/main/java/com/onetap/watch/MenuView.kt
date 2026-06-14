package com.onetap.watch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/**
 * Launcher menu: a vertically scrollable list of 14 glowing game cards with a
 * difficulty selector pinned at the top of the list. Tap a card to play; tap the
 * difficulty bar to cycle ЛЕГКО → СЛОЖНО → НЕВОЗМОЖНО. Scroll by dragging or with
 * the rotating crown.
 */
class MenuView(context: Context, private val onPick: (String, Difficulty) -> Unit) :
    View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private var radius = 0f
    private var pad = 0f
    private var selH = 0f
    private var itemH = 0f
    private var gap = 0f

    private var scrollY = 0f
    private var maxScroll = 0f
    private var contentH = 0f

    private var selectorRect = RectF()
    private val cardRects = ArrayList<RectF>()   // content-space rects, index aligns with Games.ALL

    // Touch tracking.
    private var downX = 0f
    private var downY = 0f
    private var downScroll = 0f
    private var dragging = false

    init {
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        radius = min(w, h) / 2f
        val cx = w / 2f
        val cy = h / 2f
        bgPaint.shader = RadialGradient(
            cx, cy, radius * 1.2f,
            intArrayOf(Color.parseColor("#161D2E"), Palette.BG, Color.rgb(4, 5, 9)),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        layoutContent(w.toFloat(), h.toFloat())
        requestFocus()
    }

    private fun layoutContent(w: Float, h: Float) {
        pad = w * 0.08f
        selH = radius * 0.52f
        itemH = radius * 0.44f
        gap = radius * 0.11f

        var y = radius * 0.50f          // top padding (room for title)
        selectorRect = RectF(pad, y, w - pad, y + selH)
        y += selH + gap * 1.4f

        cardRects.clear()
        for (i in Games.ALL.indices) {
            cardRects.add(RectF(pad, y, w - pad, y + itemH))
            y += itemH + gap
        }
        contentH = y + radius * 0.30f
        maxScroll = (contentH - h).coerceAtLeast(0f)
        scrollY = scrollY.coerceIn(0f, maxScroll)
    }

    // ---- Input ----

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y; downScroll = scrollY; dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = event.y - downY
                if (!dragging && kotlin.math.abs(dy) > radius * 0.05f) dragging = true
                if (dragging) {
                    scrollY = (downScroll - dy).coerceIn(0f, maxScroll)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging) handleTap(event.x, event.y + scrollY)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL) {
            val delta = -event.getAxisValue(MotionEvent.AXIS_SCROLL) * radius * 0.5f
            scrollY = (scrollY + delta).coerceIn(0f, maxScroll)
            invalidate()
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun handleTap(x: Float, contentY: Float) {
        if (selectorRect.contains(x, contentY)) {
            cycleDifficulty()
            invalidate()
            return
        }
        for (i in cardRects.indices) {
            if (cardRects[i].contains(x, contentY)) {
                onPick(Games.ALL[i], Prefs.difficulty(context))
                return
            }
        }
    }

    private fun cycleDifficulty() {
        val cur = Prefs.difficulty(context)
        val next = Difficulty.entries[(cur.ordinal + 1) % Difficulty.entries.size]
        Prefs.setDifficulty(context, next)
    }

    // ---- Drawing ----

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Palette.BG)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        canvas.save()
        canvas.translate(0f, -scrollY)

        // Title.
        val cx = width / 2f
        neonText(canvas, "ONE-TAP", cx, radius * 0.30f, radius * 0.15f, Palette.TEXT)
        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.082f
        canvas.drawText("14 ИГР • ОДИН ТАП", cx, radius * 0.42f, text)

        drawSelector(canvas)
        for (i in cardRects.indices) drawCard(canvas, i, cardRects[i])

        canvas.restore()

        drawScrollHint(canvas)
    }

    private fun drawSelector(canvas: Canvas) {
        val r = selectorRect
        val d = Prefs.difficulty(context)
        val rad = r.height() * 0.30f

        fill.maskFilter = null
        fill.color = Color.parseColor("#0F1622")
        canvas.drawRoundRect(r, rad, rad, fill)
        stroke.color = withAlpha(d.color, 130)
        stroke.strokeWidth = r.width() * 0.012f
        stroke.maskFilter = BlurMaskFilter(r.width() * 0.012f * 1.8f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(r, rad, rad, stroke)
        stroke.maskFilter = null
        stroke.color = d.color
        canvas.drawRoundRect(r, rad, rad, stroke)

        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = r.height() * 0.22f
        canvas.drawText("СЛОЖНОСТЬ", r.centerX(), r.top + r.height() * 0.34f, text)

        text.color = d.color
        text.setShadowLayer(r.height() * 0.25f, 0f, 0f, withAlpha(d.color, 180))
        text.textSize = r.height() * 0.34f
        canvas.drawText(d.label, r.centerX(), r.top + r.height() * 0.74f, text)
        text.clearShadowLayer()
    }

    private fun drawCard(canvas: Canvas, index: Int, r: RectF) {
        val game = Games.ALL[index]
        val accent = Palette.accent(game)
        val rad = r.height() * 0.30f

        fill.maskFilter = null
        fill.color = Color.parseColor("#0F1622")
        canvas.drawRoundRect(r, rad, rad, fill)

        val bw = r.height() * 0.05f
        stroke.color = withAlpha(accent, 120)
        stroke.strokeWidth = bw * 2.0f
        stroke.maskFilter = BlurMaskFilter(bw * 1.8f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(r, rad, rad, stroke)
        stroke.maskFilter = null
        stroke.color = accent
        stroke.strokeWidth = bw
        canvas.drawRoundRect(r, rad, rad, stroke)

        // Letter badge.
        val badge = r.height() * 0.62f
        val bx = r.left + r.height() * 0.20f
        val by = r.centerY() - badge / 2f
        val bRect = RectF(bx, by, bx + badge, by + badge)
        fill.color = withAlpha(accent, 45)
        canvas.drawRoundRect(bRect, badge * 0.28f, badge * 0.28f, fill)
        text.clearShadowLayer()
        text.color = accent
        text.textSize = badge * 0.6f
        canvas.drawText(Games.title(game).substring(0, 1), bRect.centerX(), bRect.centerY() + badge * 0.22f, text)

        // Title + best score.
        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = r.height() * 0.30f
        val tx = bx + badge + r.height() * 0.18f
        canvas.drawText(Games.title(game), tx, r.centerY() - r.height() * 0.04f, text)

        val best = Prefs.best(context, "${game}_${Prefs.difficulty(context).key}")
        text.color = Palette.TEXT_DIM
        text.textSize = r.height() * 0.18f
        canvas.drawText(if (best > 0) "★ $best" else "—", tx, r.centerY() + r.height() * 0.26f, text)
        text.textAlign = Paint.Align.CENTER
    }

    private fun drawScrollHint(canvas: Canvas) {
        // Small fade chevrons hinting more content above/below.
        val cx = width / 2f
        text.clearShadowLayer()
        text.textSize = radius * 0.12f
        if (scrollY < maxScroll - 1f) {
            text.color = withAlpha(Palette.TEXT_DIM, 160)
            canvas.drawText("⌄", cx, height - radius * 0.05f, text)
        }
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

    private fun withAlpha(color: Int, a: Int): Int =
        Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
}
