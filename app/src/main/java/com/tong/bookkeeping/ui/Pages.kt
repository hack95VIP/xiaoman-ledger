package com.tong.bookkeeping.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.bookkeeping.*
import com.tong.bookkeeping.widget.WKind
import com.tong.bookkeeping.widget.WRender
import org.json.JSONObject
import java.util.Calendar

private val WDZ = "日一二三四五六"; private val WDE = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
val MOE = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
fun dayLabel(k: String): String { val c = Book.calOf(Book.parseKey(k)); val w = c.get(Calendar.DAY_OF_WEEK) - 1
    return if (I18n.en) "${WDE[w]}, ${MOE[c.get(Calendar.MONTH)]} ${c.get(Calendar.DAY_OF_MONTH)}" else "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日 周${WDZ[w]}" }
fun monLabel(y: Int, m: Int) = if (I18n.en) "${MOE[m]} $y" else "${y}年${m + 1}月"
fun monShort(m: Int) = if (I18n.en) MOE[m] else "${m + 1}月"
fun mdhm(ts: Long): String { val c = Book.calOf(ts); val hm = Book.pad(c.get(Calendar.HOUR_OF_DAY)) + ":" + Book.pad(c.get(Calendar.MINUTE))
    return (if (I18n.en) "${MOE[c.get(Calendar.MONTH)]} ${c.get(Calendar.DAY_OF_MONTH)} " else "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日 ") + hm }
fun ttype(t: String) = if (t == "in") T("收入") else T("支出")
val m = Book::m


@Composable fun DateNav(label: String?, big: Boolean = false, onNav: (Int) -> Unit) {
    val th = LocalTh.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(th.chip).tap { onNav(-1) }, contentAlignment = Alignment.Center) { Icon("l", 16.dp, th.fg) }
        if (label != null) Txt(label, if (big) 16.sp else 13.sp, th.fg, if (big) FontWeight.SemiBold else FontWeight.Medium, Modifier.padding(horizontal = 10.dp).tap { onNav(0) })
        else Spacer(Modifier.width(6.dp))
        Box(Modifier.size(32.dp).clip(CircleShape).background(th.chip).tap { onNav(1) }, contentAlignment = Alignment.Center) { Icon("r", 16.dp, th.fg) }
    }
}

