package com.emrobinso.colokpas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Palet warna (sama dengan pratinjau HTML). */
class Pal(
    val bg: Color, val surface: Color, val surface2: Color, val on: Color, val muted: Color,
    val primary: Color, val onPrimary: Color, val line: Color,
    val good: Color, val goodBg: Color, val mid: Color, val midBg: Color,
    val bad: Color, val badBg: Color, val off: Color, val offBg: Color,
    val info: Color, val infoBg: Color
)

val LightPal = Pal(
    bg = Color(0xFFF6F7F4), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFECEEE9),
    on = Color(0xFF1B1F1A), muted = Color(0xFF5D665B), primary = Color(0xFF1B6B3A),
    onPrimary = Color(0xFFFFFFFF), line = Color(0xFFD9DED6),
    good = Color(0xFF1B7A3D), goodBg = Color(0xFFD9F1DF), mid = Color(0xFF8A5D00), midBg = Color(0xFFFBEDC8),
    bad = Color(0xFFB3261E), badBg = Color(0xFFF9D9D6), off = Color(0xFF5D665B), offBg = Color(0xFFE6E9E3),
    info = Color(0xFF1F5F8B), infoBg = Color(0xFFD9EAF6)
)

val DarkPal = Pal(
    bg = Color(0xFF101410), surface = Color(0xFF1A1F19), surface2 = Color(0xFF262C25),
    on = Color(0xFFE6EAE4), muted = Color(0xFFA2AB9F), primary = Color(0xFF7FD49A),
    onPrimary = Color(0xFF06260F), line = Color(0xFF343B32),
    good = Color(0xFF7FD49A), goodBg = Color(0xFF173A24), mid = Color(0xFFF0C25A), midBg = Color(0xFF3B3012),
    bad = Color(0xFFF2B8B5), badBg = Color(0xFF4A1D1A), off = Color(0xFFA2AB9F), offBg = Color(0xFF232922),
    info = Color(0xFF9CC9EC), infoBg = Color(0xFF17303F)
)

val LocalPal = staticCompositionLocalOf { LightPal }

fun clsBg(cls: String, p: Pal): Color = when (cls) {
    "good" -> p.goodBg
    "mid" -> p.midBg
    "bad" -> p.badBg
    "info" -> p.infoBg
    else -> p.offBg
}

fun clsFg(cls: String, p: Pal): Color = when (cls) {
    "good" -> p.good
    "mid" -> p.mid
    "bad" -> p.bad
    "info" -> p.info
    else -> p.off
}

fun gradeCls(grade: String?): String = when (grade) {
    "bagus" -> "good"
    "sedang" -> "mid"
    "buruk" -> "bad"
    else -> "off"
}

fun fmtDur(ms: Long): String {
    val s = Math.round(ms / 1000.0)
    if (s < 60) return "$s dtk"
    val m = Math.round(s / 60.0)
    if (m < 60) return "$m mnt"
    return "${m / 60} j ${m % 60} mnt"
}

fun fmtWhen(epoch: Long): String =
    SimpleDateFormat("d MMM HH:mm", Locale("id", "ID")).format(Date(epoch))

/** Teks dengan warna dasar dari palet. */
@Composable
fun T(
    text: String,
    size: Int = 15,
    bold: Boolean = false,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    align: TextAlign? = null
) {
    val p = LocalPal.current
    Text(
        text = text,
        modifier = modifier,
        color = if (color == Color.Unspecified) p.on else color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = align
    )
}

@Composable
fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.line, shape)
            .padding(14.dp),
        content = content
    )
}

@Composable
fun PButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalPal.current
    val bg = if (danger) p.badBg else if (filled) p.primary else p.surface2
    val fg = if (danger) p.bad else if (filled) p.onPrimary else p.on
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun Divider1() {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().heightIn(min = 1.dp, max = 1.dp).background(p.line))
}
