package com.emrobinso.colokpas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt

private const val YMIN = -60f
private const val YMAX = 1200f

@Composable
fun PantauScreen(onFull: () -> Unit) {
    val rev = Prefs.rev            // dibaca supaya ikut menggambar ulang saat setelan berubah
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        HeroCard(onFull)
        ChartCard(rev)
        SessionCard()
        ServiceCard()
    }
}

@Composable
private fun HeroCard(onFull: () -> Unit) {
    val p = LocalPal.current
    val meta = statusMeta(Monitor.status)
    val ma = Monitor.curMa
    Column(
        Modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(clsBg(meta.cls, p))
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                T(meta.label, 14, bold = true, color = clsFg(meta.cls, p))
            }
            PButton("Layar penuh", filled = false, onClick = onFull)
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 8.dp)) {
            T(if (ma == null) "—" else ma.toString(), 84, bold = true)
            T(" mA", 22, color = p.muted, modifier = Modifier.padding(bottom = 12.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatBox(Monitor.pct.toInt().toString() + "%", "Baterai", Modifier.weight(1f))
            StatBox(String.format(Locale.US, "%.2f V", Monitor.voltMv / 1000f), "Voltase", Modifier.weight(1f))
            StatBox(String.format(Locale.US, "%.1f°C", Monitor.tempC), "Suhu", Modifier.weight(1f))
            val eta = Monitor.etaMin
            val etaText = if (eta == null) "—" else if (eta >= 60) (eta / 60).toString() + "j " + (eta % 60) + "m" else "$eta mnt"
            StatBox(etaText, "Penuh", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier) {
    val p = LocalPal.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.surface.copy(alpha = 0.55f))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        T(value, 14, bold = true, align = TextAlign.Center)
        T(label, 11, color = p.muted, align = TextAlign.Center)
    }
}

@Composable
private fun ChartCard(rev: Int) {
    val p = LocalPal.current
    val density = LocalDensity.current
    val cfg = Prefs.cfg
    val series = Monitor.series
    val hPx = with(density) { 150.dp.toPx() }
    val padPx = with(density) { 10.dp.toPx() }
    val x0Px = with(density) { 48.dp.toPx() }
    val thrState = rememberUpdatedState(cfg.threshold)
    var dragY by remember { mutableFloatStateOf(0f) }

    fun yOf(v: Float): Float {
        val c = v.coerceIn(YMIN, YMAX)
        return padPx + (1f - (c - YMIN) / (YMAX - YMIN)) * (hPx - 2f * padPx)
    }

    CardBox {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            T("Arus 60 detik terakhir", 15, bold = true)
            T("ambang " + cfg.threshold + " mA", 12, color = p.muted)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val right = size.width - 6.dp.toPx()
                // garis kisi 0 / 500 / 1000
                for (g in listOf(0f, 500f, 1000f)) {
                    val y = yOf(g)
                    drawLine(p.line, Offset(x0Px, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                }
                val lastT = if (series.isEmpty()) 0L else series[series.size - 1].t
                val path = Path()
                var open = false
                var lastPt: Offset? = null
                for (pt in series) {
                    val v = pt.v
                    if (v == null) {
                        open = false
                        continue
                    }
                    val x = x0Px + (pt.t - (lastT - 60_000L)).toFloat() / 60_000f * (right - x0Px)
                    val y = yOf(v.toFloat())
                    if (!open) {
                        path.moveTo(x, y)
                        open = true
                    } else {
                        path.lineTo(x, y)
                    }
                    lastPt = Offset(x, y)
                }
                drawPath(
                    path, p.primary,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val lp = lastPt
                if (lp != null) drawCircle(p.primary, 4.dp.toPx(), lp)
                // ambang (garis putus)
                val ty = yOf(cfg.threshold.toFloat())
                drawLine(
                    p.good, Offset(x0Px, ty), Offset(right, ty),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            }
            // pil ambang yang bisa digeser naik-turun
            Box(
                Modifier
                    .offset { IntOffset(0, (yOf(cfg.threshold.toFloat()) - 24.dp.toPx()).roundToInt()) }
                    .size(width = 48.dp, height = 48.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { dragY = yOf(thrState.value.toFloat()) },
                            onVerticalDrag = { change, amount ->
                                change.consume()
                                dragY += amount
                                val v = YMIN + (1f - (dragY - padPx) / (hPx - 2f * padPx)) * (YMAX - YMIN)
                                val snapped = ((v / 50f).roundToInt() * 50).coerceIn(400, 1000)
                                if (snapped != Prefs.cfg.threshold) Prefs.update { cfg.threshold = snapped }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.primary)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    T(cfg.threshold.toString(), 12, bold = true, color = p.onPrimary)
                }
            }
        }
        T(
            "Geser pil di kiri grafik untuk mengubah ambang “bagus”. Garis terputus = charger terlepas.",
            12, color = p.muted, modifier = Modifier.padding(top = 6.dp)
        )
        if (rev < 0) T("", 1)   // hanya agar rev terbaca
    }
}

@Composable
private fun SessionCard() {
    val p = LocalPal.current
    val cfg = Prefs.cfg
    CardBox {
        T("Sesi pengisian", 15, bold = true)
        Spacer(Modifier.height(8.dp))
        if (!Monitor.hasSession) {
            val text = if (Monitor.plugged) "Charger masih terpasang, tidak ada sesi aktif (baterai penuh)."
            else "Belum ada sesi. Colok charger — sesi mulai otomatis, tanpa membuka aplikasi."
            T(text, 14, color = p.muted)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                T("Percobaan: " + Monitor.attempts.size, 13, color = p.muted)
                T("Goyang diabaikan: " + Monitor.flaps, 13, color = p.muted)
                T("Mulai " + Monitor.sessionStartLabel, 13, color = p.muted)
            }
            val rem = Monitor.graceRemainingMs
            if (rem != null) {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(p.surface2)
                ) {
                    val frac = (rem.toFloat() / cfg.graceMs.toFloat()).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth(frac)
                            .fillMaxHeight()
                            .background(p.primary)
                    )
                }
                T(
                    "Menunggu colok ulang — sesi ditutup dalam " + ((rem + 999L) / 1000L) + " dtk",
                    12, color = p.muted, modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            for (a in Monitor.attempts) AttemptRow(a)
        }
    }
}

@Composable
fun AttemptRow(a: AttemptView) {
    val p = LocalPal.current
    val cls = gradeCls(a.grade)
    val avg = a.avg
    val frac = if (avg == null) 0f else (avg.toFloat() / 1000f).coerceIn(0f, 1f)
    Row(
        Modifier
            .padding(bottom = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(p.surface2)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(44.dp)) {
            T("#" + a.n, 14, bold = true)
            if (a.best) T("TERBAIK", 9, bold = true, color = p.primary)
        }
        Box(
            Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(p.line)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .background(if (a.grade == null) p.muted else clsFg(cls, p))
            )
        }
        T(
            if (avg == null) "—" else avg.roundToInt().toString() + " mA", 13,
            modifier = Modifier.width(72.dp).padding(start = 8.dp), align = TextAlign.End
        )
        Box(
            Modifier
                .padding(start = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(clsBg(cls, p))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            val label = if (a.isNow) (a.grade ?: "ukur…") else (a.grade ?: "singkat")
            T(label, 11, bold = true, color = clsFg(cls, p))
        }
    }
}

@Composable
private fun ServiceCard() {
    val p = LocalPal.current
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (Monitor.serviceRunning) p.good else p.bad)
            )
            Spacer(Modifier.width(8.dp))
            T(
                if (Monitor.serviceRunning) "Layanan latar aktif — memantau colokan"
                else "Layanan latar mati — nyalakan di Setelan",
                14
            )
        }
        Spacer(Modifier.height(4.dp))
        T("Data arus dibaca dari BatteryManager. Tidak ada internet dan tidak ada getar.", 12, color = p.muted)
    }
}

/** Dipakai juga oleh mode layar penuh. */
fun bigColor(cls: String, p: Pal): Color = clsBg(cls, p)
