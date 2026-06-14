package com.onetap.watch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Launcher menu: a 2x2 grid of neon game tiles sized to fit inside the round
 * watch face. Tapping a tile invokes [onPick] with that game's id.
 */
class MenuView(context: Context, private val onPick: (String) -> Unit) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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
        layoutTiles()
    }

    private fun layoutTiles() {
        tiles.clear()
        // Grid sized to fit comfortably inside the inscribed square of the circle.
        val square = radius * 1.30f
        val gap = radius * 0.07f
        val tile = (square - gap) / 2f
        val originX = cx - square / 2f
        val originY = cy - square / 2f + radius * 0.10f   // nudge down, title sits above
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
                if (idx >= 0 && idx == pressedIndex) {
                    onPick(Games.ALL[idx])
                }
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

        // Title.
        text.color = Palette.TEXT
        text.textSize = radius * 0.135f
        canvas.drawText("ONE-TAP", cx, cy - radius * 0.66f, text)
        text.color = Palette.TEXT_DIM
        text.textSize = radius * 0.085f
        canvas.drawText("pick a game", cx, cy - radius * 0.50f, text)

        for (i in tiles.indices) {
            drawTile(canvas, i, tiles[i])
        }
    }

    private fun drawTile(canvas: Canvas, index: Int, r: RectF) {
        val game = Games.ALL[index]
        val accent = Palette.accent(game)
        val pressed = index == pressedIndex
        val rad = r.width() * 0.22f

        // Card body.
        fill.color = if (pressed) Palette.BG_SOFT else Color.parseColor("#10151F")
        val inset = if (pressed) r.width() * 0.03f else 0f
        canvas.drawRoundRect(
            r.left + inset, r.top + inset, r.right - inset, r.bottom - inset, rad, rad, fill
        )

        // Neon border.
        stroke.color = accent
        stroke.strokeWidth = r.width() * (if (pressed) 0.05f else 0.035f)
        canvas.drawRoundRect(
            r.left + inset, r.top + inset, r.right - inset, r.bottom - inset, rad, rad, stroke
        )

        // Glyph.
        val gx = r.centerX()
        val gy = r.centerY() - r.height() * 0.08f
        drawGlyph(canvas, game, accent, gx, gy, r.width() * 0.20f)

        // Name.
        text.color = Palette.TEXT
        text.textSize = r.width() * 0.135f
        canvas.drawText(Games.title(game), gx, r.bottom - r.height() * 0.20f, text)

        // Best score.
        val best = Prefs.best(context, game)
        if (best > 0) {
            text.color = Palette.TEXT_DIM
            text.textSize = r.width() * 0.10f
            canvas.drawText("★ $best", gx, r.bottom - r.height() * 0.06f, text)
        }
    }

    /** A tiny iconic glyph per game, drawn with primitives. */
    private fun drawGlyph(canvas: Canvas, game: String, color: Int, x: Float, y: Float, s: Float) {
        glyph.color = color
        when (game) {
            Games.ORBIT -> {
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = s * 0.16f
                canvas.drawCircle(x, y, s, glyph)
                glyph.style = Paint.Style.FILL
                canvas.drawCircle(x + s, y, s * 0.32f, glyph)
                glyph.color = Palette.PURPLE
                canvas.drawCircle(x, y, s * 0.32f, glyph)
            }
            Games.FLAPPY -> {
                glyph.style = Paint.Style.FILL
                canvas.drawCircle(x, y, s * 0.7f, glyph)
                glyph.color = Palette.ORANGE
                canvas.drawCircle(x + s * 0.6f, y, s * 0.25f, glyph)
                glyph.color = Palette.BG
                canvas.drawCircle(x + s * 0.2f, y - s * 0.25f, s * 0.16f, glyph)
            }
            Games.STACK -> {
                glyph.style = Paint.Style.FILL
                val bw = s * 1.6f
                canvas.drawRect(x - bw / 2, y + s * 0.35f, x + bw / 2, y + s * 0.75f, glyph)
                glyph.color = Color.argb(220, Color.red(color), Color.green(color), Color.blue(color))
                canvas.drawRect(x - bw / 2.4f, y - s * 0.1f, x + bw / 2.4f, y + s * 0.30f, glyph)
                canvas.drawRect(x - bw / 3.2f, y - s * 0.55f, x + bw / 3.2f, y - s * 0.15f, glyph)
            }
            Games.REACTION -> {
                glyph.style = Paint.Style.STROKE
                glyph.strokeWidth = s * 0.16f
                canvas.drawCircle(x, y, s, glyph)
                // pointer
                glyph.strokeWidth = s * 0.14f
                glyph.color = Palette.TEXT
                val a = Math.toRadians(-50.0)
                canvas.drawLine(
                    x, y,
                    x + (cos(a) * s).toFloat(), y + (sin(a) * s).toFloat(), glyph
                )
            }
        }
    }
}
