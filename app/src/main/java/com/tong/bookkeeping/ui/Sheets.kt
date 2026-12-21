package com.tong.bookkeeping.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.bookkeeping.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

@Composable private fun SheetTitle(s: String) { Txt(s, 18.sp, weight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp)) }

// ---------------- 记一笔 / 编辑 ----------------
/** r == null 新建；r 含 id 为编辑；r 含 src(voice/ocr) 为预填 */
fun openEntry(r0: JSONObject?) {
    val r = r0 ?: JSONObject().put("ts", Book.tsFor(Ui.sel).let { if (Ui.sel == Book.todayKey()) System.currentTimeMillis() else it })
    val isEdit = r.has("id")
    Ui.open("entry") {
        val th = LocalTh.current
        var t by remember { mutableStateOf(r.optString("t", "out").ifEmpty { "out" }) }
        var cat by remember { mutableStateOf(r.optString("cat").takeIf { c -> Book.cats(t).any { it.first == c } } ?: Book.cats(t).firstOrNull()?.first ?: "其他") }
        var v by remember { mutableStateOf(Book.amt(r).let { if (it > 0) Book.m(it).replace(",", "") else "" }) }
        var ts by remember { mutableLongStateOf(r.optLong("ts", System.currentTimeMillis())) }
        var note by remember { mutableStateOf(r.optString("note")) }
        var showDt by remember { mutableStateOf(false) }
        if (r.has("src")) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(12.dp)).background(th.chip).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (r.optString("src") == "voice") "mic" else "scan", 18.dp, brush = th.grad); Txt(r.optString("raw"), 13.sp, th.sub, modifier = Modifier.padding(start = 8.dp), maxLines = 2)
        }
        Seg(listOf("out" to T("支出"), "in" to T("收入")), t) { nt -> t = nt; if (Book.cats(nt).none { it.first == cat }) cat = Book.cats(nt).firstOrNull()?.first ?: "其他" }
        AmountDisplay(v, if (t == "in") th.inc else th.out)
        CatGrid(t, cat, { cat = it }) { openAddCat(t) { n -> cat = n } }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(note, { note = it }, T("备注"), Modifier.weight(1f))
            Box(Modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(if (showDt) th.pal.a.copy(alpha = 0.2f) else th.chip).border(1.dp, if (showDt) th.pal.a else th.line, RoundedCornerShape(14.dp))
                .tap { showDt = !showDt }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Txt(mdhm(ts) + " ›", 13.sp, th.fg) }
        }
        if (showDt) DateTimePicker(ts) { ts = it } else NumPad(v, { v = it }, if (isEdit) T("保存") else T("完成")) {
            val a = Book.r2(v.toDoubleOrNull() ?: 0.0)
            if (a <= 0) { Ui.toast(T("请输入金额")); return@NumPad }
            val o = if (isEdit) r else JSONObject().put("id", Book.uid())
            o.put("t", t).put("cat", cat).put("amt", a).put("note", note.trim()).put("ts", ts); o.remove("src"); o.remove("raw")
            if (!isEdit) Book.recsArr().put(o)
            Book.save(); Ui.close(); Ui.sel = Book.key(ts)
            Ui.toast((if (isEdit) T("已保存 ") else T("已记 ")) + tc(cat) + " " + (if (t == "in") "+" else "−") + "¥" + Book.m(a))
        }
        if (showDt) { Spacer(Modifier.height(10.dp)); Btn(T("确定")) { showDt = false } }
        if (isEdit) {
            Spacer(Modifier.height(10.dp))
            Btn2(T("删除这笔"), Modifier.fillMaxWidth(), red = true) {
                Ui.confirm(T("删除这笔记录？"), T("删除")) {
                    val a = Book.recsArr(); val id = r.optString("id")
                    for (i in a.length() - 1 downTo 0) if (a.optJSONObject(i)?.optString("id") == id) a.remove(i)
                    Book.save(); Ui.close(); Ui.toast(T("已删除"))
                }
            }
        }
    }
}

