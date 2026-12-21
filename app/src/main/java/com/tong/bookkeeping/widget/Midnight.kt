package com.tong.bookkeeping.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

/** 每天 0 点刷新小组件（非精确闹钟即可，不需额外权限） */
class Midnight : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = WidgetHub.refreshAll(c)
    companion object {
        fun schedule(c: Context) {
            val t = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 5) }
            val pi = PendingIntent.getBroadcast(c, 77, Intent(c, Midnight::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, t.timeInMillis, pi)
        }
    }
}
