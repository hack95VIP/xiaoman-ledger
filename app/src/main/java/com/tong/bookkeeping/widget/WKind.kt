package com.tong.bookkeeping.widget

/** 小组件种类。hot = 底部三个热区对应的动作（null 表示与顶部相同：打开 App） */
enum class WKind(val id: String, val zh: String, val en: String, val wDp: Int, val hDp: Int, val hot: Array<String?>, val top: String = "open") {
    TODAY("today", "今日支出", "Spent today", 180, 90, arrayOf(null, null, "add")),
    QUICK("quick", "快速记账", "Quick add", 90, 90, arrayOf("voice", "voice", "voice"), "add"),
    BUDGET("budget", "本月预算", "Monthly budget", 170, 170, arrayOf(null, null, null)),
    BOARD("board", "收支看板", "Overview", 340, 170, arrayOf(null, null, null)),
    DONUT("donut", "分类环形图", "Category donut", 170, 170, arrayOf(null, null, null), "stats"),
    HEAT("heat", "日历热力", "Spending heatmap", 340, 260, arrayOf(null, null, null), "cal"),
    FIXED("fixed", "固定支出提醒", "Fixed expense reminder", 340, 170, arrayOf(null, null, null), "fixed"),
    GLASS("glass", "透明玻璃大卡片", "Glass card", 340, 170, arrayOf("add", "voice", "scan"));
    fun title(en: Boolean) = if (en) this.en else zh
}
