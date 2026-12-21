package com.tong.bookkeeping.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.tong.bookkeeping.BookWidget
import com.tong.bookkeeping.MainActivity
import com.tong.bookkeeping.R
import com.tong.bookkeeping.Store

/**
 * 所有图片型小组件的基类：按当前尺寸用 WRender 画一张位图，放进 ImageView，
 * 上面叠透明热区负责点击。子类只需指定 kind。
 */
abstract class BaseWidget : AppWidgetProvider() {
    abstract val kind: WKind
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) { for (id in ids) WidgetHub.update(c, m, id, kind) }
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = WidgetHub.update(c, m, id, kind)
}
class BudgetWidget : BaseWidget() { override val kind = WKind.BUDGET }
class QuickWidget : BaseWidget() { override val kind = WKind.QUICK }
class BoardWidget : BaseWidget() { override val kind = WKind.BOARD }
class DonutWidget : BaseWidget() { override val kind = WKind.DONUT }
class HeatWidget : BaseWidget() { override val kind = WKind.HEAT }
class FixedWidget : BaseWidget() { override val kind = WKind.FIXED }
class GlassWidget : BaseWidget() { override val kind = WKind.GLASS }

object WidgetHub {
    val providers: Map<WKind, Class<*>> = mapOf(WKind.TODAY to BookWidget::class.java, WKind.QUICK to QuickWidget::class.java, WKind.BUDGET to BudgetWidget::class.java,
        WKind.BOARD to BoardWidget::class.java, WKind.DONUT to DonutWidget::class.java, WKind.HEAT to HeatWidget::class.java, WKind.FIXED to FixedWidget::class.java, WKind.GLASS to GlassWidget::class.java)

    fun refreshAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        for ((k, cls) in providers) for (id in m.getAppWidgetIds(ComponentName(c, cls))) try { update(c, m, id, k) } catch (_: Throwable) {}
        Midnight.schedule(c)
    }

    fun update(c: Context, m: AppWidgetManager, id: Int, k: WKind) {
        val o = Store.load(c); val light = BookWidget.isLight(c, o.optString("theme"))
        val op = m.getAppWidgetOptions(id)
        val port = c.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
        var w = op.getInt(if (port) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0).toFloat()
        var h = op.getInt(if (port) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).toFloat()
        if (w < 40 || h < 40) { w = k.wDp.toFloat(); h = k.hDp.toFloat() }
        val v = RemoteViews(c.packageName, R.layout.widget_img)
        v.setImageViewBitmap(R.id.img, WRender.render(c, k, w, h, o, light))
        v.setContentDescription(R.id.img, k.title(com.tong.bookkeeping.L.en(c)))
        fun pi(act: String, rq: Int) = PendingIntent.getActivity(c, id * 10 + rq, Intent(c, MainActivity::class.java).putExtra("act", act)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.h0, pi(k.top, 0))
        intArrayOf(R.id.h1, R.id.h2, R.id.h3).forEachIndexed { i, hid -> v.setOnClickPendingIntent(hid, pi(k.hot[i] ?: k.top, i + 1)) }
        m.updateAppWidget(id, v)
    }

    /** 请求固定到桌面（Android 8+，One UI 支持） */
    fun pin(c: Context, kindId: String): Boolean {
        val k = WKind.values().firstOrNull { it.id == kindId } ?: return false
        val m = AppWidgetManager.getInstance(c)
        if (android.os.Build.VERSION.SDK_INT < 26 || !m.isRequestPinAppWidgetSupported) return false
        return m.requestPinAppWidget(ComponentName(c, providers[k]!!), null, null)
    }
}
