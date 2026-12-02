package com.emrobinso.colokpas

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

@Composable
fun SetelanScreen(resumeTick: Int, onOpenWizard: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val rev = Prefs.rev
    val cfg = Prefs.cfg
    var dialog by remember { mutableStateOf("") }
    val okOverlay = remember(resumeTick, rev) { Perms.overlay(ctx) }
    val okAdmin = remember(resumeTick, rev) { Perms.admin(ctx) }
    val okBattery = remember(resumeTick, rev) { Perms.battery(ctx) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        CardBox {
            T("Deteksi arus", 15, bold = true)
            SetSlider(
                "Ambang arus “bagus”", "Di atas ini dianggap bagus (hijau). 60% ambang = sedang.",
                cfg.threshold.toFloat(), 400f, 1000f, 50f, cfg.threshold.toString() + " mA"
            ) { v -> Prefs.update { cfg.threshold = v.roundToInt() } }
            SetSlider(
                "Masa tenggang colok ulang", "Cabut lalu colok dalam waktu ini tetap satu sesi (percobaan naik).",
                cfg.graceMs / 1000f, 10f, 120f, 5f, (cfg.graceMs / 1000L).toString() + " dtk"
            ) { v -> Prefs.update { cfg.graceMs = v.roundToInt() * 1000L } }
            SetSlider(
                "Debounce kontak goyang", "Colok-cabut secepat ini dianggap goyang, bukan percobaan baru.",
                cfg.debounceMs / 1000f, 0.5f, 3f, 0.5f, (cfg.debounceMs / 1000f).toString() + " dtk"
            ) { v -> Prefs.update { cfg.debounceMs = (v * 1000f).roundToInt().toLong() } }
            SetSlider(
                "Abaikan arus awal", "Arus masih naik tepat setelah dicolok; tidak ikut dinilai.",
                cfg.settleMs / 1000f, 1f, 6f, 1f, (cfg.settleMs / 1000L).toString() + " dtk"
            ) { v -> Prefs.update { cfg.settleMs = v.roundToInt() * 1000L } }
            SetSlider(
                "Dianggap stabil setelah", "Arus ≥ ambang berturut-turut selama ini ⇒ STABIL.",
                cfg.stableSec.toFloat(), 3f, 15f, 1f, cfg.stableSec.toString() + " dtk"
            ) { v -> Prefs.update { cfg.stableSec = v.roundToInt() } }
            T("Arah tanda arus", 15, modifier = Modifier.padding(top = 8.dp))
            T("Beberapa HP Mediatek melaporkan arus charge negatif.", 12, color = p.muted)
            ChipRow(
                listOf("auto" to "Otomatis", "normal" to "Normal", "invert" to "Dibalik"),
                cfg.signMode
            ) { v -> Prefs.update { cfg.signMode = v } }
        }

        CardBox {
            T("Overlay saat dicolok", 15, bold = true)
            SwitchRow(
                "Tampilkan overlay otomatis",
                "Muncul di atas aplikasi lain begitu charger dicolok, hilang saat sesi berakhir.",
                Prefs.overlayOn
            ) { v -> Prefs.update { overlayOn = v } }
            T("Ukuran", 15, modifier = Modifier.padding(top = 8.dp))
            ChipRow(
                listOf("kecil" to "Kecil", "sedang" to "Sedang", "besar" to "Besar"),
                Prefs.ovSize
            ) { v -> Prefs.update { ovSize = v } }
            T("Posisi", 15, modifier = Modifier.padding(top = 8.dp))
            ChipRow(
                listOf("kiri-atas" to "Kiri atas", "kanan-atas" to "Kanan atas"),
                Prefs.ovPos
            ) { v -> Prefs.update { ovPos = v; ovDragged = false } }
            ChipRow(
                listOf("kiri-bawah" to "Kiri bawah", "kanan-bawah" to "Kanan bawah"),
                Prefs.ovPos
            ) { v -> Prefs.update { ovPos = v; ovDragged = false } }
            T("Overlay bisa digeser dengan jari. Pilih posisi di atas untuk mengembalikannya.", 12, color = p.muted)
            SetSlider(
                "Sembunyikan overlay setelah stabil", "Muncul lagi kalau arus turun. 0 = tetap tampil sampai sesi selesai.",
                cfg.hideAfterStableMs / 1000f, 0f, 30f, 5f, (cfg.hideAfterStableMs / 1000L).toString() + " dtk"
            ) { v -> Prefs.update { cfg.hideAfterStableMs = v.roundToInt() * 1000L } }
            SetSlider(
                "Kepekatan overlay", "Makin kecil makin tembus pandang.",
                Prefs.ovOpacity.toFloat(), 40f, 100f, 10f, Prefs.ovOpacity.toString() + "%"
            ) { v -> Prefs.update { ovOpacity = v.roundToInt() } }
            SwitchRow(
                "Tembus sentuh",
                "Nyalakan kalau overlay mengganggu aplikasi di bawahnya (tidak bisa digeser atau diketuk). Saat mati: seret untuk memindah, ketuk untuk detail.",
                Prefs.ovTouch
            ) { v -> Prefs.update { ovTouch = v } }
        }

        CardBox {
            T("Layar & suara", 15, bold = true)
            SwitchRow(
                "Matikan layar setelah stabil",
                "Layar dikunci otomatis begitu arus bagus sudah stabil (butuh izin administrator perangkat).",
                cfg.screenOffOnStable
            ) { v -> Prefs.update { cfg.screenOffOnStable = v } }
            SetSlider(
                "Tunda sebelum layar mati", "Dihitung sejak status STABIL.",
                cfg.screenOffAfterStableMs / 1000f, 0f, 30f, 1f, (cfg.screenOffAfterStableMs / 1000L).toString() + " dtk"
            ) { v -> Prefs.update { cfg.screenOffAfterStableMs = v.roundToInt() * 1000L } }
            SwitchRow(
                "Nada peringatan bila putus",
                "Charger terlepas atau arus jatuh saat layar mati: nada berbunyi, tanpa getar. Layar tetap mati.",
                Prefs.alarmOnDrop
            ) { v -> Prefs.update { alarmOnDrop = v } }
            SwitchRow(
                "Nyalakan layar saat peringatan",
                "Mati secara bawaan: layar hanya dinyalakan lewat tombol power, volume, atau sidik jari.",
                Prefs.wakeOnDrop
            ) { v -> Prefs.update { wakeOnDrop = v } }
            SwitchRow(
                "Nada pelan",
                "Satu nada saat mencapai ambang, dua nada saat stabil.",
                Prefs.sound
            ) { v -> Prefs.update { sound = v } }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    T("Getar: nonaktif permanen 🔒", 15, bold = true, color = p.bad)
                    T(
                        "Getaran bisa menggeser port yang sudah tersambung, jadi aplikasi tidak pernah menggetar.",
                        12, color = p.muted
                    )
                }
            }
        }

        CardBox {
            T("Izin & layanan", 15, bold = true)
            SwitchRow(
                "Layanan latar",
                "Mendengar colok/cabut charger selama HP menyala.",
                Prefs.serviceEnabled
            ) { v ->
                Prefs.update { serviceEnabled = v }
                if (v) startMonitor(ctx) else ctx.stopService(Intent(ctx, ChargeService::class.java))
            }
            PermLine("Tampil di atas aplikasi lain (overlay)", okOverlay)
            PermLine("Administrator perangkat (layar mati otomatis)", okAdmin)
            PermLine("Tanpa pembatasan baterai", okBattery)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton("Atur izin", onClick = onOpenWizard)
                PButton("Saat layar mati?", filled = false, onClick = { dialog = "standby" })
            }
            Spacer(Modifier.padding(top = 4.dp))
            PButton("Panduan agar tidak dimatikan sistem", filled = false, onClick = { dialog = "xos" })
        }

        CardBox {
            T("Tentang", 15, bold = true)
            T("Colok Pas 1.0.0 · com.emrobinso.colokpas", 12, color = p.muted)
            T("Semua data tetap di HP. Aplikasi ini tidak punya izin internet.", 12, color = p.muted)
        }
    }

    if (dialog.isNotEmpty()) {
        val title = if (dialog == "standby") "Saat layar mati" else "Agar layanan tidak dimatikan"
        val body = if (dialog == "standby") {
            "Aplikasi tidak menutup, ia standby dan tetap bekerja.\n\n" +
                "• Layanan latar dengan notifikasi tetap terus berjalan. Layar mati tidak sama dengan aplikasi ditutup.\n" +
                "• Saat dicas HP tidak masuk mode Doze, tetapi CPU tetap bisa tidur. Selama sesi aktif layanan menahan wake lock ringan agar pembacaan tiap 1 detik tetap jalan, dan melepasnya saat sesi selesai.\n" +
                "• Colok dan cabut tetap terdeteksi lewat siaran sistem, sehingga nada peringatan putus tetap berbunyi.\n" +
                "• Membangunkan layar ditentukan sistem: tombol power, volume, atau sensor sidik jari. Aplikasi tidak mengubahnya dan tidak tahu tombol mana yang dipakai. Ketuk-untuk-bangun adalah pengaturan sistem, bukan aplikasi.\n" +
                "• Arus yang terbaca naik sedikit setelah layar mati karena layar tidak lagi memakai daya. Itu wajar.\n" +
                "• Overlay tidak terlihat saat layar mati."
        } else {
            "Sistem hemat baterai Infinix (XOS) sering menutup aplikasi latar. Nama menu bisa sedikit berbeda.\n\n" +
                "1. Pengaturan → Manajer telepon / Phone Master → Autostart → izinkan Colok Pas.\n" +
                "2. Pengaturan → Baterai → Manajer daya → aplikasi ini → Tanpa pembatasan.\n" +
                "3. Buka layar aplikasi terbaru lalu kunci aplikasi ini."
        }
        AlertDialog(
            onDismissRequest = { dialog = "" },
            containerColor = p.surface,
            title = { T(title, 19, bold = true) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { T(body, 14) } },
            confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Mengerti", color = p.primary) } }
        )
    }
}

