package com.minimacro.app
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*

class MacroService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var bar: View? = null
    private var overlay: View? = null
    private var steps = mutableListOf<MacroStep>()
    private var lastTime = 0L
    private var isRec = false
    private var isPlay = false

    override fun onServiceConnected() {
        steps = MacroStore.load(this)
        if (Settings.canDrawOverlays(this)) showBar()
    }
    private fun showBar() {
        if (bar != null) return
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val box = LinearLayout(this).apply { setBackgroundColor(Color.parseColor("#0F172A")) }
        val rec = Button(this).apply { text = "REC"; setOnClickListener { toggleRec(this) } }
        val play = Button(this).apply { text = "PLAY"; setOnClickListener { play() } }
        val stop = Button(this).apply { text = "STOP"; setOnClickListener { stop() } }
        box.addView(rec); box.addView(play); box.addView(stop)
        val p = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 220 }
        bar = box; wm?.addView(bar, p)
    }
    private fun toggleRec(btn: Button) {
        if (!isRec) {
            stop(); steps.clear(); lastTime = 0L; isRec = true; btn.text = "SAVE"
            val v = View(this).apply { setBackgroundColor(Color.parseColor("#220284C7")) }
            v.setOnTouchListener { _, e ->
                if (e.action == MotionEvent.ACTION_DOWN) {
                    val now = System.currentTimeMillis()
                    val d = if (lastTime == 0L) 300L else (now - lastTime).coerceAtLeast(120L)
                    lastTime = now; steps.add(MacroStep(e.rawX, e.rawY, d))
                }
                true
            }
            overlay = v
            wm?.addView(overlay, WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT))
        } else {
            isRec = false; btn.text = "REC"; removeOverlay(); MacroStore.save(this, steps)
        }
    }
    private fun removeOverlay() { overlay?.let { wm?.removeView(it) }; overlay = null }
    private fun play() {
        if (steps.isEmpty()) return
        removeOverlay(); isRec = false; isPlay = true; runStep(0)
    }
    private fun runStep(i: Int) {
        if (!isPlay || i >= steps.size) { isPlay = false; return }
        val s = steps[i]
        val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(Path().apply { moveTo(s.x, s.y) }, 0L, 60L)).build()
        dispatchGesture(g, object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) { handler.postDelayed({ runStep(i + 1) }, s.delayMs) }
        }, null)
    }
    private fun stop() { isRec = false; isPlay = false; handler.removeCallbacksAndMessages(null); removeOverlay() }
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int { if (Settings.canDrawOverlays(this)) showBar(); return START_STICKY }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
