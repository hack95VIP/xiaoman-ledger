package com.tong.bookkeeping

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.*

/** 固定支出：自动项在每月扣款日+时间自动记一笔；每项每月最多一次；手动 ✓ 过则跳过 */
object Fixed {
    const val ACT = "com.tong.bookkeeping.FIXED"
    fun canExact(c: Context): Boolean = Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    fun ym(cal: Calendar) = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    /** 某月的扣款时刻（日 > 月长 → 月末） */
    fun due(f: JSONObject, base: Calendar): Calendar {
        val c = base.clone() as Calendar
        c.set(Calendar.DAY_OF_MONTH, 1)
        val d = f.optInt("day", 1).coerceIn(1, 31).coerceAtMost(c.getActualMaximum(Calendar.DAY_OF_MONTH))
        val t = f.optString("time", "09:00").split(":")
        c.set(Calendar.DAY_OF_MONTH, d); c.set(Calendar.HOUR_OF_DAY, t.getOrNull(0)?.toIntOrNull() ?: 9)
        c.set(Calendar.MINUTE, t.getOrNull(1)?.toIntOrNull() ?: 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c
    }
    fun recorded(o: JSONObject, id: String, ym: String): Boolean {
        val r = o.optJSONArray("recs") ?: return false
        for (i in 0 until r.length()) { val e = r.getJSONObject(i); if (e.optString("fid") == id && e.optString("ym") == ym) return true }
        return false
    }
    /** 补记本月已到期未记的自动项，返回新记录的项 */
    fun catchUp(c: Context): List<JSONObject> {
        val o = Store.load(c); val fs = o.optJSONArray("fixed") ?: return emptyList()
        val now = Calendar.getInstance(); val ym = ym(now); val done = mutableListOf<JSONObject>()
        val recs = o.optJSONArray("recs") ?: JSONArray().also { o.put("recs", it) }
        for (i in 0 until fs.length()) { val f = fs.getJSONObject(i)
            if (!f.optBoolean("auto")) continue
            val d = due(f, now); if (d.after(now) || recorded(o, f.optString("id"), ym)) continue
            recs.put(JSONObject().put("id", "fx" + System.currentTimeMillis().toString(36) + i).put("t", "out").put("amt", f.optDouble("amt", 0.0))
                .put("cat", f.optString("cat", "其他")).put("note", f.optString("name")).put("ts", d.timeInMillis)
                .put("fid", f.optString("id")).put("ym", ym).put("fixed", true).put("autoRec", true))
            done.add(f)
        }
        if (done.isNotEmpty()) Store.save(c, o)
        return done
    }
    private fun pi(c: Context) = PendingIntent.getBroadcast(c, 11, Intent(c, FixedReceiver::class.java).setAction(ACT), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val o = Store.load(c); val fs = o.optJSONArray("fixed"); val now = Calendar.getInstance(); var next: Long = Long.MAX_VALUE
        if (fs != null) for (i in 0 until fs.length()) { val f = fs.getJSONObject(i); if (!f.optBoolean("auto")) continue
            var d = due(f, now)
            if (!d.after(now) || recorded(o, f.optString("id"), ym(now))) { val n = now.clone() as Calendar; n.set(Calendar.DAY_OF_MONTH, 1); n.add(Calendar.MONTH, 1); d = due(f, n) }
            next = minOf(next, d.timeInMillis) }
        val p = pi(c)
        if (next == Long.MAX_VALUE) { am.cancel(p); return }
        try { if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, p) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, p) }
        catch (e: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, p) }
    }
    fun notify(c: Context, f: JSONObject) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("fixed", L.t(c, "固定支出自动记账", "Fixed expense auto-record"), NotificationManager.IMPORTANCE_DEFAULT))
            val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(c, "fixed") else @Suppress("DEPRECATION") android.app.Notification.Builder(c)
            val open = PendingIntent.getActivity(c, 12, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            nm.notify(f.optString("id").hashCode(), b.setSmallIcon(R.drawable.ic_xm_mono).setContentTitle(L.t(c, "已自动记账：", "Auto-recorded: ") + "${f.optString("name")} ¥${Store.fmt(f.optDouble("amt", 0.0))}")
                .setContentText(L.t(c, "固定支出 · ", "Fixed expense · ") + f.optString("cat")).setContentIntent(open).setAutoCancel(true).build())
        } catch (_: Exception) {}
    }
}

class FixedReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        for (f in Fixed.catchUp(c)) Fixed.notify(c, f)
        Fixed.schedule(c)
        BookWidget.refreshAll(c)
    }
}
