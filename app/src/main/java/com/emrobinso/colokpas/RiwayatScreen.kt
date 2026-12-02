package com.emrobinso.colokpas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale

private fun histGrade(h: HistoryItem): String {
    val thr = Prefs.cfg.threshold
    return if (h.avg >= thr) "bagus" else if (h.avg >= thr * 0.6) "sedang" else "buruk"
}

@Composable
fun RiwayatScreen(snack: SnackState) {
    val p = LocalPal.current
    var detail by remember { mutableStateOf<HistoryItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val list = Monitor.history

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (list.isEmpty()) {
            CardBox {
                T("Riwayat masih kosong.", 15, bold = true)
                T("Sesi yang selesai (baterai penuh atau lewat masa tenggang) akan tersimpan di sini.", 13, color = p.muted)
            }
        }
        for (h in list) {
            HistRow(h) { detail = h }
        }
        PButton(
            "Hapus semua riwayat",
            modifier = Modifier.fillMaxWidth(),
            danger = true,
            onClick = {
                if (list.isEmpty()) snack.show("Riwayat sudah kosong") else confirmClear = true
            }
        )
    }

    val d = detail
    if (d != null) {
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = p.surface,
            confirmButton = { TextButton(onClick = { detail = null }) { Text("Tutup", color = p.primary) } },
            title = { T(fmtWhen(d.startedAt), 19, bold = true) },
            text = { DetailBody(d) }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.surface,
            title = { T("Hapus semua riwayat?", 19, bold = true) },
            text = { T(list.size.toString() + " sesi akan dihapus. Kamu masih bisa mengurungkan beberapa detik setelahnya.", 14) },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Batal", color = p.on) } },
            confirmButton = {
                TextButton(onClick = {
                    val backup = Monitor.history
                    confirmClear = false
                    HistoryStore.replaceAll(emptyList())
                    snack.show("Riwayat dihapus", "Urungkan") { HistoryStore.replaceAll(backup) }
                }) { Text("Hapus", color = p.bad) }
            }
        )
    }
}

@Composable
private fun HistRow(h: HistoryItem, onClick: () -> Unit) {
    val p = LocalPal.current
    val cls = gradeCls(histGrade(h))
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .padding(bottom = 10.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.line, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier
                .width(6.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(clsFg(cls, p))
        ) {}
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            T(fmtWhen(h.startedAt), 15, bold = true)
            T(
                fmtDur(h.durMs) + " · " + h.attempts.size + " percobaan · goyang " + h.flaps + "× · " +
                    String.format(Locale.US, "%.1f°C", h.tmax),
                12, color = p.muted
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            T(h.avg.toString(), 24, bold = true, align = TextAlign.End)
            T("mA rata-rata", 11, color = p.muted)
            T("maks " + h.max, 11, color = p.muted)
        }
    }
}

@Composable
private fun DetailBody(h: HistoryItem) {
    val p = LocalPal.current
    Column(Modifier.verticalScroll(rememberScrollState())) {
        T(
            fmtDur(h.durMs) + " · " + (if (h.reason == "penuh") "sampai baterai penuh" else "ditutup setelah masa tenggang") +
                " · goyang " + h.flaps + "× · suhu maks " + String.format(Locale.US, "%.1f°C", h.tmax),
            13, color = p.muted
        )
        Spacer(Modifier.height(10.dp))
        for (a in h.attempts) {
            AttemptRow(AttemptView(a.n, if (a.grade == null) null else a.avg.toDouble(), a.grade, false, false))
        }
        val best = h.attempts.filter { it.grade != null }.maxByOrNull { it.avg }
        if (best != null && h.attempts.size > 1) {
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.infoBg)
                    .padding(10.dp)
            ) {
                T(
                    "Percobaan #" + best.n + " paling bagus (" + best.avg + " mA). Ingat posisi kabel saat itu untuk colokan berikutnya.",
                    13, color = p.info
                )
            }
        }
    }
}
