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
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Launcher menu: a 2x2 grid of glowing neon game tiles sized to fit inside the
 * round watch face. Tapping a tile invokes [onPick] with that game's id.
 */
class MenuView(context: Context, private val onPick: (String) -> Unit) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val tiles = ArrayList<RectF>()
    private var pressedIndex = -1

    private var cx = 0f
    private var cy = 0f
    private var radius = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cx = w / 2f
        cy = h / 2f
        radius = min(w, h) / 2f
        bgPaint.shader = RadialGradient(
            cx, cy, radius * 1.2f,
            intArrayOf(Color.parseColor("#161D2E"), Palette.BG, Color.rgb(4, 5, 9)),
            floatArrayOf(0f, 0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        layoutTiles()
    }

    private fun layoutTiles() {
        tiles.clear()
        val square = radius * 1.30f
        val gap = radius * 0.07f
        val tile = (square - gap) / 2f
        val originX = cx - square / 2f
        val originY = cy - square / 2f + radius * 0.10f
        for (i in 0 until 4) {
            val col = i % 2
            val row = i / 2
            val left = originX + col * (tile + gap)
            val top = originY + row * (tile + gap)
            tiles.add(RectF(left, top, left + tile, top + tile))
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressedIndex = tiles.indexOfFirst { it.contains(event.x, event.y) }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val idx = tiles.indexOfFirst { it.contains(event.x, event.y) }
                if (idx >= 0 && idx == pressedIndex) onPick(Games.ALL[idx])
                pressedIndex = -1
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedIndex = -1
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Palette.BG)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Glowing title.
        neonText(canvas, "ONE-TAP", cx, cy - radius * 0.64f, radius * 0.145f, Palette.TEXT)
        text.clearShadowLayer()
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.082f
        canvas.drawText("pick a game", cx, cy - radius * 0.49f, text)

        for (i in tiles.indices) drawTile(canvas, i, tiles[i])
    }

    private fun drawTile(canvas: Canvas, index: Int, r: RectF) {
        val game = Games.ALL[index]
        val accent = Palette.accent(game)
        val pressed = index == pressedIndex
        val rad = r.width() * 0.22f
        val inset = if (pressed) r.width() * 0.03f else 0f
        val l = r.left + inset; val t = r.top + inset
        val rr = r.right - inset; val bb = r.bottom - inset

        // Card body.
        fill.maskFilter = null
        fill.color = if (pressed) Palette.BG_SOFT else Color.parseColor("#0F1622")
        canvas.drawRoundRect(l, t, rr, bb, rad, rad, fill)

        // Glowing neon border (blurred pass + crisp pass).
        val bw = r.width() * (if (pressed) 0.05f else 0.035f)
        stroke.color = withAlpha(accent, 120)
        stroke.strokeWidth = bw * 2.2f
        stroke.maskFilter = BlurMaskFilter(bw * 1.8f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(l, t, rr, bb, rad, rad, stroke)
        stroke.maskFilter = null
        stroke.color = accent
        stroke.strokeWidth = bw
        canvas.drawRoundRect(l, t, rr, bb, rad, rad, stroke)

        // Glyph + label.
        val gx = r.centerX()
        val gy = r.centerY() - r.height() * 0.08f
        drawGlyph(canvas, game, accent, gx, gy, r.width() * 0.20f)

        text.maskFilter = null
        text.color = Palette.TEXT
        text.setShadowLayer(r.width() * 0.06f, 0f, 0f, withAlpha(accent, 160))
        text.textSize = r.width() * 0.135f
        canvas.drawText(Games.title(game), gx, r.bottom - r.height() * 0.20f, text)
        text.clearShadowLayer()

        val best = Prefs.best(context, game)
        if (best > 0) {
            text.color = Palette.TEXT_DIM
            text.textSize = r.width() * 0.10f
            canvas.drawText("★ $best", gx, r.bottom - r.height() * 0.06f, text)
        }
    }

    private fun neonText(canvas: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        text.maskFilter = null
        text.textSize = size
        text.color = color
        text.setShadowLayer(size * 0.5f, 0f, 0f, withAlpha(color, 200))
        canvas.drawText(s, x, y, text)
        text.clearShadowLayer()
    }

    /** A tiny iconic glyph per game, with a soft glow. */
    private fun drawGlyph(canvas: Canvas, game: String, color: Int, x: Float, y: Float, s: Float) {
        glyph.color = color
        glyph.setShadowLayer(s * 0.4f, 0f, 0f, withAlpha(color, 180))
        when (game) {
            Games.ORBIT -> {
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = s * 0.16f
                canvas.drawCircle(x, y, s, glyph)
                glyph.style = Paint.Style.FILL
                canvas.drawCircle(x + s, y, s * 0.32f, glyph)
                glyph.clearShadowLayer()
                glyph.color = Palette.PURPLE
                canvas.drawCircle(x, y, s * 0.32f, glyph)
            }
            Games.FLAPPY -> {
                glyph.style = Paint.Style.FILL
                canvas.drawCircle(x, y, s * 0.7f, glyph)
                glyph.clearShadowLayer()
                glyph.color = Palette.ORANGE
                canvas.drawCircle(x + s * 0.6f, y, s * 0.25f, glyph)
                glyph.color = Palette.BG
                canvas.drawCircle(x + s * 0.2f, y - s * 0.25f, s * 0.16f, glyph)
            }
            Games.STACK -> {
                glyph.style = Paint.Style.FILL
                val bw = s * 1.6f
                canvas.drawRect(x - bw / 2, y + s * 0.35f, x + bw / 2, y + s * 0.75f, glyph)
                canvas.drawRect(x - bw / 2.4f, y - s * 0.1f, x + bw / 2.4f, y + s * 0.30f, glyph)
                canvas.drawRect(x - bw / 3.2f, y - s * 0.55f, x + bw / 3.2f, y - s * 0.15f, glyph)
            }
            Games.REACTION -> {
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = s * 0.16f
                canvas.drawCircle(x, y, s, glyph)
                glyph.strokeWidth = s * 0.14f
                glyph.color = Palette.TEXT
                val a = Math.toRadians(-50.0)
                canvas.drawLine(x, y, x + (cos(a) * s).toFloat(), y + (sin(a) * s).toFloat(), glyph)
            }
        }
        glyph.clearShadowLayer()
    }

    private fun withAlpha(color: Int, a: Int): Int =
        Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
}
