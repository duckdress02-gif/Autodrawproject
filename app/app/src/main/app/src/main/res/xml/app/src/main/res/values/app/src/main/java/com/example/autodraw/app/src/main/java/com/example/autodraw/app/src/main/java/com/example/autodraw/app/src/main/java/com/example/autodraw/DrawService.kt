package com.example.autodraw

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class DrawService : AccessibilityService() {
    companion object {
        var instance: DrawService? = null
        var bitmap: Bitmap? = null
    }

    private lateinit var wm: WindowManager
    private var floating: LinearLayout? = null
    private var floatLp: WindowManager.LayoutParams? = null
    private var menu: LinearLayout? = null
    private var areaView: AreaView? = null
    private lateinit var touchBtn: TextView
    private var touchMode = true
    private val d by lazy { resources.displayMetrics.density }

    override fun onServiceConnected() { instance = this; wm = getSystemService(WINDOW_SERVICE) as WindowManager }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { hideAll(); instance = null; super.onDestroy() }

    fun isShowing() = floating != null

    private fun params(w: Int, h: Int, extra: Int = 0) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or extra, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private fun item(t: String, onClick: () -> Unit) = TextView(this).apply {
        text = t; setTextColor(Color.WHITE); textSize = 15f
        setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt())
        background = GradientDrawable().apply { setColor(0xDD222222.toInt()); cornerRadius = 12 * d }
        (LinearLayout.LayoutParams(-2, -2)).also { it.topMargin = (4 * d).toInt(); layoutParams = it }
        setOnClickListener { onClick() }
    }

    fun showFloating() {
        if (floating != null) return
        val icon = TextView(this).apply {
            text = "✏"; textSize = 24f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xEE0088FF.toInt()) }
            layoutParams = LinearLayout.LayoutParams((52 * d).toInt(), (52 * d).toInt())
        }
        touchBtn = item("✋ Touch mode: ON") { toggleTouch() }
        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            addView(item("🖼 Photo") { menu?.visibility = View.GONE; pickPhoto() })
            addView(item("✔ Draw") { menu?.visibility = View.GONE; startDraw() })
            addView(touchBtn)
            addView(item("✖ Close") { hideAll() })
        }
        floating = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(icon); addView(menu) }
        floatLp = params(-2, -2).apply { x = (20 * d).toInt(); y = (200 * d).toInt() }
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        icon.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = floatLp!!.x; oy = floatLp!!.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (Math.abs(dx) > 10 * d || Math.abs(dy) > 10 * d) moved = true
                    if (moved) { floatLp!!.x = ox + dx.toInt(); floatLp!!.y = oy + dy.toInt(); wm.updateViewLayout(floating, floatLp) }
                }
                MotionEvent.ACTION_UP -> if (!moved) menu!!.visibility = if (menu!!.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            true
        }
        wm.addView(floating, floatLp)
        touchMode = true
    }

    fun hideAll() {
        removeArea()
        floating?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        floating = null
    }

    private fun pickPhoto() {
        startActivity(Intent(this, PickerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun onImagePicked() { Handler(Looper.getMainLooper()).post { setTouchMode(false) } }

    private fun toggleTouch() {
        if (touchMode) {
            if (bitmap == null) { toast("Age Photo select korun"); return }
            setTouchMode(false)
        } else setTouchMode(true)
    }

    private fun setTouchMode(on: Boolean) {
        touchMode = on
        touchBtn.text = if (on) "✋ Touch mode: ON" else "✋ Touch mode: OFF"
        if (on) removeArea() else { showArea(); toast("Area select korun, tarpor Draw chapun") }
    }

    private fun showArea() {
        if (areaView != null) return
        areaView = AreaView(this)
        wm.addView(areaView, params(-1, -1, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS))
        floating?.let { wm.removeView(it); wm.addView(it, floatLp) }
    }

    private fun removeArea() {
        areaView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        areaView = null
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun dark(p: Int) = Color.alpha(p) > 128 && (Color.red(p) * 3 + Color.green(p) * 6 + Color.blue(p)) / 10 < 140

    private fun startDraw() {
        val bmp = bitmap ?: return toast("Age Photo select korun")
        val av = areaView ?: return toast("Touch mode OFF kore area select korun")
        val r = RectF(av.rect)
        val loc = IntArray(2); av.getLocationOnScreen(loc)
        val scale = Math.min(r.width() / bmp.width, r.height() / bmp.height)
        val sw = (bmp.width * scale).toInt().coerceAtLeast(1)
        val sh = (bmp.height * scale).toInt().coerceAtLeast(1)
        val img = Bitmap.createScaledBitmap(bmp, sw, sh, true)
        val ox = loc[0] + r.left + (r.width() - sw) / 2
        val oy = loc[1] + r.top + (r.height() - sh) / 2
        val step = Math.max(4, sh / 120)
        val strokes = ArrayList<Path>()
        var y = 0
        while (y < sh) {
            var x = 0
            while (x < sw) {
                if (dark(img.getPixel(x, y))) {
                    val s = x
                    while (x < sw && dark(img.getPixel(x, y))) x++
                    strokes.add(Path().apply { moveTo(ox + s, oy + y); lineTo(ox + x + 1, oy + y) })
                } else x++
            }
            y += step
        }
        setTouchMode(true)
        menu?.visibility = View.GONE
        if (strokes.isEmpty()) return toast("Draw korar moto dark part nai")
        toast("Drawing shuru...")
        Handler(Looper.getMainLooper()).postDelayed({ dispatchBatch(strokes, 0) }, 300)
    }

    private fun dispatchBatch(list: List<Path>, i: Int) {
        if (i >= list.size) return
        val n = Math.min(GestureDescription.getMaxStrokeCount(), list.size - i)
        val b = GestureDescription.Builder()
        for (k in i until i + n) b.addStroke(GestureDescription.StrokeDescription(list[k], 0, 60))
        val next = { dispatchBatch(list, i + n) }
        dispatchGesture(b.build(), object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) { next() }
            override fun onCancelled(g: GestureDescription?) { next() }
        }, null)
    }
}
