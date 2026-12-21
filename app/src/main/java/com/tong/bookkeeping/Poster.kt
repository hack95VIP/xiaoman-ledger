package com.tong.bookkeeping

import android.content.Context
import android.graphics.*
import com.tong.bookkeeping.ui.Pal
import com.tong.bookkeeping.ui.MOE
import androidx.compose.ui.graphics.toArgb

/** 月度分享海报 1080×1920（原生绘制） */
object Poster {
    fun make(c: Context, y: Int, mo: Int, pal: Pal): Bitmap {
        val W = 1080; val H = 1920
        val bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val cv = Canvas(bm)
        val a = pal.a.toArgb(); val b = pal.b.toArgb(); val cc = pal.c.toArgb()
        cv.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFF07110E.toInt(), 0xFF0B0F14.toInt(), Shader.TileMode.CLAMP) })
        fun blob(x: Float, yy: Float, r: Float, col: Int) = cv.drawCircle(x, yy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, yy, r, intArrayOf(col and 0x00FFFFFF or (0x88 shl 24), col and 0x00FFFFFF), null, Shader.TileMode.CLAMP) })
        blob(100f, 260f, 800f, a); blob(1000f, 700f, 700f, cc); blob(250f, 1500f, 800f, b)
        val en = I18n.en
        fun tp(size: Float, col: Int = Color.WHITE, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; color = col; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
        val grad = LinearGradient(80f, 0f, 1000f, 0f, intArrayOf(a, b, cc), null, Shader.TileMode.CLAMP)
        cv.drawText(appName(), 80f, 190f, tp(56f, Color.WHITE, true))
        cv.drawText(if (en) "${MOE[mo]} $y" else "${y}年${mo + 1}月", 80f, 270f, tp(40f, 0xB3FFFFFF.toInt()))
        // 玻璃卡
        fun card(t: Float, h: Float) { val r = RectF(60f, t, W - 60f, t + h)
            cv.drawRoundRect(r, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2EFFFFFF })
            cv.drawRoundRect(r, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; shader = LinearGradient(r.left, r.top, r.right, r.bottom, 0x99FFFFFF.toInt(), 0x1AFFFFFF, Shader.TileMode.CLAMP) }) }
        val rs = Book.monthRecs(y, mo); val o = Book.sumOf(rs, "out"); val i = Book.sumOf(rs, "in")
        card(340f, 420f)
        cv.drawText(T("本月支出"), 120f, 440f, tp(38f, 0xB3FFFFFF.toInt()))
        cv.drawText("¥" + Book.m(o), 120f, 580f, tp(120f, Color.WHITE, true).apply { shader = grad })
        cv.drawText(T("收入") + "  ¥" + Book.m(i), 120f, 690f, tp(40f, 0xFF4ADE9B.toInt(), true))
        cv.drawText(T("结余") + "  " + (if (i - o < 0) "−" else "") + "¥" + Book.m(Math.abs(i - o)), 560f, 690f, tp(40f, Color.WHITE, true))
        val by = LinkedHashMap<String, Double>(); rs.filter { it.optString("t") == "out" }.forEach { by[it.optString("cat")] = (by[it.optString("cat")] ?: 0.0) + Book.amt(it) }
        val cs = by.entries.sortedByDescending { it.value }.take(6)
        card(800f, 860f)
        cv.drawText(T("支出构成"), 120f, 900f, tp(44f, Color.WHITE, true))
        if (cs.isEmpty()) cv.drawText(T("暂无支出"), 120f, 1000f, tp(38f, 0x99FFFFFF.toInt()))
        cs.forEachIndexed { k, e -> val top = 970f + k * 112f
            cv.drawText(tc(e.key), 120f, top + 36f, tp(38f))
            val pct = String.format(java.util.Locale.US, "¥%s · %.1f%%", Book.m(e.value), e.value / o * 100)
            val pp = tp(32f, 0xB3FFFFFF.toInt()); cv.drawText(pct, W - 120f - pp.measureText(pct), top + 36f, pp)
            val bw = (W - 240f) * (e.value / cs[0].value).toFloat()
            cv.drawRoundRect(RectF(120f, top + 58f, W - 120f, top + 74f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF })
            cv.drawRoundRect(RectF(120f, top + 58f, 120f + bw, top + 74f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
        }
        val days = rs.map { Book.key(Book.ts(it)) }.toSet().size
        cv.drawText(T("本月记账 {0} 天 · {1} 笔", days, rs.size), 80f, 1760f, tp(36f, 0xB3FFFFFF.toInt()))
        cv.drawText(T("小满记账 · 记下每一笔日常"), 80f, 1830f, tp(32f, 0x80FFFFFF.toInt()))
        return bm
    }
}
