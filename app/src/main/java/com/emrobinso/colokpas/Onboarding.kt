package com.emrobinso.colokpas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

/** Pesan singkat di bawah layar, dengan tombol aksi opsional (mis. Urungkan). */
class SnackState {
    var msg by mutableStateOf<String?>(null)
    var action by mutableStateOf<String?>(null)
    var onAction: (() -> Unit)? = null
    var seq by mutableIntStateOf(0)

    fun show(m: String, a: String? = null, f: (() -> Unit)? = null) {
        msg = m
        action = a
        onAction = f
        seq += 1
    }
}

@Composable
fun SnackHost(s: SnackState, modifier: Modifier = Modifier) {
    val m = s.msg ?: return
    LaunchedEffect(s.seq) {
        delay(3500L)
        s.msg = null
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2D322B))
            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = m,
            color = Color(0xFFF1F4EF),
            fontSize = 14.sp,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        )
        val a = s.action
        if (a != null) {
            TextButton(onClick = {
                val f = s.onAction
                s.msg = null
                if (f != null) f()
            }) { Text(a, color = Color(0xFF9FE0B1)) }
        }
    }
}

/** Setup awal: tiga izin supaya pemantauan berjalan sendiri. */
@Composable
fun WizardScreen(resumeTick: Int, onDone: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val okOverlay = remember(resumeTick) { Perms.overlay(ctx) }
    val okAdmin = remember(resumeTick) { Perms.admin(ctx) }
    val okBattery = remember(resumeTick) { Perms.battery(ctx) }
    val n = (if (okOverlay) 1 else 0) + (if (okAdmin) 1 else 0) + (if (okBattery) 1 else 0)

    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        T("Setup awal", 26, bold = true, modifier = Modifier.padding(top = 8.dp))
        T("Tiga izin agar pemantauan berjalan sendiri. Semuanya bisa diubah lagi di Setelan.", 14, color = p.muted)
        Spacer(Modifier.height(8.dp))
        PermItem(
            "Tampil di atas aplikasi lain",
            "Agar angka arus dan suhu muncul sebagai overlay saat charger dicolok.",
            okOverlay
        ) { Perms.requestOverlay(ctx) }
        PermItem(
            "Administrator perangkat",
            "Agar layar bisa dimatikan otomatis saat arus stabil. Tanpa ini, layar tidak dimatikan otomatis.",
            okAdmin
        ) { Perms.requestAdmin(ctx) }
        PermItem(
            "Tanpa pembatasan baterai",
            "Agar layanan latar tidak dimatikan sistem hemat baterai saat layar mati. Autostart di XOS diatur manual (lihat Setelan → Panduan).",
            okBattery
        ) { Perms.requestBattery(ctx) }
        T(
            "$n dari 3 izin diberikan." + (if (n < 3) " Yang belum diberikan membuat fiturnya nonaktif." else ""),
            13, color = p.muted, modifier = Modifier.padding(vertical = 8.dp)
        )
        PButton("Selesai", modifier = Modifier.fillMaxWidth()) {
            Prefs.update { onboarded = true }
            onDone()
        }
    }
}

@Composable
private fun PermItem(title: String, desc: String, granted: Boolean, onAllow: () -> Unit) {
    val p = LocalPal.current
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                T(title, 15, bold = true)
                T(desc, 12, color = p.muted)
            }
            if (granted) {
                T("✓ Diizinkan", 13, bold = true, color = p.good)
            } else {
                PButton("Izinkan", onClick = onAllow)
            }
        }
    }
}

/** Mode cari posisi: angka besar + warna layar penuh. Tanpa getar, hanya warna. */
@Composable
fun FullScreenMode(onClose: () -> Unit) {
    val p = LocalPal.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val meta = statusMeta(Monitor.status)
    val ma = Monitor.curMa
    Column(
        Modifier
            .fillMaxSize()
            .background(clsBg(meta.cls, p))
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        T(if (ma == null) "—" else ma.toString(), 120, bold = true, align = TextAlign.Center)
        T("mA", 26, color = p.muted)
        Spacer(Modifier.height(10.dp))
        T(meta.label, 22, bold = true, color = clsFg(meta.cls, p), align = TextAlign.Center)
        T(
            String.format(Locale.US, "%.1f°C", Monitor.tempC) +
                (if (Monitor.hasSession) " · percobaan #" + Monitor.attempts.size else ""),
            14, color = p.muted, align = TextAlign.Center
        )
        T(
            "Geser kabel pelan-pelan sampai layar hijau. Tanpa getar, hanya warna.",
            13, color = p.muted, align = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(28.dp))
        PButton("Tutup", filled = false, onClick = onClose)
    }
}