// ================= 首页 =================
@Composable fun HomePage() {
    Book.rev
    val th = LocalTh.current
    val sel = Ui.sel; val today = sel == Book.todayKey()
    val rs = Book.dayRecs(sel); val o = Book.sumOf(rs, "out"); val i = Book.sumOf(rs, "in")
    val c = Book.calOf(Book.parseKey(sel)); val ms = Book.sumOf(Book.monthRecs(c.get(Calendar.YEAR), c.get(Calendar.MONTH)), "out")
    val budget = Book.D.optDouble("budget", 0.0)
    Card {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(if (today) T("今日") else dayLabel(sel), 15.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            DateNav(if (today) dayLabel(sel) else T("今天")) { n -> if (n == 0) { if (!today) Ui.sel = Book.todayKey() } else Ui.sel = Book.key(Book.calOf(Book.parseKey(sel)).apply { add(Calendar.DAY_OF_MONTH, n) }.timeInMillis) }
        }
        Txt(T("支出"), 12.sp, th.sub)
        Row(verticalAlignment = Alignment.Bottom) {
            Txt("¥", 20.sp, th.sub, FontWeight.SemiBold, Modifier.padding(bottom = 6.dp, end = 3.dp))
            Txt(m(o), 40.sp, weight = FontWeight.Bold, brush = th.gradH)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.weight(1f)) { Txt(T("收入"), 12.sp, th.sub); Txt("¥" + m(i), 17.sp, th.inc, FontWeight.SemiBold) }
            Column(Modifier.weight(1f)) { Txt(T("结余"), 12.sp, th.sub); Txt((if (i - o < 0) "−" else "") + "¥" + m(Math.abs(i - o)), 17.sp, if (i - o >= 0) th.inc else th.out, FontWeight.SemiBold) }
        }
        Spacer(Modifier.height(12.dp))
        if (budget > 0) {
            val p = ms / budget
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Txt(T("{0}月已花", if (I18n.en) MOE[c.get(Calendar.MONTH)] else "${c.get(Calendar.MONTH) + 1}") + " ¥" + m(ms) + " / " + T("预算 ¥{0}", m(budget)), 12.sp, th.sub, modifier = Modifier.weight(1f), maxLines = 1)
                Txt(if (p > 1) T("超支 ¥{0}", m(ms - budget)) else T("剩余 ¥{0}", m(budget - ms)), 12.sp, if (p > 1) th.out else th.sub)
            }
            Bar(p.toFloat(), p > 1)
        } else Row(Modifier.fillMaxWidth()) {
            Txt(T("{0}月已花", if (I18n.en) MOE[c.get(Calendar.MONTH)] else "${c.get(Calendar.MONTH) + 1}") + " ¥" + m(ms), 12.sp, th.sub, modifier = Modifier.weight(1f))
            Txt(T("设置预算 ›"), 12.sp, th.pal.a, FontWeight.Medium, Modifier.tap { openBudget() })
        }
    }
    // 一键记账
    Card {
        H3(T("一键记账"))
        val ps = Book.presets()
        ps.forEachIndexed { idx, p ->
            val t = p.optString("t", "out"); val a = Book.amt(p)
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                CatIcon(Book.icOf(t, p.optString("cat")))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp).tap { openPreset(idx) }) {
                    Txt(tc(p.optString("name")) + "  ✎", 15.sp, weight = FontWeight.Medium, maxLines = 1)
                    Txt(tc(p.optString("cat")) + " · " + ttype(t), 12.sp, th.sub, maxLines = 1)
                }
                val stp = { v: Double -> if (v >= 100) 10.0 else if (v >= 20) 5.0 else 1.0 }
                MiniText("−") { p.put("amt", Math.max(0.0, Book.r2(a - stp(a - .01)))); Book.save() }
                Txt((if (t == "in") "+" else "−") + m(a), 15.sp, if (t == "in") th.inc else th.out, FontWeight.SemiBold, Modifier.widthIn(min = 52.dp), align = TextAlign.Center)
                MiniText("+") { p.put("amt", Book.r2(a + stp(a))); Book.save() }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(36.dp).clip(CircleShape).background(th.gradH).tap {
                    if (a <= 0) { Ui.toast(T("金额为 0")); return@tap }
                    val r = JSONObject().put("id", Book.uid()).put("t", t).put("amt", a).put("cat", p.optString("cat")).put("note", if (p.optString("name") == p.optString("cat")) "" else p.optString("name")).put("ts", Book.tsFor(Ui.sel))
                    Book.recsArr().put(r); Book.save(); Ui.toast(T("已记 {0} {1}", tc(p.optString("name")), (if (t == "in") "+" else "−") + "¥" + m(a)))
                }, contentAlignment = Alignment.Center) { Icon("ok", 18.dp, Color(0xFF0B1410)) }
            }
        }
        AddRow(T("添加快捷项")) { openPreset(-1) }
    }
    FixedCard()
}

@Composable fun MiniText(s: String, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(Modifier.size(30.dp).clip(CircleShape).background(th.chip).tap(onClick = onClick), contentAlignment = Alignment.Center) { Txt(s, 17.sp, th.fg, FontWeight.Medium) }
}
@Composable fun AddRow(s: String, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(44.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, th.line, RoundedCornerShape(14.dp)).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        Txt("＋ $s", 14.sp, th.sub, FontWeight.Medium)
    }
}

