package com.tong.bookkeeping.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.tong.bookkeeping.BgImage
import com.tong.bookkeeping.L
import org.json.JSONObject
import java.util.Locale

/** 各款小组件的绘制（与 widgets.js 同步） */
object WRender {
    val PALS = mapOf("cp" to intArrayOf(0xFF34D399.toInt(), 0xFFA3E635.toInt(), 0xFFFBBF24.toInt()), "bp" to intArrayOf(0xFF4F8BFF.toInt(), 0xFF7B5CFF.toInt(), 0xFFC04DFF.toInt()),
        "mint" to intArrayOf(0xFF3FF0C0.toInt(), 0xFF22C8E6.toInt(), 0xFF4F8BFF.toInt()), "op" to intArrayOf(0xFFFFB347.toInt(), 0xFFFF6A88.toInt(), 0xFFFF3FD8.toInt()))
    private val CAT_EN = mapOf("餐饮" to "Food", "交通" to "Transport", "购物" to "Shopping", "日用" to "Daily", "娱乐" to "Fun", "住房" to "Housing", "医疗" to "Medical", "通讯" to "Phone", "人情" to "Gifts", "其他" to "Other",
        "房租" to "Rent", "信用卡还款" to "Credit card", "手机分期" to "Phone plan")
    fun money(v: Double): String { val r = Math.round(v * 100) / 100.0; val s = if (Math.abs(r - Math.round(r)) < 0.005) String.format(Locale.US, "%,d", Math.round(r)) else String.format(Locale.US, "%,.2f", r).trimEnd('0'); return s }