@Composable fun DateTimePicker(ts: Long, onChange: (Long) -> Unit) {
    val th = LocalTh.current
    val c0 = remember { Book.calOf(ts) }
    val now = Calendar.getInstance().get(Calendar.YEAR)
    val years = (now - 6..now + 1).toList()
    var y by remember { mutableIntStateOf(c0.get(Calendar.YEAR)) }; var mo by remember { mutableIntStateOf(c0.get(Calendar.MONTH)) }; var d by remember { mutableIntStateOf(c0.get(Calendar.DAY_OF_MONTH)) }
    var h by remember { mutableIntStateOf(c0.get(Calendar.HOUR_OF_DAY)) }; var mi by remember { mutableIntStateOf(c0.get(Calendar.MINUTE)) }
    val maxD = Calendar.getInstance().apply { clear(); set(y, mo, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    LaunchedEffect(y, mo, d, h, mi) { onChange(Calendar.getInstance().apply { clear(); set(y, mo, d.coerceAtMost(maxD), h, mi, 0) }.timeInMillis) }
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(T("今天") to 0, T("昨天") to -1).forEach { (n, off) ->
            Btn2(n, Modifier.weight(1f)) { val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, off) }; y = c.get(Calendar.YEAR); mo = c.get(Calendar.MONTH); d = c.get(Calendar.DAY_OF_MONTH) }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(th.chip.copy(alpha = th.chip.alpha * 0.5f)), verticalAlignment = Alignment.CenterVertically) {
        key(y, mo, d, h, mi) {}
        Drum(years.map { if (I18n.en) "$it" else "${it}年" }, years.indexOf(y).coerceAtLeast(0), Modifier.weight(1.4f)) { y = years[it] }
        Drum((1..12).map { if (I18n.en) MOE[it - 1] else "${it}月" }, mo, Modifier.weight(1f)) { mo = it }
        Drum((1..maxD).map { if (I18n.en) "$it" else "${it}日" }, (d - 1).coerceIn(0, maxD - 1), Modifier.weight(1f)) { d = it + 1 }
        Drum((0..23).map { Book.pad(it) }, h, Modifier.weight(0.9f)) { h = it }
        Txt(":", 18.sp, th.sub)
        Drum((0..59).map { Book.pad(it) }, mi, Modifier.weight(0.9f)) { mi = it }
    }
}

// ---------------- 预算 ----------------
fun openBudget() = Ui.open("budget") {
    val th = LocalTh.current
    var v by remember { mutableStateOf(Book.D.optDouble("budget", 0.0).let { if (it > 0) Book.m(it).replace(",", "") else "" }) }
    SheetTitle(T("每月预算"))
    AmountDisplay(v)
    NumPad(v, { v = it }, T("保存")) {
        val b = Book.r2(v.toDoubleOrNull() ?: 0.0); Book.D.put("budget", b); Book.save(); Ui.close()
        Ui.toast(if (b > 0) T("预算 ¥{0} ", Book.m(b)) else T("已关闭预算"))
    }
    Txt(T("设为 0 即关闭预算"), 12.sp, th.sub, modifier = Modifier.padding(top = 8.dp))
}

// ---------------- 一键记账 ----------------
fun openPreset(i: Int, fromMgr: Boolean = false) = Ui.open("preset") {
    val isNew = i < 0
    val p = if (isNew) JSONObject().put("name", "").put("cat", Book.cats("out").first().first).put("amt", 0).put("t", "out") else Book.presets()[i]
    var name by remember { mutableStateOf(p.optString("name")) }
    var t by remember { mutableStateOf(p.optString("t", "out")) }
    var cat by remember { mutableStateOf(p.optString("cat")) }
    var v by remember { mutableStateOf(Book.amt(p).let { if (it > 0) Book.m(it).replace(",", "") else "" }) }
    SheetTitle(if (isNew) T("添加快捷项") else T("编辑快捷项"))
    Field(name, { name = it }, T("名称（如 午饭）"), max = 8); Spacer(Modifier.height(10.dp))
    Seg(listOf("out" to T("支出"), "in" to T("收入")), t) { nt -> t = nt; if (Book.cats(nt).none { it.first == cat }) cat = Book.cats(nt).first().first }
    AmountDisplay(v)
    CatGrid(t, cat, { cat = it }) { openAddCat(t) { n -> cat = n } }
    Spacer(Modifier.height(6.dp))
    NumPad(v, { v = it }, T("保存")) {
        p.put("name", name.trim().ifEmpty { cat }).put("cat", cat).put("t", t).put("amt", Book.r2(v.toDoubleOrNull() ?: 0.0))
        if (isNew) Book.D.getJSONArray("presets").put(p)
        Book.save(); Ui.toast(if (isNew) T("已添加 {0}", tc(p.optString("name"))) else T("已保存")); Ui.close()
    }
    if (!isNew) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn2(T("取消"), Modifier.weight(1f)) { Ui.close() }
            Btn2(T("删除"), Modifier.weight(1f), red = true) { Ui.confirm(T("删除快捷项「{0}」？", tc(p.optString("name"))), T("删除")) { Book.D.getJSONArray("presets").remove(i); Book.save(); Ui.toast(T("已删除")); Ui.close() } }
        }
    }
}

