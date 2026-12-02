package com.emrobinso.colokpas

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Logika murni (tanpa Android) — port 1:1 dari pratinjau HTML yang sudah dites.
 * Waktu (t) memakai milidetik monotonik (SystemClock.elapsedRealtime di service).
 */

class LogicConfig {
    var threshold: Int = 700
    var graceMs: Long = 60_000L
    var debounceMs: Long = 1_500L
    var settleMs: Long = 3_000L
    var stableSec: Int = 5
    var signMode: String = "auto"            // auto | normal | invert
    var hideAfterStableMs: Long = 10_000L
    var screenOffOnStable: Boolean = true
    var screenOffAfterStableMs: Long = 5_000L
}

class Attempt(val n: Int, val startT: Long) {
    var endT: Long? = null
    var sum: Double = 0.0
    var cnt: Int = 0
    var max: Int = 0
    var zeroRun: Int = 0
    var stableCount: Int = 0
    var stableSinceT: Long? = null
    var screenOffDone: Boolean = false
    var reached: Boolean = false
    var stable: Boolean = false
    var avg: Double = 0.0
    var grade: String? = null
}

class Session(val startT: Long) {
    var endT: Long? = null
    val attempts: ArrayList<Attempt> = ArrayList()
    var cur: Attempt? = null
    var flaps: Int = 0
}

class AttemptSummary(
    val n: Int,
    val avg: Int,
    val max: Int,
    val grade: String?,
    val durMs: Long,
    val stable: Boolean
)

class SessionSummary(
    val startT: Long,
    val endT: Long,
    val durMs: Long,
    val flaps: Int,
    val reason: String,
    val avgMa: Double,
    val maxMa: Int,
    val attempts: List<AttemptSummary>
)

class SampleOut {
    var settling: Boolean = false
    var reached: Boolean = false
    var stableNow: Boolean = false
    var bad: Boolean = false
    var dropped: Boolean = false
}

interface TrackerHooks {
    fun attemptStart(a: Attempt, newSession: Boolean) {}
    fun attemptEnd(a: Attempt) {}
    fun sessionEnd(s: SessionSummary) {}
    fun unplugCommitted(t: Long) {}
}

// Satuan CURRENT_NOW beda tiap vendor: µA (mis. 912000) atau mA (mis. 912).
// Nilai |x| >= 10000 dianggap µA.
fun toMilliamp(raw: Long): Int {
    val v = if (abs(raw) >= 10_000L) raw / 1000.0 else raw.toDouble()
    return Math.floor(v + 0.5).toInt()
}

// Mode tanda: normal | invert | auto (auto: mayoritas arus besar negatif => balik)
fun pickInvert(mode: String, recent: List<Int>): Boolean {
    if (mode == "normal") return false
    if (mode == "invert") return true
    val big = recent.filter { abs(it) >= 50 }
    if (big.size < 3) return false
    return big.count { it < 0 } > big.size / 2.0
}

fun gradeOf(avg: Double, thr: Int): String {
    return if (avg >= thr) "bagus" else if (avg >= thr * 0.6) "sedang" else "buruk"
}

fun etaMinutes(pct: Float, capMah: Int, avgMa: Double): Int? {
    if (!(avgMa >= 50.0)) return null
    return ((100.0 - pct) / 100.0 * capMah / avgMa * 60.0 * 1.15).roundToInt()
}

class Tracker(val cfg: LogicConfig, var hooks: TrackerHooks? = null) {
    var session: Session? = null
    var plugged: Boolean = false
    var pendingUnplugT: Long? = null
    var lastUnplugT: Long? = null
    val finished: ArrayList<SessionSummary> = ArrayList()

    // Colok: kalau baru saja dicabut (< debounce) => kontak goyang, BUKAN percobaan baru.
    fun plug(t: Long): String {
        val pend = pendingUnplugT
        if (pend != null) {
            if (t - pend < cfg.debounceMs) {
                pendingUnplugT = null
                val s0 = session
                if (s0 != null) s0.flaps = s0.flaps + 1
                return "flap"
            }
            commitUnplug()
        }
        if (plugged) return "noop"
        val lu = lastUnplugT
        if (session != null && lu != null && t - lu >= cfg.graceMs) {
            endSession("grace", lu)
        }
        var fresh = false
        var s = session
        if (s == null) {
            s = Session(t)
            session = s
            fresh = true
        }
        plugged = true
        val a = Attempt(s.attempts.size + 1, t)
        s.attempts.add(a)
        s.cur = a
        hooks?.attemptStart(a, fresh)
        return if (fresh) "session" else "attempt"
    }

    // Cabut baru "tertunda"; baru sah setelah debounce lewat tanpa colok lagi.
    fun unplug(t: Long): String {
        if (!plugged || pendingUnplugT != null) return "noop"
        pendingUnplugT = t
        return "pending"
    }

    private fun finalizeAttempt(a: Attempt, t: Long) {
        a.endT = t
        if (a.cnt > 0) {
            a.avg = a.sum / a.cnt
            a.grade = gradeOf(a.avg, cfg.threshold)
        } else {
            a.avg = 0.0
            a.grade = null          // terlalu singkat, tidak dinilai
        }
    }

    private fun commitUnplug() {
        val t = pendingUnplugT ?: return
        val s = session
        val c = s?.cur
        if (s != null && c != null) {
            finalizeAttempt(c, t)
            s.cur = null
            hooks?.attemptEnd(c)
        }
        plugged = false
        pendingUnplugT = null
        lastUnplugT = t
        hooks?.unplugCommitted(t)
    }

