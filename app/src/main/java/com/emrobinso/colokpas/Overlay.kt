package com.emrobinso.colokpas

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max

class OverlayModel(
    val num: String,
    val sub: String,
    val temp: String,
    val label: String,
    val cls: String
)

/**
 * Overlay mini yang melayang di atas aplikasi lain: angka mA besar,
 * suhu lebih kecil di bawahnya. Bisa digeser; tanpa getar sama sekali.
 */
class Overlay(private val ctx: Context) {
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val dm = ctx.resources.displayMetrics
    private val root = LinearLayout(ctx)
    private val tvNum = TextView(ctx)
    private val tvSub = TextView(ctx)
    private val tvTemp = TextView(ctx)
    private val tvDet = TextView(ctx)

    private var lp: WindowManager.LayoutParams? = null
    private var attached = false
    private var detailOpen = false
    private var lastModel: OverlayModel? = null
    private var attachedThrough = false

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var moved = false

    init {
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setPadding(dp(10), dp(8), dp(10), dp(8))
        for (tv in listOf(tvNum, tvSub, tvTemp, tvDet)) {
            tv.setTextColor(Color.WHITE)
            tv.gravity = Gravity.CENTER
            root.addView(
                tv,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        tvNum.setTypeface(Typeface.DEFAULT_BOLD)
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        tvDet.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        tvDet.visibility = View.GONE
        root.setOnTouchListener { _, e -> handleTouch(e) }
    }

    private fun dp(v: Int): Int = (v * dm.density + 0.5f).toInt()

    private fun colorFor(cls: String): Int = when (cls) {
        "good" -> 0xFF1E8E46.toInt()
        "mid" -> 0xFFB87800.toInt()
        "bad" -> 0xFFB3261E.toInt()
        "info" -> 0xFF1F5F8B.toInt()
        else -> 0xFF4D544B.toInt()
    }

    private fun flags(through: Boolean): Int {
        var f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (through) f = f or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return f
    }

    fun update(show: Boolean, m: OverlayModel) {
        if (!show) {
            detach()
            return
        }
        lastModel = m
        val size = Prefs.ovSize
        val numSp = when (size) {
            "kecil" -> 24f
            "besar" -> 52f
            else -> 36f
        }
        val minW = when (size) {
            "kecil" -> dp(64)
            "besar" -> dp(128)
            else -> dp(92)
        }
        tvNum.text = m.num
        tvNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, numSp)
        tvSub.text = m.sub
        tvTemp.text = m.temp
        tvTemp.setTextSize(TypedValue.COMPLEX_UNIT_SP, max(11f, numSp * 0.32f))   // selalu lebih kecil dari angka arus
        val open = detailOpen && !Prefs.ovTouch
        tvDet.text = m.label
        tvDet.visibility = if (open) View.VISIBLE else View.GONE
        root.minimumWidth = minW
        val bg = GradientDrawable()
        bg.cornerRadius = dp(22).toFloat()
        bg.setColor(colorFor(m.cls))
        bg.setStroke(dp(2), 0x59FFFFFF)
        root.background = bg
        root.alpha = Prefs.ovOpacity / 100f

        val through = Prefs.ovTouch
        var params = lp
        if (!attached || params == null) {
            params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags(through),
                PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.TOP or Gravity.START
            lp = params
            place(params)
            try {
                wm.addView(root, params)
                attached = true
                attachedThrough = through
            } catch (e: Exception) {
                attached = false   // izin overlay belum ada
            }
            return
        }
        if (through != attachedThrough) {
            params.flags = flags(through)
            attachedThrough = through
        }
        place(params)
        try {
            wm.updateViewLayout(root, params)
        } catch (e: Exception) {
            // jendela sudah dilepas sistem
        }
    }

    // Posisi awal sesuai pilihan; kalau sudah pernah digeser, pakai posisi terakhir.
    private fun place(p: WindowManager.LayoutParams) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val w = root.measuredWidth
        val h = root.measuredHeight
        val sw = dm.widthPixels
        val sh = dm.heightPixels
        if (Prefs.ovDragged) {
            p.x = Prefs.ovX.coerceIn(0, max(0, sw - w))
            p.y = Prefs.ovY.coerceIn(0, max(0, sh - h))
            return
        }
        val right = Prefs.ovPos.startsWith("kanan")
        val bottom = Prefs.ovPos.endsWith("bawah")
        p.x = if (right) max(0, sw - w - dp(12)) else dp(12)
        p.y = if (bottom) max(0, sh - h - dp(96)) else dp(76)
    }

    private fun handleTouch(e: MotionEvent): Boolean {
        val p = lp ?: return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                startX = p.x
                startY = p.y
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - downX
                val dy = e.rawY - downY
                if (!moved && abs(dx) + abs(dy) > dp(6)) moved = true
                if (moved) {
                    p.x = (startX + dx).toInt().coerceIn(0, max(0, dm.widthPixels - root.width))
                    p.y = (startY + dy).toInt().coerceIn(0, max(0, dm.heightPixels - root.height))
                    try {
                        wm.updateViewLayout(root, p)
                    } catch (ex: Exception) {
                        // abaikan
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (moved) {
                    val nx = p.x
                    val ny = p.y
                    Prefs.update {
                        ovDragged = true
                        ovX = nx
                        ovY = ny
                    }
                } else {
                    detailOpen = !detailOpen
                    val m = lastModel
                    if (m != null) update(true, m)
                }
            }
        }
        return true
    }

    fun detach() {
        if (attached) {
            try {
                wm.removeView(root)
            } catch (e: Exception) {
                // sudah lepas
            }
        }
        attached = false
        lp = null
    }
}
