package com.tong.bookkeeping

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/** 账本数据：沿用旧版 SharedPreferences("bk") 里的同一份 JSON，字段完全兼容，未识别的字段原样保留。 */
object Book {
    lateinit var app: Context
    var D: JSONObject = JSONObject()
    var rev by mutableIntStateOf(0)

    fun load(c: Context) {
        app = c.applicationContext
        D = Store.load(app)
        defaults()
        I18n.resolve()
        rev++
    }

    private fun arr(vararg p: Pair<String, String>) = JSONArray().apply { p.forEach { put(JSONArray().put(it.first).put(it.second)) } }
    private fun defaults() {
        fun def(k: String, v: Any) { if (!D.has(k) || D.isNull(k)) D.put(k, v) }
        def("theme", "dark"); def("transp", 60); def("budget", 0); def("lang", "system"); def("accent", "cp"); def("font", "std"); def("nick", "")
        if (D.optJSONArray("recs") == null) D.put("recs", JSONArray())
        if (D.optJSONObject("cats") == null) D.put("cats", JSONObject()
            .put("out", arr("餐饮" to "food", "交通" to "car", "购物" to "bag", "日用" to "daily", "娱乐" to "game", "住房" to "house", "医疗" to "med", "通讯" to "phone", "人情" to "gift", "其他" to "more"))
            .put("in", arr("工资" to "wage", "奖金" to "award", "兼职" to "part", "理财" to "invest", "其他" to "more")))
        if (!D.has("fixed")) D.put("fixed", JSONArray()
            .put(JSONObject("""{"id":"f1","name":"房租","amt":2500,"cat":"住房","day":5,"time":"09:00","note":"","auto":false}"""))
            .put(JSONObject("""{"id":"f2","name":"信用卡还款","amt":1200,"cat":"其他","day":20,"time":"09:00","note":"","auto":false}""")))
        if (D.optJSONArray("fixed") == null) D.put("fixed", JSONArray())
        if (D.optJSONArray("presets") == null) D.put("presets", JSONArray()
            .put(JSONObject("""{"name":"早餐","cat":"餐饮","amt":8,"t":"out"}""")).put(JSONObject("""{"name":"午饭","cat":"餐饮","amt":20,"t":"out"}"""))
            .put(JSONObject("""{"name":"地铁","cat":"交通","amt":4,"t":"out"}""")).put(JSONObject("""{"name":"咖啡","cat":"餐饮","amt":15,"t":"out"}""")))
    }

    fun save() {
        Store.save(app, D)
        I18n.resolve()
        rev++
    }
    fun reload() { load(app) }

    // ---------- 访问器 ----------
    fun recsArr(): JSONArray = D.optJSONArray("recs") ?: JSONArray().also { D.put("recs", it) }
    fun list(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    fun recs(): List<JSONObject> = list(recsArr())
    fun fixed(): List<JSONObject> = list(D.optJSONArray("fixed"))
    fun presets(): List<JSONObject> = list(D.optJSONArray("presets"))
    fun cats(t: String): List<Pair<String, String>> {
        val a = D.optJSONObject("cats")?.optJSONArray(t) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONArray(it)?.let { x -> x.optString(0) to x.optString(1, "more") } }
    }
    fun catsArr(t: String): JSONArray = D.getJSONObject("cats").optJSONArray(t) ?: JSONArray().also { D.getJSONObject("cats").put(t, it) }
    fun icOf(t: String, c: String) = cats(t).firstOrNull { it.first == c }?.second ?: "more"

    fun amt(o: JSONObject) = o.optDouble("amt", 0.0).let { if (it.isNaN()) 0.0 else it }
    fun ts(o: JSONObject) = o.optLong("ts")
    fun sumOf(rs: List<JSONObject>, t: String) = r2(rs.filter { it.optString("t") == t }.sumOf { amt(it) })
    fun inRange(a: Long, b: Long) = recs().filter { ts(it) in a until b }
    fun dayRecs(k: String): List<JSONObject> { val d = parseKey(k); return inRange(d, d + 86_400_000L * 1).let { l -> l.filter { key(ts(it)) == k } }.sortedByDescending { ts(it) } }
    fun monthRecs(y: Int, m: Int) = inRange(cal(y, m, 1), cal(y, m + 1, 1))

    fun uid(): String = java.lang.Long.toString(System.currentTimeMillis(), 36) + Integer.toString((Math.random() * 1679616).toInt(), 36)
    fun r2(v: Double) = Math.round(v * 100) / 100.0
    /** 金额格式：千分位，≥1万取整，小数最多两位 */
    fun m(v0: Double): String {
        val v = r2(v0)
        val s = if (Math.abs(v) >= 1e4) String.format(Locale.US, "%.0f", v) else if (v == Math.floor(v)) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
        val neg = s.startsWith("-"); val body = s.removePrefix("-"); val ip = body.substringBefore('.'); val fp = body.substringAfter('.', "")
        val g = ip.reversed().chunked(3).joinToString(",").reversed()
        return (if (neg) "-" else "") + g + (if (fp.isNotEmpty()) ".$fp" else "")
    }
    fun cal(y: Int, m: Int, d: Int): Long = Calendar.getInstance().apply { clear(); set(y, m, d, 0, 0, 0) }.timeInMillis
    fun pad(n: Int) = if (n < 10) "0$n" else "$n"
    fun key(ts: Long): String { val c = Calendar.getInstance().apply { timeInMillis = ts }; return "${c.get(Calendar.YEAR)}-${pad(c.get(Calendar.MONTH) + 1)}-${pad(c.get(Calendar.DAY_OF_MONTH))}" }
    fun todayKey() = key(System.currentTimeMillis())
    fun parseKey(k: String): Long { val p = k.split("-").map { it.toInt() }; return cal(p[0], p[1] - 1, p[2]) }
    fun calOf(ts: Long): Calendar = Calendar.getInstance().apply { timeInMillis = ts }
    fun ymOf(ts: Long): String { val c = calOf(ts); return "${c.get(Calendar.YEAR)}-${pad(c.get(Calendar.MONTH) + 1)}" }
    /** 选中日期 + 当前时刻 */
    fun tsFor(k: String): Long { val n = Calendar.getInstance(); return Calendar.getInstance().apply { timeInMillis = parseKey(k); set(Calendar.HOUR_OF_DAY, n.get(Calendar.HOUR_OF_DAY)); set(Calendar.MINUTE, n.get(Calendar.MINUTE)); set(Calendar.SECOND, n.get(Calendar.SECOND)) }.timeInMillis }

    // ---------- 固定支出 ----------
    fun fDue(f: JSONObject, base: Calendar): Calendar = Fixed.due(f, base)
    fun fDone(f: JSONObject, ym: String) = recs().any { it.optString("fid") == f.optString("id") && it.optString("ym") == ym }
}
