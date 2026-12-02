package com.emrobinso.colokpas

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(this)
        HistoryStore.init(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { ColokPasApp(resumeTick) }
    }

    override fun onResume() {
        super.onResume()
        resumeTick += 1
        if (Prefs.serviceEnabled && !Monitor.serviceRunning) startMonitor(this)
    }
}

@Composable
fun ColokPasApp(resumeTick: Int) {
    val dark = isSystemInDarkTheme()
    val pal = if (dark) DarkPal else LightPal
    val scheme = if (dark) {
        darkColorScheme(
            primary = pal.primary, onPrimary = pal.onPrimary,
            surface = pal.surface, onSurface = pal.on,
            background = pal.bg, onBackground = pal.on
        )
    } else {
        lightColorScheme(
            primary = pal.primary, onPrimary = pal.onPrimary,
            surface = pal.surface, onSurface = pal.on,
            background = pal.bg, onBackground = pal.on
        )
    }
    CompositionLocalProvider(LocalPal provides pal) {
        MaterialTheme(colorScheme = scheme) {
            AppBody(resumeTick)
        }
    }
}

@Composable
private fun AppBody(resumeTick: Int) {
    val p = LocalPal.current
    var tab by remember { mutableIntStateOf(0) }
    var showWizard by remember { mutableStateOf(!Prefs.onboarded) }
    var fullScreen by remember { mutableStateOf(false) }
    val snack = remember { SnackState() }

    BackHandler(enabled = fullScreen) { fullScreen = false }
    BackHandler(enabled = showWizard && Prefs.onboarded) { showWizard = false }

    Box(
        Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val title = when (tab) {
                    0 -> "Colok Pas"
                    1 -> "Riwayat Sesi"
                    else -> "Setelan"
                }
                T(title, 20, bold = true)
                T("Pemantau arus charger · Infinix Hot 7 Pro", 12, color = p.muted)
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (tab) {
                    0 -> PantauScreen { fullScreen = true }
                    1 -> RiwayatScreen(snack)
                    else -> SetelanScreen(resumeTick) { showWizard = true }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val labels = listOf("Pantau", "Riwayat", "Setelan")
                for (i in labels.indices) {
                    val on = tab == i
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(if (on) p.surface2 else p.surface)
                            .clickable { tab = i },
                        contentAlignment = Alignment.Center
                    ) {
                        T(labels[i], 14, bold = on, color = if (on) p.primary else p.muted)
                    }
                }
            }
        }

        if (fullScreen) FullScreenMode { fullScreen = false }
        if (showWizard) WizardScreen(resumeTick) { showWizard = false }
        SnackHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
    }
}
