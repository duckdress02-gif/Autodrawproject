package com.example.autodraw

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class AreaView(c: Context) : View(c) {
    val rect = RectF()
    private val d = resources.displayMetrics.density
    private val fill = Paint().apply { color = 0x3300AAFF }
    private val line = Paint().apply { color = 0xFF00AAFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 3 * d }
    private val handle = Paint().apply { color = 0xFFFF5500.toInt() }
    private val txt = Paint().apply { color = Color.WHITE; textSize = 14 * d; setShadowLayer(4f, 0f, 0f, Color.BLACK) }
    private var mode = 0
    private var lx = 0f
    private var ly = 0f

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        if (rect.isEmpty) rect.set(w * 0.2f, h * 0.3f, w * 0.8f, h * 0.6f)
    }

    override fun onDraw(cv: Canvas) {
        cv.drawRect(rect, fill); cv.drawRect(rect, line)
        cv.drawCircle(rect.right, rect.bottom, 18 * d, handle)
        cv.drawText("Area drag/resize korun, tarpor Draw", rect.left + 8 * d, rect.top + 20 * d, txt)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lx = e.x; ly = e.y
                mode = when {
                    Math.hypot((e.x - rect.right).toDouble(), (e.y - rect.bottom).toDouble()) < 40 * d -> 2
                    rect.contains(e.x, e.y) -> 1
                    else -> 0
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - lx; val dy = e.y - ly; lx = e.x; ly = e.y
                if (mode == 1) rect.offset(dx, dy)
                else if (mode == 2) {
                    rect.right = (rect.right + dx).coerceAtLeast(rect.left + 80 * d)
                    rect.bottom = (rect.bottom + dy).coerceAtLeast(rect.top + 80 * d)
                }
                invalidate()
            }
        }
        return true
    }
}
