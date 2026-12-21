package com.tong.bookkeeping

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import com.tong.bookkeeping.widget.BaseWidget
import com.tong.bookkeeping.widget.WKind
import com.tong.bookkeeping.widget.WidgetHub

/** 免费「今日支出」2×1。保留原类名，已放到桌面的小组件升级后继续有效。 */
class BookWidget : BaseWidget() {
    override val kind = WKind.TODAY
    companion object {
        fun isLight(c: Context, th: String) = th == "light" || (th == "system" && (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES)
        fun refreshAll(c: Context) = WidgetHub.refreshAll(c)
    }
}