fun startMonitor(ctx: Context) {
    ContextCompat.startForegroundService(ctx, Intent(ctx, ChargeService::class.java))
}

@Composable
private fun PermLine(label: String, ok: Boolean) {
    val p = LocalPal.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        T(label, 13, modifier = Modifier.weight(1f))
        T(if (ok) "✓ diizinkan" else "belum", 13, bold = true, color = if (ok) p.good else p.bad)
    }
}

@Composable
private fun SetSlider(
    label: String,
    help: String,
    value: Float,
    vmin: Float,
    vmax: Float,
    step: Float,
    shown: String,
    onChange: (Float) -> Unit
) {
    val p = LocalPal.current
    val steps = ((vmax - vmin) / step).roundToInt() - 1
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            T(label, 15, modifier = Modifier.weight(1f))
            T(shown, 15, bold = true)
        }
        Slider(
            value = value.coerceIn(vmin, vmax),
            onValueChange = { raw -> onChange((raw / step).roundToInt() * step) },
            valueRange = vmin..vmax,
            steps = if (steps > 0) steps else 0,
            colors = SliderDefaults.colors(
                thumbColor = p.primary,
                activeTrackColor = p.primary,
                inactiveTrackColor = p.surface2
            )
        )
        T(help, 12, color = p.muted)
    }
}

@Composable
private fun SwitchRow(title: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 15)
            T(help, 12, color = p.muted)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onPrimary,
                checkedTrackColor = p.primary
            )
        )
    }
}

@Composable
private fun ChipRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val p = LocalPal.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(p.surface2)
            .padding(3.dp)
    ) {
        for (o in options) {
            val on = o.first == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (on) p.primary else p.surface2)
                    .clickable { onSelect(o.first) },
                contentAlignment = Alignment.Center
            ) {
                T(o.second, 14, bold = true, color = if (on) p.onPrimary else p.on)
            }
        }
    }
}