@Composable fun FixedCard() {
    Book.rev
    val th = LocalTh.current
    val now = Calendar.getInstance(); val ym = Book.ymOf(now.timeInMillis); val fs = Book.fixed()
    Card {
        H3(T("固定支出")) { Txt(T("每月 ¥{0}", m(fs.sumOf { Book.amt(it) })), 12.sp, th.sub) }
        fs.forEachIndexed { i, f ->
            val done = Book.fDone(f, ym); val due = Book.fDue(f, now)
            val dl = ((Book.cal(due.get(Calendar.YEAR), due.get(Calendar.MONTH), due.get(Calendar.DAY_OF_MONTH)) - Book.cal(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))) / 86_400_000L).toInt()
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                CatIcon(Book.icOf("out", f.optString("cat")))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp).tap { openFixedEdit(i) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(tc(f.optString("name")), 15.sp, weight = FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f, false))
                        val stt = if (done) T("本月已扣") else if (dl > 0) T("待扣 {0}天后", dl) else if (dl == 0) T("今天扣") else T("待扣")
                        Txt(stt, 11.sp, if (done) th.inc else th.sub, modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(6.dp)).background(th.chip).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Txt("−¥" + m(Book.amt(f)) + " · " + T("每月{0}号", f.optInt("day", 1)), 12.sp, th.sub)
                }
                // 手动 / 自动
                val auto = f.optBoolean("auto")
                Row(Modifier.clip(RoundedCornerShape(12.dp)).background(th.chip).padding(3.dp).tap {
                    f.put("auto", !auto); Book.save()
                    Ui.toast(if (!auto) T("已开启自动：每月{0}号 {1} 自动记「{2}」", f.optInt("day", 1), f.optString("time", "09:00"), tc(f.optString("name"))) else T("已切换为手动"))
                    if (!auto) Ui.host.checkExact()
                }, verticalAlignment = Alignment.CenterVertically) {
                    listOf(false to T("手动"), true to T("自动")).forEach { (k, n) ->
                        Txt(n, 11.sp, if (k == auto) Color(0xFF0B1410) else th.sub, FontWeight.Medium, Modifier.clip(RoundedCornerShape(9.dp)).then(if (k == auto) Modifier.background(th.gradH) else Modifier).padding(horizontal = 7.dp, vertical = 4.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(36.dp).clip(CircleShape).then(if (done) Modifier.background(th.chip) else Modifier.background(th.gradH)).tap {
                    if (Book.fDone(f, ym)) { Ui.toast(T("「{0}」本月已扣", tc(f.optString("name")))); return@tap }
                    Book.recsArr().put(JSONObject().put("id", Book.uid()).put("t", "out").put("amt", Book.amt(f)).put("cat", f.optString("cat")).put("note", f.optString("name"))
                        .put("ts", System.currentTimeMillis()).put("fid", f.optString("id")).put("ym", ym).put("fixed", true))
                    Book.save(); Ui.toast(T("已记 {0} {1}", tc(f.optString("name")), "−¥" + m(Book.amt(f))))
                }, contentAlignment = Alignment.Center) { Icon("ok", 18.dp, if (done) th.inc else Color(0xFF0B1410)) }
            }
        }
        AddRow(T("添加固定支出")) { openFixedEdit(-1) }
    }
}

// ================= 账单 =================
@Composable fun CalPage() {
    Book.rev
    val th = LocalTh.current
    val y = Ui.calY; val mo = Ui.calM
    val first = Calendar.getInstance().apply { clear(); set(y, mo, 1) }
    val off = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; val n = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val mr = Book.monthRecs(y, mo); val by = HashMap<String, Double>()
    mr.forEach { r -> val k = Book.key(Book.ts(r)); by[k] = (by[k] ?: 0.0) + (if (r.optString("t") == "in") 1 else -1) * Book.amt(r) }
    val tk = Book.todayKey(); val o = Book.sumOf(mr, "out"); val i = Book.sumOf(mr, "in")
    Card {
        Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
            DateNav(monLabel(y, mo), true) { d -> if (d != 0) { val c = Calendar.getInstance().apply { clear(); set(y, mo + d, 1) }; Ui.calY = c.get(Calendar.YEAR); Ui.calM = c.get(Calendar.MONTH) } }
        }
        val wk = if (I18n.en) listOf("M", "T", "W", "T", "F", "S", "S") else "一二三四五六日".map { it.toString() }
        Row(Modifier.fillMaxWidth()) { wk.forEach { Txt(it, 12.sp, th.sub, modifier = Modifier.weight(1f), align = TextAlign.Center) } }
        Spacer(Modifier.height(6.dp))
        val cells = List(off) { 0 } + (1..n).toList()
        cells.chunked(7).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { d ->
                    if (d == 0) Spacer(Modifier.weight(1f).height(50.dp)) else {
                        val k = "$y-${Book.pad(mo + 1)}-${Book.pad(d)}"; val v = by[k]; val s = k == Ui.sel
                        Column(Modifier.weight(1f).height(50.dp).padding(2.dp).clip(RoundedCornerShape(12.dp))
                            .then(if (s) Modifier.background(th.pal.a.copy(alpha = 0.22f)).border(1.dp, th.pal.a.copy(alpha = 0.7f), RoundedCornerShape(12.dp)) else if (k == tk) Modifier.background(th.chip) else Modifier)
                            .tap { Ui.sel = k }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Txt("$d", 14.sp, th.fg, if (k == tk) FontWeight.Bold else FontWeight.Normal)
                            Txt(if (v == null) " " else (if (v > 0) "+" else if (v < 0) "−" else "") + m(Math.abs(v)), 9.sp, if (v != null && v > 0) th.inc else th.out, maxLines = 1)
                        }
                    }
                }
                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            listOf(Triple(T("支出"), "¥" + m(o), th.out), Triple(T("收入"), "¥" + m(i), th.inc), Triple(T("结余"), (if (i - o < 0) "−" else "") + "¥" + m(Math.abs(i - o)), th.fg)).forEach { (a, b, cl) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(a, 12.sp, th.sub); Txt(b, 15.sp, cl, FontWeight.SemiBold, maxLines = 1) }
            }
        }
    }
    val rs = Book.dayRecs(Ui.sel)
    Card {
        H3(dayLabel(Ui.sel)) { Txt(T("支出") + " ¥" + m(Book.sumOf(rs, "out")) + " · " + T("收入") + " ¥" + m(Book.sumOf(rs, "in")), 12.sp, th.sub, maxLines = 1) }
        if (rs.isEmpty()) Empty(T("这天没有记录")) else rs.forEach { RecRow(it) }
    }
}