/** 通用管理列表：上移 / 下移 / 编辑 */
@Composable private fun MgrList(arr: JSONArray, row: @Composable (JSONObject) -> Unit, onEdit: (Int) -> Unit) {
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { row(o) }
            MiniBtn("up", i > 0) { swap(arr, i, i - 1) }; Spacer(Modifier.width(6.dp))
            MiniBtn("down", i < arr.length() - 1) { swap(arr, i, i + 1) }; Spacer(Modifier.width(6.dp))
            MiniBtn("edit") { onEdit(i) }
        }
    }
}
fun swap(a: JSONArray, i: Int, j: Int) { val x = a.get(i); a.put(i, a.get(j)); a.put(j, x); Book.save() }

fun openPresetMgr() = Ui.open("presetMgr") {
    val th = LocalTh.current; Book.rev
    val arr = Book.D.getJSONArray("presets")
    SheetTitle(T("一键记账（{0} 个）", arr.length()))
    MgrList(arr, { p -> CatIcon(Book.icOf(p.optString("t"), p.optString("cat"))); Column(Modifier.padding(start = 10.dp)) { Txt(tc(p.optString("name")), 15.sp, weight = FontWeight.Medium); Txt(tc(p.optString("cat")) + " · " + (if (p.optString("t") == "in") "+" else "−") + "¥" + Book.m(Book.amt(p)), 12.sp, th.sub) } }) { openPreset(it, true) }
    Spacer(Modifier.height(12.dp)); Btn("＋ " + T("添加快捷项")) { openPreset(-1, true) }
}

// ---------------- 固定支出 ----------------
fun openFixedEdit(i: Int) = Ui.open("fixedEdit") {
    val th = LocalTh.current
    val isNew = i < 0
    val f = if (isNew) JSONObject().put("id", Book.uid()).put("name", "").put("amt", "").put("cat", if (Book.cats("out").any { it.first == "住房" }) "住房" else Book.cats("out").first().first)
        .put("day", 1).put("time", "09:00").put("note", "").put("auto", false) else Book.fixed()[i]
    var name by remember { mutableStateOf(f.optString("name")) }
    var amt by remember { mutableStateOf(if (isNew) "" else Book.m(Book.amt(f)).replace(",", "")) }
    var cat by remember { mutableStateOf(f.optString("cat")) }
    val tm = f.optString("time", "09:00").split(":")
    var day by remember { mutableIntStateOf(f.optInt("day", 1)) }
    var hh by remember { mutableIntStateOf(tm.getOrNull(0)?.toIntOrNull() ?: 9) }; var mm by remember { mutableIntStateOf(tm.getOrNull(1)?.toIntOrNull() ?: 0) }
    var note by remember { mutableStateOf(f.optString("note")) }
    SheetTitle(if (isNew) T("添加固定支出") else T("编辑固定支出"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Field(name, { name = it }, T("名称（如 房租）"), Modifier.weight(1f), max = 10); Field(amt, { amt = it }, T("金额 ¥"), Modifier.weight(0.7f), max = 10, number = true) }
    Spacer(Modifier.height(10.dp))
    CatGrid("out", cat, { cat = it }) { openAddCat("out") { n -> cat = n } }
    Txt(T("每月扣款日 · 时间"), 13.sp, th.sub, modifier = Modifier.padding(vertical = 6.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)), verticalAlignment = Alignment.CenterVertically) {
        Drum((1..31).map { Book.pad(it) }, day - 1, Modifier.weight(1f)) { day = it + 1 }; Txt(T("号"), 15.sp, th.sub, modifier = Modifier.padding(end = 10.dp))
        Drum((0..23).map { Book.pad(it) }, hh, Modifier.weight(1f)) { hh = it }; Txt(":", 18.sp, th.sub)
        Drum((0..59).map { Book.pad(it) }, mm, Modifier.weight(1f)) { mm = it }
    }
    Txt(T("日期大于当月天数时，在月末最后一天扣款"), 11.sp, th.sub, modifier = Modifier.padding(top = 6.dp))
    Spacer(Modifier.height(10.dp))
    Field(note, { note = it }, T("备注（可选）"))
    Spacer(Modifier.height(14.dp))
    Btn(T("保存")) {
        val a = Book.r2(amt.toDoubleOrNull() ?: 0.0); val n = name.trim()
        if (n.isEmpty()) { Ui.toast(T("请输入名称")); return@Btn }
        if (a <= 0) { Ui.toast(T("请输入金额")); return@Btn }
        f.put("name", n).put("amt", a).put("cat", cat).put("day", day).put("time", Book.pad(hh) + ":" + Book.pad(mm)).put("note", note.trim())
        if (isNew) Book.D.getJSONArray("fixed").put(f)
        Book.save(); if (f.optBoolean("auto")) Ui.host.checkExact(); Ui.toast(if (isNew) T("已添加 {0}", n) else T("已保存")); Ui.close()
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn2(T("取消"), Modifier.weight(1f)) { Ui.close() }
        if (!isNew) Btn2(T("删除"), Modifier.weight(1f), red = true) { Ui.confirm(T("删除固定支出「{0}」？已记的账单会保留", tc(f.optString("name"))), T("删除")) { Book.D.getJSONArray("fixed").remove(i); Book.save(); Ui.toast(T("已删除")); Ui.close() } }
    }
}
fun openFixedMgr() = Ui.open("fixedMgr") {
    val th = LocalTh.current; Book.rev
    val arr = Book.D.getJSONArray("fixed")
    SheetTitle(T("固定支出"))
    MgrList(arr, { f -> CatIcon(Book.icOf("out", f.optString("cat"))); Column(Modifier.padding(start = 10.dp)) { Txt(tc(f.optString("name")), 15.sp, weight = FontWeight.Medium); Txt("−¥" + Book.m(Book.amt(f)) + " · " + T("每月{0}号", f.optInt("day", 1)) + (if (f.optBoolean("auto")) " · " + T("自动") else ""), 12.sp, th.sub) } }) { openFixedEdit(it) }
    Spacer(Modifier.height(12.dp)); Btn("＋ " + T("添加固定支出")) { openFixedEdit(-1) }
}