    fun tick(t: Long) {
        val pend = pendingUnplugT
        if (pend != null && t - pend >= cfg.debounceMs) commitUnplug()
        val lu = lastUnplugT
        if (!plugged && session != null && lu != null && t - lu >= cfg.graceMs) {
            endSession("grace", lu)
        }
    }

    fun endSession(reason: String, t: Long): SessionSummary? {
        val s = session ?: return null
        val c = s.cur
        if (c != null) {
            finalizeAttempt(c, t)
            hooks?.attemptEnd(c)
            s.cur = null
        }
        s.endT = t
        var sum = 0.0
        var cnt = 0
        var mx = 0
        for (a in s.attempts) {
            sum += a.sum
            cnt += a.cnt
            if (a.max > mx) mx = a.max
        }
        val summary = SessionSummary(
            startT = s.startT,
            endT = t,
            durMs = t - s.startT,
            flaps = s.flaps,
            reason = reason,
            avgMa = if (cnt > 0) sum / cnt else 0.0,
            maxMa = mx,
            attempts = s.attempts.map {
                AttemptSummary(it.n, it.avg.roundToInt(), it.max, it.grade, (it.endT ?: t) - it.startT, it.stable)
            }
        )
        finished.add(summary)
        session = null
        hooks?.sessionEnd(summary)
        return summary
    }

    // Satu sampel arus per detik. Arus awal (settleMs) diabaikan karena masih naik.
    fun sample(t: Long, mA: Int): SampleOut? {
        val s = session ?: return null
        val a = s.cur ?: return null
        if (!plugged || pendingUnplugT != null) return null
        val out = SampleOut()
        if (t - a.startT < cfg.settleMs) {
            out.settling = true
            return out
        }
        a.cnt += 1
        a.sum += max(mA, 0).toDouble()
        if (mA > a.max) a.max = mA
        if (mA <= 0) a.zeroRun += 1 else a.zeroRun = 0
        out.bad = a.zeroRun >= 2
        val wasStable = a.stableCount >= cfg.stableSec
        if (mA >= cfg.threshold) {
            if (!a.reached) {
                a.reached = true
                out.reached = true
            }
            a.stableCount += 1
        } else {
            a.stableCount = 0
        }
        if (a.stableCount >= cfg.stableSec) {
            if (a.stableSinceT == null) a.stableSinceT = t
        } else {
            a.stableSinceT = null
        }
        out.dropped = wasStable && mA < cfg.threshold      // sempat stabil lalu arus turun
        if (a.stableCount < cfg.stableSec) a.screenOffDone = false
        if (a.stableCount >= cfg.stableSec && !a.stable) {
            a.stable = true
            out.stableNow = true
        }
        return out
    }

    fun statusOf(mA: Int, t: Long): String {
        if (!plugged) return if (session != null) "menunggu" else "putus"
        if (pendingUnplugT != null) return "goyang"
        val s = session ?: return "selesai"
        val a = s.cur ?: return "selesai"
        if (t - a.startT < cfg.settleMs) return "menyesuaikan"
        if (a.stableCount >= cfg.stableSec) return "stabil"
        if (mA <= 0 || a.zeroRun >= 2) return "kontak"
        if (mA >= cfg.threshold) return "bagus"
        if (mA >= cfg.threshold * 0.6) return "sedang"
        return "rendah"
    }

    // Layar dimatikan screenOffAfterStableMs setelah stabil, sekali per rangkaian stabil
    // (dinyalakan manual => tidak dimatikan lagi sampai arus sempat turun).
    fun screenOffDue(t: Long): Boolean {
        val a = session?.cur ?: return false
        if (!plugged || pendingUnplugT != null || !cfg.screenOffOnStable) return false
        val since = a.stableSinceT ?: return false
        return !a.screenOffDone && t - since >= cfg.screenOffAfterStableMs
    }

    fun markScreenOff() {
        session?.cur?.screenOffDone = true
    }

    // Overlay: muncul selama sesi aktif (termasuk menunggu colok ulang);
    // disembunyikan hideAfterStableMs setelah stabil, muncul lagi bila arus turun.
    fun overlayVisible(t: Long): Boolean {
        val s = session ?: return false
        val a = s.cur
        val since = a?.stableSinceT
        if (since != null && cfg.hideAfterStableMs > 0 && t - since >= cfg.hideAfterStableMs) return false
        return true
    }
}

// Pemetaan status -> (label, kelas warna)
class StatusMeta(val label: String, val cls: String)

fun statusMeta(key: String): StatusMeta = when (key) {
    "putus" -> StatusMeta("Charger tidak terpasang", "off")
    "menunggu" -> StatusMeta("Menunggu colok ulang…", "info")
    "goyang" -> StatusMeta("Kontak goyang…", "mid")
    "menyesuaikan" -> StatusMeta("Menyesuaikan arus…", "info")
    "kontak" -> StatusMeta("Kontak buruk — arus 0 / minus", "bad")
    "rendah" -> StatusMeta("Arus rendah", "bad")
    "sedang" -> StatusMeta("Arus sedang", "mid")
    "bagus" -> StatusMeta("Arus bagus", "good")
    "stabil" -> StatusMeta("STABIL — jangan disentuh lagi", "good")
    else -> StatusMeta("Sesi selesai (baterai penuh)", "off")
}