@Composable fun RecRow(r: JSONObject) {
    Book.rev // 记录对象是原地修改的：订阅数据变化，编辑后列表立即刷新
    val th = LocalTh.current; val t = r.optString("t"); val c = Book.calOf(Book.ts(r))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).tap { openEntry(r) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CatIcon(Book.icOf(t, r.optString("cat")))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(tc(r.optString("note").ifEmpty { r.optString("cat") }), 15.sp, weight = FontWeight.Medium, maxLines = 1, modifier = Modifier.weight(1f, false))
                if (r.optBoolean("fixed")) Txt(T("固定"), 10.sp, th.pal.a, modifier = Modifier.padding(start = 6.dp).border(1.dp, th.pal.a.copy(alpha = 0.6f), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
            }
            Txt(tc(r.optString("cat")) + " · " + Book.pad(c.get(Calendar.HOUR_OF_DAY)) + ":" + Book.pad(c.get(Calendar.MINUTE)), 12.sp, th.sub)
        }
        Txt((if (t == "in") "+" else "−") + m(Book.amt(r)), 16.sp, if (t == "in") th.inc else th.out, FontWeight.SemiBold)
    }
}

// ================= 统计 =================
@Composable fun StatsPage() {
    Book.rev
    val th = LocalTh.current
    val isM = Ui.statMode == "month"; val Y = Ui.statY; val M = Ui.statM
    val rs = if (isM) Book.monthRecs(Y, M) else Book.inRange(Book.cal(Y, 0, 1), Book.cal(Y + 1, 0, 1))
    val o = Book.sumOf(rs, "out"); val i = Book.sumOf(rs, "in")
    val by = LinkedHashMap<String, Double>(); rs.filter { it.optString("t") == "out" }.forEach { by[it.optString("cat")] = (by[it.optString("cat")] ?: 0.0) + Book.amt(it) }
    val cs = by.entries.sortedByDescending { it.value }
    val pal = th.chart
    Seg(listOf("month" to T("月"), "year" to T("年")), Ui.statMode) { k ->
        Ui.statMode = k; val n = Calendar.getInstance(); Ui.statY = n.get(Calendar.YEAR); Ui.statM = n.get(Calendar.MONTH)
    }
    Card {
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
            DateNav(if (isM) monLabel(Y, M) else if (I18n.en) "$Y" else "${Y}年", true) { d ->
                if (d != 0) { if (isM) { val c = Calendar.getInstance().apply { clear(); set(Y, M + d, 1) }; Ui.statY = c.get(Calendar.YEAR); Ui.statM = c.get(Calendar.MONTH) } else Ui.statY = Y + d }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(Triple(m(o), T("支出"), th.out), Triple(m(i), T("收入"), th.inc), Triple((if (i - o < 0) "−" else "") + m(Math.abs(i - o)), T("结余"), th.fg)).forEach { (a, b, cl) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(a, 19.sp, cl, FontWeight.Bold, maxLines = 1); Txt(b, 12.sp, th.sub) }
            }
        }
        val days = if (isM) Calendar.getInstance().apply { clear(); set(Y, M, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH) else if (Y % 4 != 0) 365 else 366
        Txt(T("日均支出") + " ¥" + m(o / days) + if (!isM) " · " + T("月均") + " ¥" + m(o / 12) else "", 12.sp, th.sub, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), align = TextAlign.Center)
    }
    Card {
        H3(T("支出构成"))
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(170.dp)) {
                val sw = 26.dp.toPx(); val r = Size(size.width - sw, size.height - sw); val tl = Offset(sw / 2, sw / 2)
                if (cs.isEmpty()) drawArc(th.line, 0f, 360f, false, tl, r, style = Stroke(sw))
                var acc = -90f
                cs.forEachIndexed { k, e -> val sweep = (e.value / o * 360).toFloat(); drawArc(pal[k % pal.size], acc, sweep - if (cs.size > 1) 1.2f else 0f, false, tl, r, style = Stroke(sw)); acc += sweep }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(T("总支出"), 12.sp, th.sub); Txt("¥" + m(o), 18.sp, weight = FontWeight.Bold) }
        }
        if (cs.isEmpty()) Empty(T("暂无支出")) else cs.forEachIndexed { k, e ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                CatIcon(Book.icOf("out", e.key), 34.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Row { Txt(tc(e.key), 14.sp, modifier = Modifier.weight(1f)); Txt("¥" + m(e.value) + " · " + String.format(java.util.Locale.US, "%.1f", e.value / o * 100) + "%", 12.sp, th.sub) }
                    Spacer(Modifier.height(5.dp))
                    Bar((e.value / cs[0].value).toFloat(), brush = Brush.horizontalGradient(listOf(pal[k % pal.size], pal[(k + 1) % pal.size])))
                }
            }
        }
    }
    Card {
        H3(if (isM) T("每日趋势") else T("每月趋势")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(th.out)); Txt(" " + T("支出") + "  ", 11.sp, th.sub)
                Box(Modifier.size(8.dp).clip(CircleShape).background(th.inc)); Txt(" " + T("收入"), 11.sp, th.sub)
            }
        }
        val buckets = if (isM) { val n = Calendar.getInstance().apply { clear(); set(Y, M, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH); (1..n).map { d -> Triple(Book.cal(Y, M, d), Book.cal(Y, M, d + 1), if (d % 5 == 1) "$d" else "") } }
            else (0..11).map { k -> Triple(Book.cal(Y, k, 1), Book.cal(Y, k + 1, 1), if (I18n.en) MOE[k].take(1) else "${k + 1}") }
        val bv = buckets.map { (a, b, _) -> val x = rs.filter { Book.ts(it) in a until b }; Book.sumOf(x, "out") to Book.sumOf(x, "in") }
        val mx = maxOf(1.0, bv.maxOfOrNull { maxOf(it.first, it.second) } ?: 1.0)
        Row(Modifier.fillMaxWidth().height(130.dp), verticalAlignment = Alignment.Bottom) {
            buckets.forEachIndexed { k, b ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        Box(Modifier.width(if (isM) 3.dp else 8.dp).fillMaxHeight((bv[k].first / mx).toFloat().coerceAtLeast(0.005f)).clip(RoundedCornerShape(2.dp)).background(th.out))
                        Box(Modifier.width(if (isM) 3.dp else 8.dp).fillMaxHeight((bv[k].second / mx).toFloat().coerceAtLeast(0.005f)).clip(RoundedCornerShape(2.dp)).background(th.inc))
                    }
                    Txt(b.third.ifEmpty { " " }, 9.sp, th.sub, maxLines = 1)
                }
            }
        }
    }
    if (isM) Btn(T("分享海报")) { openPoster(Y, M) }
}

