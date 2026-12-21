package com.tong.bookkeeping.widget

import com.tong.bookkeeping.Fixed
import org.json.JSONObject
import java.util.Calendar

/** 小组件所需的汇总数据（从 Store JSON 计算） */
class WData(val o: JSONObject) {
    val todayOut: Double; val todayIn: Double; val weekOut: Double; val weekIn: Double; val monthOut: Double; val monthIn: Double
    val last7 = DoubleArray(7); val last7Dow = IntArray(7)
    val daysInMonth: Int; val firstDow: Int; val today: Int; val year: Int; val month: Int
    val perDay: DoubleArray
    val cats: List<Pair<String, Double>>
    val budget = o.optDouble("budget", 0.0)
    val fixed = ArrayList<FixedItem>()
    class FixedItem(val name: String, val amt: Double, val days: Int, val done: Boolean)

    init {
        val now = Calendar.getInstance(); year = now.get(Calendar.YEAR); month = now.get(Calendar.MONTH); today = now.get(Calendar.DAY_OF_MONTH)
        daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
        val f = now.clone() as Calendar; f.set(Calendar.DAY_OF_MONTH, 1); firstDow = (f.get(Calendar.DAY_OF_WEEK) + 5) % 7 // 周一=0
        perDay = DoubleArray(daysInMonth + 1)
        val sod = now.clone() as Calendar; sod.set(Calendar.HOUR_OF_DAY, 0); sod.set(Calendar.MINUTE, 0); sod.set(Calendar.SECOND, 0); sod.set(Calendar.MILLISECOND, 0)
        val t0 = sod.timeInMillis; val wk = t0 - ((now.get(Calendar.DAY_OF_WEEK) + 5) % 7) * 86400000L; val l7 = t0 - 6 * 86400000L
        for (i in 0 until 7) { val c = Calendar.getInstance(); c.timeInMillis = l7 + i * 86400000L; last7Dow[i] = c.get(Calendar.DAY_OF_WEEK) - 1 }
        var to = 0.0; var ti = 0.0; var wo = 0.0; var wi = 0.0; var mo = 0.0; var mi = 0.0
        val cm = HashMap<String, Double>(); val x = Calendar.getInstance()
        val r = o.optJSONArray("recs")
        if (r != null) for (i in 0 until r.length()) {
            val e = r.getJSONObject(i); val ts = e.optLong("ts"); val a = e.optDouble("amt", 0.0); val inc = e.optString("t") == "in"
            if (ts >= t0 && ts < t0 + 86400000L) { if (inc) ti += a else to += a }
            if (ts >= wk && ts < t0 + 86400000L) { if (inc) wi += a else wo += a }
            if (!inc && ts >= l7 && ts < t0 + 86400000L) { val k = ((ts - l7) / 86400000L).toInt(); if (k in 0..6) last7[k] += a }
            x.timeInMillis = ts
            if (x.get(Calendar.YEAR) == year && x.get(Calendar.MONTH) == month) {
                if (inc) mi += a else { mo += a; perDay[x.get(Calendar.DAY_OF_MONTH)] += a; val c = e.optString("cat", "其他"); cm[c] = (cm[c] ?: 0.0) + a }
            }
        }
        todayOut = to; todayIn = ti; weekOut = wo; weekIn = wi; monthOut = mo; monthIn = mi
        cats = cm.entries.sortedByDescending { it.value }.map { it.key to it.value }
        val fs = o.optJSONArray("fixed"); val ym = Fixed.ym(now)
        if (fs != null) for (i in 0 until fs.length()) {
            val it = fs.getJSONObject(i); val done = Fixed.recorded(o, it.optString("id"), ym)
            var d = Fixed.due(it, now)
            if (done || d.before(sod)) { val n = now.clone() as Calendar; n.set(Calendar.DAY_OF_MONTH, 1); n.add(Calendar.MONTH, 1); d = Fixed.due(it, n) }
            val dd = d.clone() as Calendar; dd.set(Calendar.HOUR_OF_DAY, 0); dd.set(Calendar.MINUTE, 0); dd.set(Calendar.SECOND, 0); dd.set(Calendar.MILLISECOND, 0)
            fixed.add(FixedItem(it.optString("name"), it.optDouble("amt", 0.0), Math.round((dd.timeInMillis - t0) / 86400000.0).toInt(), done))
        }
        fixed.sortBy { it.days }
    }
}