// ---------------- 分类管理 ----------------
fun openCatMgr(t0: String) = Ui.open("catMgr") {
    Book.rev
    var t by remember { mutableStateOf(t0) }
    SheetTitle(T("分类管理"))
    Seg(listOf("out" to T("支出"), "in" to T("收入")), t) { t = it }
    Spacer(Modifier.height(8.dp))
    val arr = Book.catsArr(t)
    for (k in 0 until arr.length()) {
        val c = arr.getJSONArray(k)
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            CatIcon(c.optString(1)); Txt(tc(c.optString(0)), 15.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
            MiniBtn("up", k > 0) { swap(arr, k, k - 1) }; Spacer(Modifier.width(6.dp))
            MiniBtn("down", k < arr.length() - 1) { swap(arr, k, k + 1) }; Spacer(Modifier.width(6.dp))
            MiniBtn("close") {
                if (arr.length() <= 1) { Ui.toast(T("至少保留 1 个分类")); return@MiniBtn }
                Ui.confirm(T("删除分类「{0}」？已有账单保留原分类名", tc(c.optString(0))), T("删除")) { arr.remove(k); Book.save() }
            }
        }
    }
    Spacer(Modifier.height(12.dp)); Btn("＋ " + T("添加{0}分类", ttype(t))) { openAddCat(t) {} }
}
fun openAddCat(t: String, done: (String) -> Unit) = Ui.open("addCat") {
    val th = LocalTh.current
    var name by remember { mutableStateOf("") }; var ic by remember { mutableStateOf("star") }
    SheetTitle(T("新{0}分类", ttype(t)))
    Field(name, { name = it }, T("分类名称（最多 4 字）"), max = 6)
    Txt(T("选择图标"), 13.sp, th.sub, modifier = Modifier.padding(vertical = 10.dp))
    IconData.CAT_ICONS.chunked(6).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) { row.forEach { n -> Box(Modifier.weight(1f).tap { ic = n }, contentAlignment = Alignment.Center) { CatIcon(n, 42.dp, n == ic) } }; repeat(6 - row.size) { Spacer(Modifier.weight(1f)) } }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn2(T("取消"), Modifier.weight(1f)) { Ui.close() }
        Btn(T("添加"), Modifier.weight(1.4f)) {
            val n = name.trim()
            if (n.isEmpty()) { Ui.toast(T("请输入名称")); return@Btn }
            if (Book.cats(t).any { it.first == n || tc(it.first) == n }) { Ui.toast(T("分类已存在")); return@Btn }
            Book.catsArr(t).put(JSONArray().put(n).put(ic)); Book.save(); Ui.close(); Ui.toast(T("已添加 {0}", n)); done(n)
        }
    }
}