// ================= 我的 =================
@Composable fun MePage() {
    Book.rev
    val th = LocalTh.current
    val recs = Book.recs(); val days = recs.map { Book.key(Book.ts(it)) }.toSet().size
    val now = Calendar.getInstance(); val mr = Book.monthRecs(now.get(Calendar.YEAR), now.get(Calendar.MONTH)); val bal = Book.sumOf(mr, "in") - Book.sumOf(mr, "out")
    val nick = Book.D.optString("nick")
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(60, nick) { openAvatar() }
            Column(Modifier.weight(1f).padding(start = 14.dp).tap { openNick() }) {
                Txt(nick.ifEmpty { T("点击设置昵称") } + "  ✎", 18.sp, weight = FontWeight.SemiBold, maxLines = 1)
                Txt(T("本地账本 · 数据仅保存在本机"), 12.sp, th.sub)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
            listOf("$days" to T("记账天数"), "${recs.size}" to T("交易笔数"), ((if (bal < 0) "−" else "") + m(Math.abs(bal))) to T("本月结余")).forEach { (a, b) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Txt(a, 19.sp, weight = FontWeight.Bold); Txt(b, 12.sp, th.sub) }
            }
        }
    }
    val G = listOf(Triple("cat", "分类", "grid"), Triple("bud", "预算", "target"), Triple("fx", "固定支出", "repeat"), Triple("pre", "一键记账", "bolt"), Triple("imp", "导入", "imp"), Triple("exp", "导出", "exp"), Triple("bak", "备份", "cloud"), Triple("poster", "分享海报", "poster"))
    Card(pad = 10.dp) {
        G.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (k, n, ic) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).tap { meAct(k) }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box { CatIcon(ic, 44.dp); }
                        Txt(T(n), 12.sp, th.fg, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
                    }
                }
            }
        }
    }
    val lang = Book.D.optString("lang", "system")
    val LI = listOf(Triple("auto", "自动记账", "auto") to T("语音 · 截图"), Triple("wg", "桌面组件", "widget") to T("{0} 款", WKind.values().size), Triple("th", "主题外观", "palette") to "",
        Triple("lang", "语言 / Language", "globe") to (if (lang == "system") T("跟随系统") else if (lang == "en") "English" else "简体中文"), Triple("about", "关于", "info") to "v" + BuildConfigLite.VER)
    Card(pad = 6.dp) {
        LI.forEach { (a, v) -> val (k, n, ic) = a
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).tap { meAct(k) }.padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ic, 22.dp, brush = th.grad); Txt(T(n), 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); Txt(v, 13.sp, th.sub); Icon("r", 16.dp, th.sub)
            }
        }
    }
}
object BuildConfigLite { const val VER = "2.0.1" }

