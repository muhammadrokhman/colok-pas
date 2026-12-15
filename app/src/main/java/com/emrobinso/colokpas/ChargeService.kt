package com.emrobinso.colokpas

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Layanan latar yang mendengar colok/cabut charger dan membaca arus tiap 1 detik.
 * Tidak ada getar di mana pun; umpan balik hanya overlay, notifikasi, dan nada pelan.
 */
class ChargeService : Service() {

    companion object {
        private const val CHANNEL_ID = "colokpas_monitor"
        private const val NOTIF_ID = 1
        private const val CAP_MAH = 4000            // perkiraan baterai Hot 7 Pro
        private const val TONE_REACH = 1
        private const val TONE_STABLE = 2
        private const val TONE_ALARM = 3
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tracker: Tracker
    private lateinit var bm: BatteryManager
    private lateinit var pm: PowerManager
    private lateinit var nm: NotificationManager

    private var wl: PowerManager.WakeLock? = null
    private var overlay: Overlay? = null
    private var running = false
    private var nextSampleT = 0L
    private var screenOff = false
    private var alertMsg = ""

    private val recentUnits = ArrayList<Int>()
    private val recentPos = ArrayList<Int>()
    private val seriesBuf = ArrayList<Pt>()
    private var curMa: Int? = null
    private var pct = 0f
    private var voltMv = 0
    private var tempC = 0f
    private var sessTmax = 0f
    private var fullAlarmed = false

    private var lastNotifTitle = ""
    private var lastNotifText = ""
    private var lastNotifT = 0L

    private fun now(): Long = SystemClock.elapsedRealtime()

    private val hooks = object : TrackerHooks {
        override fun attemptStart(a: Attempt, newSession: Boolean) {
            if (newSession) {
                sessTmax = tempC
                recentUnits.clear()
                alertMsg = ""
            }
        }

        override fun sessionEnd(s: SessionSummary) {
            val startedAt = System.currentTimeMillis() - (now() - s.startT)
            HistoryStore.add(
                HistoryItem(
                    startedAt, s.durMs, s.avgMa.roundToInt(), s.maxMa, s.flaps,
                    sessTmax, s.reason, s.attempts
                )
            )
        }

        override fun unplugCommitted(t: Long) {
            if (screenOff && (Prefs.alarmOnDrop || Prefs.wakeOnDrop)) alertWake("Charger terlepas")
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    tracker.plug(now())
                    ensureLoop()
                    publish(now())
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    tracker.unplug(now())
                    ensureLoop()
                    publish(now())
                }
                Intent.ACTION_BATTERY_CHANGED -> readBattery(i)
                Intent.ACTION_SCREEN_OFF -> {
                    screenOff = true
                    publish(now())
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOff = false
                    alertMsg = ""
                    publish(now())
                }
            }
        }
    }

    private val loop = object : Runnable {
        override fun run() {
            val t = now()
            tracker.tick(t)
            if (t >= nextSampleT) {
                doSample(t)
                nextSampleT = if (t - nextSampleT > 2000L) t + 1000L else nextSampleT + 1000L
            }
            checkScreen(t)
            publish(t)
            if (isActive()) {
                handler.postDelayed(this, 250L)
            } else {
                running = false
                releaseWl()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        HistoryStore.init(this)
        bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        screenOff = !pm.isInteractive
        tracker = Tracker(Prefs.cfg, hooks)

        val ch = NotificationChannel(CHANNEL_ID, "Pemantau charger", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(ch)
        val n = buildNotification("Colok Pas aktif", "Menunggu charger dicolok…")
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }

        val f = IntentFilter()
        f.addAction(Intent.ACTION_POWER_CONNECTED)
        f.addAction(Intent.ACTION_POWER_DISCONNECTED)
        f.addAction(Intent.ACTION_SCREEN_ON)
        f.addAction(Intent.ACTION_SCREEN_OFF)
        registerReceiver(receiver, f)
        val sticky = registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky != null) {
            readBattery(sticky)
            if (sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0) tracker.plug(now())
        }
        Monitor.serviceRunning = true
        ensureLoop()
        publish(now())
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(receiver)
        } catch (e: Exception) {
            // sudah lepas
        }
        overlay?.detach()
        releaseWl()
        Monitor.serviceRunning = false
        super.onDestroy()
    }

    // ---------- siklus pemantauan ----------

    private fun isActive(): Boolean =
        tracker.session != null || tracker.pendingUnplugT != null

    private fun ensureLoop() {
        if (!isActive() || running) return
        running = true
        acquireWl()
        nextSampleT = now() + 1000L
        handler.post(loop)
    }

    private fun acquireWl() {
        if (wl != null) return
        val w = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "colokpas:monitor")
        w.setReferenceCounted(false)
        w.acquire(6 * 60 * 60 * 1000L)
        wl = w
    }

    private fun releaseWl() {
        val w = wl
        if (w != null && w.isHeld) w.release()
        wl = null
    }

    private fun readBattery(i: Intent) {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level >= 0 && scale > 0) pct = level * 100f / scale
        voltMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f

        // alarm sekali saat penuh; siap lagi setelah dilepas dan turun di bawah 100%
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (plugged && pct >= 100f && !fullAlarmed) {
            fullAlarmed = true
            tone(TONE_ALARM)
        } else if (!plugged && pct < 100f) {
            fullAlarmed = false
        }
    }

    private fun doSample(t: Long) {
        val charging = tracker.plugged && tracker.pendingUnplugT == null && tracker.session != null
        var mA: Int? = null
        if (charging) {
            val raw = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val supported = raw != Int.MIN_VALUE
            val unit = if (supported) toMilliamp(raw.toLong()) else 0
            recentUnits.add(unit)
            if (recentUnits.size > 8) recentUnits.removeAt(0)
            val inv = pickInvert(Prefs.cfg.signMode, recentUnits)
            val v = if (inv) -unit else unit
            mA = v
            val out = tracker.sample(t, v)
            if (out != null) {
                if (out.dropped && screenOff && (Prefs.alarmOnDrop || Prefs.wakeOnDrop)) alertWake("Arus turun")
                if (out.reached) tone(TONE_REACH)
                if (out.stableNow) tone(TONE_STABLE)
            }
            recentPos.add(max(v, 0))
            if (recentPos.size > 10) recentPos.removeAt(0)
            if (tempC > sessTmax) sessTmax = tempC
            if (pct >= 100f && tracker.session != null) tracker.endSession("penuh", t)
        } else {
            recentUnits.clear()
            recentPos.clear()
        }
        curMa = mA
        seriesBuf.add(Pt(t, mA))
        while (seriesBuf.isNotEmpty() && seriesBuf[0].t < t - 60_000L) seriesBuf.removeAt(0)
        Monitor.series = ArrayList(seriesBuf)
    }

    private fun checkScreen(t: Long) {
        if (screenOff || !tracker.screenOffDue(t)) return
        tracker.markScreenOff()
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val comp = ComponentName(this, AdminReceiver::class.java)
        if (dpm.isAdminActive(comp)) {
            try {
                dpm.lockNow()
            } catch (e: Exception) {
                // izin admin dicabut di tengah jalan
            }
        }
    }

    // ---------- peringatan (tanpa getar) ----------

    private fun alertWake(why: String) {
        if (Prefs.alarmOnDrop) tone(TONE_ALARM)
        if (Prefs.wakeOnDrop) {
            @Suppress("DEPRECATION")
            val w = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "colokpas:wake"
            )
            w.acquire(3000L)
        } else {
            alertMsg = "⚠ $why — nada berbunyi, layar tetap mati"
        }
    }

    private fun tone(kind: Int) {
        if (kind != TONE_ALARM && !Prefs.sound) return
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, if (kind == TONE_ALARM) 90 else 50)
            when (kind) {
                TONE_REACH -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                TONE_STABLE -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 350)
                else -> tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
            }
            handler.postDelayed({ tg.release() }, 1500L)
        } catch (e: Exception) {
            // nada tidak tersedia
        }
    }

    // ---------- keadaan untuk UI, overlay, notifikasi ----------

    private fun publish(t: Long) {
        val cfg = Prefs.cfg
        val key = tracker.statusOf(curMa ?: 0, t)
        val s = tracker.session
        Monitor.status = key
        Monitor.curMa = curMa
        Monitor.pct = pct
        Monitor.voltMv = voltMv
        Monitor.tempC = tempC
        Monitor.plugged = tracker.plugged
        val avg = if (recentPos.isEmpty()) 0.0 else recentPos.sum().toDouble() / recentPos.size
        Monitor.etaMin = if (tracker.plugged) etaMinutes(pct, CAP_MAH, avg) else null

        var best: Double? = null
        if (s == null) {
            Monitor.hasSession = false
            Monitor.attempts = emptyList()
            Monitor.flaps = 0
            Monitor.graceRemainingMs = null
            Monitor.sessionStartLabel = ""
        } else {
            val fin = s.attempts.filter { it.grade != null && it !== s.cur }
            var bestN = -1
            if (fin.size >= 2) {
                var top = fin[0]
                for (a in fin) if (a.avg > top.avg) top = a
                bestN = top.n
                best = top.avg
            } else if (fin.size == 1) {
                best = fin[0].avg
            }
            Monitor.attempts = s.attempts.map { x ->
                val isNow = x === s.cur
                val avgX: Double? = if (isNow) {
                    if (x.cnt > 0) x.sum / x.cnt else null
                } else {
                    if (x.grade == null) null else x.avg
                }
                val g: String? = if (isNow) avgX?.let { gradeOf(it, cfg.threshold) } else x.grade
                AttemptView(x.n, avgX, g, isNow, x.n == bestN)
            }
            Monitor.hasSession = true
            Monitor.flaps = s.flaps
            val lu = tracker.lastUnplugT
            Monitor.graceRemainingMs =
                if (!tracker.plugged && lu != null) max(0L, cfg.graceMs - (t - lu)) else null
            val wall = System.currentTimeMillis() - (t - s.startT)
            Monitor.sessionStartLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(wall))
        }

        updateOverlay(t, key)
        updateNotification(t, key, best)
    }

    private fun updateOverlay(t: Long, key: String) {
        val allowed = Prefs.overlayOn && Settings.canDrawOverlays(this) && !screenOff && tracker.overlayVisible(t)
        if (!allowed) {
            overlay?.detach()
            return
        }
        var ov = overlay
        if (ov == null) {
            ov = Overlay(this)
            overlay = ov
        }
        val meta = statusMeta(key)
        val s = tracker.session
        val tempText = String.format(Locale.US, "%.1f°C", tempC) + (if (tempC >= 40f) " ⚠" else "")
        ov.update(
            true,
            OverlayModel(
                num = curMa?.toString() ?: "—",
                sub = "mA" + (if (s != null) " · #" + s.attempts.size else ""),
                temp = tempText,
                label = meta.label,
                cls = meta.cls
            )
        )
    }

    private fun updateNotification(t: Long, key: String, best: Double?) {
        val meta = statusMeta(key)
        val s = tracker.session
        val title = if (curMa == null) "Colok Pas aktif" else "$curMa mA — " + meta.label.replace(" — jangan disentuh lagi", "")
        var text = if (s == null) "Menunggu charger dicolok…" else
            "Percobaan #" + s.attempts.size +
                (if (best != null) " · terbaik " + best.roundToInt() + " mA" else "") +
                " · goyang " + s.flaps + "× · " + String.format(Locale.US, "%.1f°C", tempC)
        if (alertMsg.isNotEmpty()) text = alertMsg
        if (title == lastNotifTitle && text == lastNotifText) return
        if (t - lastNotifT < 1000L && lastNotifT != 0L) return
        lastNotifTitle = title
        lastNotifText = text
        lastNotifT = t
        nm.notify(NOTIF_ID, buildNotification(title, text))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bolt)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }
}
