package com.emrobinso.colokpas

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Setelan aplikasi. Semua tersimpan lokal di HP (SharedPreferences). */
object Prefs {
    private var sp: SharedPreferences? = null

    val cfg = LogicConfig()

    // naik tiap ada perubahan supaya Compose menggambar ulang
    var rev by mutableIntStateOf(0)

    var sound: Boolean = true
    var overlayOn: Boolean = true
    var ovSize: String = "sedang"            // kecil | sedang | besar
    var ovPos: String = "kanan-atas"         // kanan-atas | kiri-atas | kanan-bawah | kiri-bawah
    var ovTouch: Boolean = false             // tembus sentuh
    var ovOpacity: Int = 90
    var ovDragged: Boolean = false
    var ovX: Int = 0
    var ovY: Int = 0
    var alarmOnDrop: Boolean = true
    var wakeOnDrop: Boolean = false          // layar hanya menyala lewat tombol fisik
    var serviceEnabled: Boolean = true
    var onboarded: Boolean = false

    fun init(ctx: Context) {
        if (sp != null) return
        sp = ctx.applicationContext.getSharedPreferences("colokpas", Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        val p = sp ?: return
        cfg.threshold = p.getInt("threshold", 700)
        cfg.graceMs = p.getLong("graceMs", 60_000L)
        cfg.debounceMs = p.getLong("debounceMs", 1_500L)
        cfg.settleMs = p.getLong("settleMs", 3_000L)
        cfg.stableSec = p.getInt("stableSec", 5)
        cfg.signMode = p.getString("signMode", "auto") ?: "auto"
        cfg.hideAfterStableMs = p.getLong("hideAfterStableMs", 10_000L)
        cfg.screenOffOnStable = p.getBoolean("screenOffOnStable", true)
        cfg.screenOffAfterStableMs = p.getLong("screenOffAfterStableMs", 5_000L)
        sound = p.getBoolean("sound", true)
        overlayOn = p.getBoolean("overlayOn", true)
        ovSize = p.getString("ovSize", "sedang") ?: "sedang"
        ovPos = p.getString("ovPos", "kanan-atas") ?: "kanan-atas"
        ovTouch = p.getBoolean("ovTouch", false)
        ovOpacity = p.getInt("ovOpacity", 90)
        ovDragged = p.getBoolean("ovDragged", false)
        ovX = p.getInt("ovX", 0)
        ovY = p.getInt("ovY", 0)
        alarmOnDrop = p.getBoolean("alarmOnDrop", true)
        wakeOnDrop = p.getBoolean("wakeOnDrop", false)
        serviceEnabled = p.getBoolean("serviceEnabled", true)
        onboarded = p.getBoolean("onboarded", false)
    }

    private fun save() {
        val p = sp ?: return
        p.edit()
            .putInt("threshold", cfg.threshold)
            .putLong("graceMs", cfg.graceMs)
            .putLong("debounceMs", cfg.debounceMs)
            .putLong("settleMs", cfg.settleMs)
            .putInt("stableSec", cfg.stableSec)
            .putString("signMode", cfg.signMode)
            .putLong("hideAfterStableMs", cfg.hideAfterStableMs)
            .putBoolean("screenOffOnStable", cfg.screenOffOnStable)
            .putLong("screenOffAfterStableMs", cfg.screenOffAfterStableMs)
            .putBoolean("sound", sound)
            .putBoolean("overlayOn", overlayOn)
            .putString("ovSize", ovSize)
            .putString("ovPos", ovPos)
            .putBoolean("ovTouch", ovTouch)
            .putInt("ovOpacity", ovOpacity)
            .putBoolean("ovDragged", ovDragged)
            .putInt("ovX", ovX)
            .putInt("ovY", ovY)
            .putBoolean("alarmOnDrop", alarmOnDrop)
            .putBoolean("wakeOnDrop", wakeOnDrop)
            .putBoolean("serviceEnabled", serviceEnabled)
            .putBoolean("onboarded", onboarded)
            .apply()
    }

    /** Ubah setelan lalu simpan dan beri tahu UI. */
    fun update(block: Prefs.() -> Unit) {
        this.block()
        save()
        rev += 1
    }
}
