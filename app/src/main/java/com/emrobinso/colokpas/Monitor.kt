package com.emrobinso.colokpas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Pt(val t: Long, val v: Int?)

class AttemptView(
    val n: Int,
    val avg: Double?,       // null = belum ada nilai
    val grade: String?,
    val isNow: Boolean,
    val best: Boolean
)

/** Keadaan yang dibaca UI. Hanya ditulis dari thread utama (service). */
object Monitor {
    var serviceRunning by mutableStateOf(false)
    var status by mutableStateOf("putus")
    var curMa by mutableStateOf<Int?>(null)
    var rawLine by mutableStateOf("")
    var pct by mutableFloatStateOf(0f)
    var voltMv by mutableIntStateOf(0)
    var tempC by mutableFloatStateOf(0f)
    var plugged by mutableStateOf(false)
    var etaMin by mutableStateOf<Int?>(null)

    var hasSession by mutableStateOf(false)
    var sessionStartLabel by mutableStateOf("")
    var attempts by mutableStateOf<List<AttemptView>>(emptyList())
    var flaps by mutableIntStateOf(0)
    var graceRemainingMs by mutableStateOf<Long?>(null)
    var series by mutableStateOf<List<Pt>>(emptyList())

    var history by mutableStateOf<List<HistoryItem>>(emptyList())
}