@Composable fun Avatar(sizeDp: Int, nick: String, onClick: () -> Unit) {
    val th = LocalTh.current
    val bm = remember(Ui.avRev, Book.rev) { if (Book.D.optBoolean("avatar") || Book.D.optInt("avatar", 0) != 0) Ui.host.avatarBitmap() else null }
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(th.grad).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        if (bm != null) Image(bm.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else if (nick.isNotBlank()) Txt(nick.trim().take(1), (sizeDp * 0.42f).sp, Color(0xFF0B1410), FontWeight.Bold)
        else Icon("user", (sizeDp * 0.5f).dp, Color(0xFF0B1410))
    }
}

fun meAct(k: String) {
    when (k) {
        "cat" -> openCatMgr("out"); "bud" -> openBudget(); "fx" -> openFixedMgr(); "pre" -> openPresetMgr()
        "imp" -> Ui.host.restore(); "exp" -> exportCsv(); "bak" -> backup(); "poster" -> { val n = Calendar.getInstance(); openPoster(n.get(Calendar.YEAR), n.get(Calendar.MONTH)) }
        "auto" -> openAutoInfo(); "wg" -> Ui.go("wg"); "th" -> Ui.go("theme"); "lang" -> openLang(); "about" -> openAbout()
    }
}
fun exportCsv() {
    val rows = mutableListOf(listOf(T("日期"), T("时间"), T("类型"), T("分类"), T("金额"), T("备注"), T("固定")).joinToString(","))
    Book.recs().sortedBy { Book.ts(it) }.forEach { r -> val c = Book.calOf(Book.ts(r))
        rows.add(listOf(Book.key(Book.ts(r)), Book.pad(c.get(Calendar.HOUR_OF_DAY)) + ":" + Book.pad(c.get(Calendar.MINUTE)), ttype(r.optString("t")), tc(r.optString("cat")),
            Book.amt(r).let { if (it == Math.floor(it)) it.toLong().toString() else it.toString() }, "\"" + r.optString("note").replace("\"", "\"\"") + "\"", if (r.optBoolean("fixed")) T("是") else "").joinToString(","))
    }
    Ui.host.exportFile("$APP_FILE-${Book.todayKey()}.csv", "text/csv", rows.joinToString("\n"))
}
fun backup() = Ui.host.exportFile("$APP_FILE-backup-${Book.todayKey()}.json", "application/json", Book.D.toString(1))

