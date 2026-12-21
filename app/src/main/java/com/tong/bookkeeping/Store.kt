package com.tong.bookkeeping

import android.content.Context
import org.json.JSONObject
import java.util.Calendar

object Store {
    private const val P = "bk"
    fun load(c: Context): JSONObject {
        val s = c.getSharedPreferences(P, 0).getString("data", null)
        val o = try { if (s != null) JSONObject(s) else JSONObject() } catch (e: Exception) { JSONObject() }
        if (!o.has("theme")) o.put("theme", "dark")
        if (!o.has("transp")) o.put("transp", 60)
        return o
    }
    fun save(c: Context, o: JSONObject) {
        c.getSharedPreferences(P, 0).edit().putString("data", o.toString()).apply()
        BookWidget.refreshAll(c)
        Fixed.schedule(c)
    }
    /** 返回 [今日支出, 本月支出, 今日收入] */
    fun sums(o: JSONObject): DoubleArray {
        val r = o.optJSONArray("recs") ?: return doubleArrayOf(0.0, 0.0, 0.0)
        val cal = Calendar.getInstance(); val y = cal.get(Calendar.YEAR); val m = cal.get(Calendar.MONTH); val d = cal.get(Calendar.DAY_OF_MONTH)
        var td = 0.0; var mo = 0.0; var ti = 0.0; val x = Calendar.getInstance()
        for (i in 0 until r.length()) { val e = r.getJSONObject(i); x.timeInMillis = e.optLong("ts")
            if (x.get(Calendar.YEAR) != y || x.get(Calendar.MONTH) != m) continue
            val a = e.optDouble("amt", 0.0); val today = x.get(Calendar.DAY_OF_MONTH) == d
            if (e.optString("t") == "in") { if (today) ti += a } else { mo += a; if (today) td += a } }
        return doubleArrayOf(td, mo, ti)
    }
    fun fmt(v: Double): String = if (Math.abs(v - Math.round(v)) < 0.005) Math.round(v).toString() else String.format(java.util.Locale.US, "%.2f", v)
}