// ---------------- 我的：昵称 / 头像 / 语言 / 关于 / 自动记账 ----------------
fun openNick() = Ui.open("nick") {
    var n by remember { mutableStateOf(Book.D.optString("nick")) }
    SheetTitle(T("昵称")); Field(n, { n = it }, T("点击设置昵称"), max = 12); Spacer(Modifier.height(14.dp))
    Btn(T("保存")) { Book.D.put("nick", n.trim()); Book.save(); Ui.close(); Ui.toast(T("已保存")) }
}
fun openAvatar() = Ui.open("avatar") {
    SheetTitle(T("头像"))
    Box(Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) { Avatar(96, Book.D.optString("nick")) {} }
    Btn(T("从相册选择")) { Ui.close(); Ui.host.pickAvatar() }
    if (Book.D.optInt("avatar", 0) != 0 || Book.D.optBoolean("avatar")) {
        Spacer(Modifier.height(10.dp))
        Btn2(T("恢复默认头像"), Modifier.fillMaxWidth(), red = true) { BgImage.avatar(Book.app).delete(); Book.D.remove("avatar"); Book.save(); Ui.avRev++; Ui.close() }
    }
}
fun openLang() = Ui.open("lang") {
    SheetTitle(T("语言"))
    Seg(listOf("system" to T("跟随系统"), "zh" to "简体中文", "en" to "English"), Book.D.optString("lang", "system")) { Book.D.put("lang", it); Book.save(); Ui.close() }
}
fun openAbout() = Ui.open("about") {
    val th = LocalTh.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(androidx.compose.ui.res.painterResource(com.tong.bookkeeping.R.drawable.ic_logo), null, Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)))
        Txt(appName(), 20.sp, weight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Txt(T("版本 {0}", BuildConfigLite.VER), 13.sp, th.sub, modifier = Modifier.padding(top = 4.dp))
        Txt(T("小满记账：小得盈满，记下每一笔日常。数据只保存在本机，可在「备份」中导出。"), 13.sp, th.sub, modifier = Modifier.padding(top = 10.dp), align = TextAlign.Center, lh = 21.sp)
    }
    Spacer(Modifier.height(16.dp)); Btn(T("知道了")) { Ui.close() }
}
fun openAutoInfo() = Ui.open("auto") {
    val th = LocalTh.current
    SheetTitle(T("自动记账"))
    listOf("mic" to (T("语音记账") to T("长按右下角 ＋ 按钮说话，例如「午饭二十五」「昨天打车三十二块五」「收到工资八千」，松开后自动识别金额、分类、日期，确认后保存。")),
        "scan" to (T("截图识别") to T("点 ＋ 上方的扫描按钮选择微信/支付宝/美团/淘宝的付款截图，自动识别金额、商户和时间。也可以在相册或聊天里「分享」截图到「{0}」。", appName()))).forEach { (ic, p) ->
        Row(Modifier.padding(vertical = 6.dp)) { CatIcon(ic); Column(Modifier.padding(start = 12.dp)) { Txt(p.first, 15.sp, weight = FontWeight.SemiBold); Txt(p.second, 13.sp, th.sub, lh = 20.sp, modifier = Modifier.padding(top = 4.dp)) } }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn2(T("试试语音"), Modifier.weight(1f)) { Ui.close(); Ui.voiceStart(false) }
        Btn2(T("选择截图"), Modifier.weight(1f)) { Ui.close(); Ui.ocrPick() }
    }
}

// ---------------- 分享海报 ----------------
fun openPoster(y: Int, mo: Int) = Ui.open("poster") {
    val th = LocalTh.current; val ctx = androidx.compose.ui.platform.LocalContext.current
    val bm = remember(y, mo, th.pal.key) { Poster.make(ctx, y, mo, th.pal) }
    SheetTitle(T("分享海报"))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Image(bm.asImageBitmap(), null, Modifier.fillMaxWidth(0.62f).aspectRatio(1080f / 1920f).clip(RoundedCornerShape(18.dp))) }
    Spacer(Modifier.height(14.dp))
    val name = "$APP_FILE-${y}-${Book.pad(mo + 1)}.png"
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Btn2(T("保存图片"), Modifier.weight(1f)) { Ui.host.savePng(bm, name) }
        Btn(T("分享"), Modifier.weight(1f)) { Ui.host.sharePng(bm, name) }
    }
}