    fun render(ctx: Context, kind: WKind, wDp: Float, hDp: Float, o: JSONObject, light: Boolean): Bitmap {
        val dens = ctx.resources.displayMetrics.density
        val s = minOf(dens, 1600f / maxOf(wDp, hDp))          // 控制位图大小（RemoteViews 有内存上限）
        val bm = Bitmap.createBitmap(maxOf(1, (wDp * s).toInt()), maxOf(1, (hDp * s).toInt()), Bitmap.Config.ARGB_8888)
        val pal = PALS[o.optString("accent", "cp")] ?: PALS["cp"]!!
        val en = L.en(ctx); fun t(zh: String, e: String) = if (en) e else zh
        fun cat(n: String) = if (en) CAT_EN[n] ?: n else n
        val bg = if (kind == WKind.GLASS && o.has("bg") && !o.isNull("bg")) BgImage.file(ctx).takeIf { it.exists() }?.let { f ->
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 4 })?.let { WPaint.blur(it, .12f) } } else null
        val p = WPaint(bm, s, light, pal, (100 - o.optInt("transp", 60)) / 100f)
        draw(p, kind, WData(o), ::t, ::cat, bg)
        return bm
    }

    fun draw(p: WPaint, k: WKind, d: WData, t: (String, String) -> String, cat: (String) -> String, bg: Bitmap?) {
        val W = p.W; val H = p.H
        when (k) {
            WKind.TODAY -> { p.glass()
                p.text(t("今日支出", "Spent today"), 14f, 22f, 11f, p.fg2)
                p.text("¥" + money(d.todayOut), 14f, 22f + minOf(30f, H * .42f), minOf(28f, H * .36f), grad = true, bold = true, maxW = W - 28)
                p.text(t("本月 ¥", "Month ¥") + money(d.monthOut), W - 14, H - 10, 10f, p.fg2, align = 2) }
            WKind.QUICK -> { p.glass(20f)
                val r = minOf(W, H) * .26f; val cx = W / 2; val cy = H * .36f
                p.c.drawCircle(cx * p.s, cy * p.s, r * p.s, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { shader = p.gradShader(cx - r, cx + r) })
                p.icon(WPaint.PLUS, cx - r * .62f, cy - r * .62f, r * 1.24f, android.graphics.Color.WHITE, 2.6f)
                val ph = H * .22f; p.round(W * .14f, H * .7f, W * .72f, ph, ph / 2, p.chip)
                p.icon(WPaint.MIC, W / 2 - ph * .4f, H * .7f + ph * .1f, ph * .8f, p.fg, 1.8f, grad = true) }
            WKind.BUDGET -> { p.glass()
                val cx = W / 2; val cy = H * .46f; val r = minOf(W, H * .9f) * .32f; val sw = r * .2f
                p.arc(cx, cy, r, 0f, 360f, sw, p.line or 0x10000000)
                val has = d.budget > 0; val pct = if (has) (d.monthOut / d.budget).toFloat() else 0f
                if (has) p.arc(cx, cy, r, -90f, 360f * minOf(1f, pct).coerceAtLeast(.01f), sw, 0, grad = true)
                if (has && pct > 1f) p.arc(cx, cy, r, -90f, 360f * minOf(1f, pct - 1f), sw * .55f, 0xFFFF5F6A.toInt())
                p.text(if (!has) t("本月支出", "Spent") else if (pct > 1) t("超支", "Over") else t("剩余", "Left"), cx, cy - r * .18f, 10f, p.fg2, align = 1)
                p.text("¥" + money(if (!has) d.monthOut else Math.abs(d.budget - d.monthOut)), cx, cy + r * .22f, minOf(18f, r * .42f), grad = true, bold = true, align = 1, maxW = r * 1.6f)
                p.text(if (has) t("预算 ¥", "Budget ¥") + money(d.budget) + " · " + (pct * 100).toInt() + "%" else t("未设置预算", "No budget set"), cx, H - 12, 10f, p.fg2, align = 1, maxW = W - 16) }
            WKind.BOARD -> { p.glass()
                p.text(t("收支看板", "Overview"), 16f, 24f, 13f, bold = true)
                val cw = (W - 32) / 3; val cols = listOf(t("今日", "Today") to (d.todayOut to d.todayIn), t("本周", "Week") to (d.weekOut to d.weekIn), t("本月", "Month") to (d.monthOut to d.monthIn))
                cols.forEachIndexed { i, (lb, v) -> val x = 16 + i * cw
                    p.text(lb, x, 46f, 10f, p.fg2); p.text("−" + money(v.first), x, 66f, 16f, grad = true, bold = true, maxW = cw - 6)
                    p.text("+" + money(v.second), x, 81f, 10f, p.pal[0], maxW = cw - 6) }
                val top = 92f; val bh = H - top - 22; val mx = maxOf(1.0, d.last7.maxOrNull() ?: 1.0); val bw = (W - 32) / 7
                val wd = if (t("a", "b") == "b") arrayOf("S", "M", "T", "W", "T", "F", "S") else arrayOf("日", "一", "二", "三", "四", "五", "六")
                for (i in 0 until 7) { val h = maxOf(2f, (d.last7[i] / mx).toFloat() * bh); val x = 16 + i * bw + bw * .28f
                    p.round(x, top + bh - h, bw * .44f, h, minOf(4f, bw * .2f), if (i == 6) p.pal[2] else 0, gradFill = i != 6)
                    p.text(wd[d.last7Dow[i]], 16 + i * bw + bw / 2, H - 9, 9f, if (i == 6) p.fg else p.fg3, align = 1) } }
            WKind.DONUT -> { p.glass()
                val wide = W > H * 1.5f; val tot = d.cats.sumOf { it.second }
                val cx = if (wide) H * .5f + 6 else W / 2; val cy = if (wide) H / 2 else H * .38f; val r = if (wide) H * .3f else minOf(W, H) * .24f; val sw = r * .36f
                val cols = intArrayOf(p.pal[0], p.pal[2], p.pal[1], if (p.light) 0x331C1A2E else 0x40FFFFFF)
                if (tot <= 0) p.arcButt(cx, cy, r, 0f, 360f, sw, p.line or 0x10000000)
                var a = -90f; val top3 = d.cats.take(3); val vals = top3.map { it.second } + listOf(tot - top3.sumOf { it.second })
                vals.forEachIndexed { i, v -> if (v > 0 && tot > 0) { val sw2 = (v / tot * 360).toFloat(); p.arcButt(cx, cy, r, a, sw2, sw, cols[i]); a += sw2 } }
                p.text("¥" + money(tot), cx, cy + 4, minOf(13f, r * .5f), bold = true, align = 1, maxW = r * 1.3f)
                val lx = if (wide) H + 8 else 14f; var ly = if (wide) 30f else H * .72f; val step = if (wide) (H - 40) / 3 else (H * .28f - 8) / 3
                if (wide) p.text(t("本月支出构成", "This month by category"), lx, 22f, 11f, p.fg2)
                if (top3.isEmpty()) p.text(t("暂无支出", "No expenses"), lx, ly + 6, 11f, p.fg2)
                top3.forEachIndexed { i, (n, v) -> val y = ly + step * i + (if (wide) 14 else 8)
                    p.c.drawCircle((lx + 4) * p.s, (y - 4) * p.s, 3.5f * p.s, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = cols[i] })
                    p.text(cat(n), lx + 12, y, if (wide) 12f else 10f, maxW = (W - lx - 12) * .5f)
                    p.text("¥" + money(v) + if (wide) " · " + Math.round(v / tot * 100) + "%" else "", W - 14, y, if (wide) 11f else 9.5f, p.fg2, align = 2) } }
            WKind.HEAT -> { p.glass()
                p.text(t("${d.year}年${d.month + 1}月", "${java.text.DateFormatSymbols(Locale.US).shortMonths[d.month]} ${d.year}"), 16f, 24f, 13f, bold = true)
                p.text(t("本月 ¥", "Month ¥") + money(d.monthOut), W - 16, 24f, 11f, p.fg2, align = 2)
                val wk = if (t("a", "b") == "b") arrayOf("M", "T", "W", "T", "F", "S", "S") else arrayOf("一", "二", "三", "四", "五", "六", "日")
                val gx = 14f; val gy = 44f; val cw = (W - 28) / 7; val rows = (d.firstDow + d.daysInMonth + 6) / 7; val ch = (H - gy - 10) / rows
                for (i in 0 until 7) p.text(wk[i], gx + cw * i + cw / 2, gy - 6, 9f, p.fg3, align = 1)
                val mx = maxOf(1.0, d.perDay.maxOrNull() ?: 1.0)
                for (day in 1..d.daysInMonth) { val idx = d.firstDow + day - 1; val x = gx + (idx % 7) * cw; val y = gy + (idx / 7) * ch
                    val v = d.perDay[day]; val tt = if (v <= 0) 0f else (0.25f + 0.75f * Math.sqrt(v / mx).toFloat())
                    val base = if (p.light) 0x141E1446 else 0x12FFFFFF
                    val col = if (tt == 0f) base else WPaint.mix(WPaint.mix(p.pal[0], p.pal[2], tt), 0, 0f).let { android.graphics.Color.argb((60 + 195 * tt).toInt(), android.graphics.Color.red(it), android.graphics.Color.green(it), android.graphics.Color.blue(it)) }
                    p.round(x + 2, y + 2, cw - 4, ch - 4, minOf(6f, ch * .25f), col)
                    if (day == d.today) p.stroke(p.rr(x + 1.5f, y + 1.5f, cw - 3, ch - 3, minOf(6f, ch * .25f)), p.fg, 1.4f)
                    p.text(day.toString(), x + cw / 2, y + ch / 2 + 3.5f, minOf(10f, ch * .38f), if (tt > .6f) android.graphics.Color.WHITE else p.fg2, align = 1, bold = day == d.today) } }
            WKind.FIXED -> { p.glass()
                p.text(t("固定支出", "Fixed expenses"), 16f, 24f, 13f, bold = true)
                p.text(t("每月 ¥", "Monthly ¥") + money(d.fixed.sumOf { it.amt }), W - 16, 24f, 11f, p.fg2, align = 2)
                val list = d.fixed.take(3); val rh = (H - 40) / 3
                if (list.isEmpty()) p.text(t("还没有固定支出", "No fixed expenses yet"), 16f, H / 2 + 8, 12f, p.fg2)
                list.forEachIndexed { i, f -> val y = 36 + rh * i
                    p.round(12f, y, W - 24, rh - 5, 12f, p.chip)
                    p.text(f.name.let(cat), 22f, y + rh / 2 + 2, 12.5f, bold = true, maxW = W * .4f)
                    val due = if (f.days <= 0) t("今天扣", "Due today") else if (f.days == 1) t("明天", "Tomorrow") else t("${f.days}天后", "in ${f.days}d")
                    val badgeW = p.text(due, W * .55f, y + rh / 2 + 2, 10.5f, if (f.days <= 3) p.pal[2] else p.pal[0], bold = f.days <= 3)
                    p.text("−¥" + money(f.amt), W - 22, y + rh / 2 + 2, 12.5f, grad = true, bold = true, align = 2) } }
            WKind.GLASS -> { p.glass(24f, glow = 1.7f, bgImg = bg)
                val bal = d.monthIn - d.monthOut
                p.text(t("本月结余", "Month balance"), 18f, 26f, 11f, p.fg2)
                p.text((if (bal < 0) "−¥" else "¥") + money(Math.abs(bal)), 18f, 26f + H * .2f, minOf(30f, H * .2f), grad = true, bold = true, maxW = W * .62f)
                p.text(t("支出 ¥", "Out ¥") + money(d.monthOut) + "   " + t("收入 ¥", "In ¥") + money(d.monthIn), W - 18, 26f, 10.5f, p.fg2, align = 2, maxW = W * .5f)
                val bt = H * 2 / 3f + 4; val bh = H / 3f - 14; val bw = (W - 36 - 16) / 3
                val ics = listOf(WPaint.PLUS to t("记一笔", "Add"), WPaint.MIC to t("语音", "Voice"), WPaint.SCAN to t("截图", "Scan"))
                ics.forEachIndexed { i, (ic, lb) -> val x = 18 + i * (bw + 8)
                    p.round(x, bt, bw, bh, bh / 2, if (i == 0) 0 else p.chip, gradFill = i == 0)
                    if (i != 0) p.stroke(p.rr(x, bt, bw, bh, bh / 2), if (p.light) 0xCCFFFFFF.toInt() else 0x33FFFFFF, 1f)
                    val isz = minOf(18f, bh * .5f); val tw = isz + 4 + lb.length * 11f * (if (lb.any { it.code > 255 }) 1f else .55f)
                    val sx = x + (bw - tw) / 2
                    p.icon(ic, sx, bt + (bh - isz) / 2, isz, if (i == 0) android.graphics.Color.WHITE else p.fg, 2f, grad = i != 0)
                    p.text(lb, sx + isz + 4, bt + bh / 2 + 4, 11f, if (i == 0) android.graphics.Color.WHITE else p.fg, bold = true) } }
        }
    }
}
