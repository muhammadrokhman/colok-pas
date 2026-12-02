package com.emrobinso.colokpas

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class HistoryItem(
    val startedAt: Long,          // waktu dinding (epoch ms)
    val durMs: Long,
    val avg: Int,
    val max: Int,
    val flaps: Int,
    val tmax: Float,
    val reason: String,
    val attempts: List<AttemptSummary>
)

/** Riwayat sesi, disimpan sebagai JSON di SharedPreferences (maksimal 60 sesi). */
object HistoryStore {
    private var sp: SharedPreferences? = null

    fun init(ctx: Context) {
        if (sp != null) return
        sp = ctx.applicationContext.getSharedPreferences("colokpas_history", Context.MODE_PRIVATE)
        Monitor.history = load()
    }

    fun add(item: HistoryItem) {
        val list = (listOf(item) + Monitor.history).take(60)
        replaceAll(list)
    }

    fun replaceAll(list: List<HistoryItem>) {
        Monitor.history = list
        val p = sp ?: return
        p.edit().putString("items", toJson(list).toString()).apply()
    }

    private fun load(): List<HistoryItem> {
        val p = sp ?: return emptyList()
        val raw = p.getString("items", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<HistoryItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val at = o.getJSONArray("attempts")
                val list = ArrayList<AttemptSummary>()
                for (j in 0 until at.length()) {
                    val a = at.getJSONObject(j)
                    list.add(
                        AttemptSummary(
                            a.getInt("n"),
                            a.getInt("avg"),
                            a.getInt("max"),
                            if (a.isNull("grade")) null else a.getString("grade"),
                            a.getLong("durMs"),
                            a.getBoolean("stable")
                        )
                    )
                }
                out.add(
                    HistoryItem(
                        o.getLong("startedAt"),
                        o.getLong("durMs"),
                        o.getInt("avg"),
                        o.getInt("max"),
                        o.getInt("flaps"),
                        o.getDouble("tmax").toFloat(),
                        o.getString("reason"),
                        list
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun toJson(list: List<HistoryItem>): JSONArray {
        val arr = JSONArray()
        for (h in list) {
            val o = JSONObject()
            o.put("startedAt", h.startedAt)
            o.put("durMs", h.durMs)
            o.put("avg", h.avg)
            o.put("max", h.max)
            o.put("flaps", h.flaps)
            o.put("tmax", h.tmax.toDouble())
            o.put("reason", h.reason)
            val at = JSONArray()
            for (a in h.attempts) {
                val ao = JSONObject()
                ao.put("n", a.n)
                ao.put("avg", a.avg)
                ao.put("max", a.max)
                ao.put("grade", a.grade ?: JSONObject.NULL)
                ao.put("durMs", a.durMs)
                ao.put("stable", a.stable)
                at.put(ao)
            }
            o.put("attempts", at)
            arr.put(o)
        }
        return arr
    }
}