// ================= 主题外观 =================
@Composable fun ThemePage() {
    Book.rev
    val th = LocalTh.current
    val D = Book.D
    Card { H3(T("外观模式")); Seg(listOf("light" to T("浅色"), "dark" to T("暗黑"), "system" to T("跟随系统")), D.optString("theme", "dark")) { D.put("theme", it); Book.save() } }
    Card {
        H3(T("主题色"))
        Row(Modifier.fillMaxWidth()) {
            PALS.forEach { p ->
                val on = D.optString("accent", "cp") == p.key
                Column(Modifier.weight(1f).tap { D.put("accent", p.key); Book.save() }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(p.a, p.b, p.c))).border(if (on) 3.dp else 0.dp, if (on) th.fg else Color.Transparent, CircleShape), contentAlignment = Alignment.TopEnd) {}
                    Txt(T(p.name), 12.sp, if (on) th.fg else th.sub, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    Card {
        H3(T("模块透明度"))
        Box(Modifier.fillMaxWidth().height(70.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(th.pal.a, th.pal.c, th.pal.b))), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth(0.7f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(th.card).border(1.dp, th.line, RoundedCornerShape(14.dp)))
        }
        Spacer(Modifier.height(8.dp))
        var tv by remember { mutableIntStateOf(D.optInt("transp", 60)) }
        SafeSlider(tv, 0..100, { tv = it; D.put("transp", it); Book.rev++ }, { Book.save() })
    }
    Card {
        H3(T("背景图片"))
        val custom = D.has("bg") && !D.isNull("bg")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tap { Ui.host.pickBg() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(T("从相册选择"), 15.sp); Spacer(Modifier.weight(1f)); Txt(if (custom) T("已自定义") else T("默认"), 13.sp, th.sub); Icon("r", 16.dp, th.sub)
        }
        if (custom) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tap { D.put("bg", JSONObject.NULL); Book.save(); com.tong.bookkeeping.BgImage.file(Book.app).delete(); Ui.toast(T("已恢复默认背景")) }.padding(vertical = 10.dp)) {
            Txt(T("恢复默认背景"), 15.sp, th.out)
        }
        var dim by remember { mutableIntStateOf(if (D.has("bgDim") && !D.isNull("bgDim")) D.optInt("bgDim", 25) else 25) }
        var bl by remember { mutableIntStateOf(D.optInt("bgBlur", 0)) }
        Txt(T("背景变暗"), 13.sp, th.sub, modifier = Modifier.padding(top = 8.dp))
        SafeSlider(dim, 0..80, { dim = it; D.put("bgDim", it); Book.rev++ }, { Book.save() })
        Txt(T("背景模糊"), 13.sp, th.sub, modifier = Modifier.padding(top = 4.dp))
        SafeSlider(bl, 0..20, { bl = it; D.put("bgBlur", it); Book.rev++ }, { Book.save() }, "px")
    }
    Card { H3(T("字体大小")); Seg(listOf("std" to T("标准"), "lg" to T("大")), D.optString("font", "std")) { D.put("font", it); Book.save() } }
    Card {
        H3(T("液态玻璃"))
        Txt(if (GlassCaps.agsl) T("本设备支持液态玻璃（AGSL）") else T("本设备系统低于 Android 13，玻璃以磨砂效果显示"), 13.sp, th.sub, lh = 20.sp)
    }
}

// ================= 桌面组件 =================
@Composable fun WidgetPage() {
    Book.rev
    val th = LocalTh.current; val ctx = LocalContext.current
    WKind.values().forEach { k ->
        val bm = remember(k, Book.rev, th.dark) { try { WRender.render(ctx, k, k.wDp.toFloat(), k.hDp.toFloat(), Book.D, !th.dark) } catch (_: Throwable) { null } }
        Card {
            H3(k.title(I18n.en) + "  " + "${k.wDp / 85}×${k.hDp / 85}".let { if (k == WKind.TODAY) "2×1" else if (k == WKind.QUICK) "1×1" else if (k == WKind.HEAT) "4×3" else it })
            if (bm != null) Image(bm.asImageBitmap(), null, Modifier.fillMaxWidth(if (k.wDp < 200) 0.5f else 1f).align(Alignment.CenterHorizontally).aspectRatio(k.wDp.toFloat() / k.hDp))
            Spacer(Modifier.height(10.dp))
            Btn2(T("添加到桌面"), Modifier.fillMaxWidth()) {
                if (!Ui.host.pinWidget(k.id)) Ui.toast(T("当前启动器不支持一键添加，请长按桌面 › 小组件 › 小满记账"))
            }
        }
    }
}
