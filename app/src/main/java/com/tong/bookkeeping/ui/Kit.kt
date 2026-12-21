package com.tong.bookkeeping.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.bookkeeping.Book
import com.tong.bookkeeping.T
import com.tong.bookkeeping.tc
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------- 文本 ----------------
@Composable fun Txt(s: String, size: TextUnit = 14.sp, color: Color = LocalTh.current.fg, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier,
                    align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE, brush: Brush? = null, lh: TextUnit = TextUnit.Unspecified) {
    val ta = align ?: TextAlign.Unspecified
    val st = if (brush != null) TextStyle(brush = brush, fontSize = size, fontWeight = weight, textAlign = ta, lineHeight = lh)
             else TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = ta, lineHeight = lh)
    androidx.compose.foundation.text.BasicText(s, modifier, style = st, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

// ---------------- 图标 ----------------
private val pathCache = HashMap<String, androidx.compose.ui.graphics.Path>()
private fun pathOf(d: String) = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

@Composable fun Icon(name: String, size: Dp = 22.dp, color: Color = LocalTh.current.fg, brush: Brush? = null, stroke: Float? = null, modifier: Modifier = Modifier) {
    val ps = IconData.P[name] ?: IconData.P["more"]!!
    val w = stroke ?: IconData.W[name] ?: 1.6f
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            for (p in ps) {
                val path = pathOf(p.substring(1))
                val st = if (p[0] == 'F') Fill else Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
                if (brush != null) drawPath(path, brush, style = st) else drawPath(path, color, style = st)
            }
        }
    }
}

/** 分类图标：圆角方块 + 渐变线性图标 */
@Composable fun CatIcon(ic: String, size: Dp = 38.dp, on: Boolean = false) {
    val th = LocalTh.current
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(if (on) th.pal.a.copy(alpha = 0.22f) else th.chip)
        .border(1.dp, if (on) th.pal.a.copy(alpha = 0.8f) else th.line, RoundedCornerShape(size * 0.34f)), contentAlignment = Alignment.Center) {
        Icon(ic, size * 0.58f, brush = th.grad, stroke = 1.7f)
    }
}

// ---------------- 交互 ----------------
@Composable fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val view = LocalView.current
    return this.clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onClick()
    }
}

// ---------------- 卡片 / 区块 ----------------
@Composable fun Card(modifier: Modifier = Modifier, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val th = LocalTh.current
    val cb = LocalCardBackdrop.current
    if (cb == null || !GlassCaps.blur) {
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(th.card).border(1.dp, th.line, RoundedCornerShape(24.dp)).padding(pad), content = content)
    } else {
        // 真玻璃卡片：取景彩色背景，边缘透镜折射 + 色散 + 高光
        Column(modifier.fillMaxWidth().liquidGlass(cb, GlassStyle(26.dp, blur = 2.dp, depth = 22.dp, strength = 53.dp, dispersion = 0.45f, tint = th.cardTint,
            fallback = th.card, rimLight = if (th.dark) 0.95f else 1.1f, magnify = 0.02f, saturation = 1.5f), th.dark).padding(pad), content = content)
    }
}
@Composable fun H3(s: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(s, 15.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f, false)); Spacer(Modifier.width(8.dp)); trailing?.invoke()
    }
}
@Composable fun Empty(s: String) { Txt(s, 13.sp, LocalTh.current.sub, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), align = TextAlign.Center) }

@Composable fun Seg(items: List<Pair<String, String>>, sel: String, modifier: Modifier = Modifier, onSel: (String) -> Unit) {
    val th = LocalTh.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(th.chip).padding(4.dp)) {
        items.forEach { (k, n) ->
            val on = k == sel
            Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(12.dp)).then(if (on) Modifier.background(th.gradH) else Modifier).tap { onSel(k) }, contentAlignment = Alignment.Center) {
                Txt(n, 14.sp, if (on) Color(0xFF0B1410) else th.sub, if (on) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable fun Btn(s: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(th.gradH).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        Txt(s, 16.sp, Color(0xFF0B1410), FontWeight.Bold)
    }
}
@Composable fun Btn2(s: String, modifier: Modifier = Modifier, red: Boolean = false, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(if (red) th.out.copy(alpha = 0.12f) else th.chip)
        .border(1.dp, if (red) th.out.copy(alpha = 0.35f) else th.line, RoundedCornerShape(22.dp)).tap(onClick = onClick).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Txt(s, 14.sp, if (red) th.out else th.fg, FontWeight.Medium)
    }
}
@Composable fun MiniBtn(icon: String, enabled: Boolean = true, onClick: () -> Unit) {
    val th = LocalTh.current
    Box(Modifier.size(34.dp).clip(CircleShape).background(th.chip).alpha(if (enabled) 1f else 0.3f).tap(enabled, onClick), contentAlignment = Alignment.Center) { Icon(icon, 16.dp, th.fg) }
}

@Composable fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, max: Int = 30, number: Boolean = false, lines: Int = 1) {
    val th = LocalTh.current
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(th.chip).border(1.dp, th.line, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Txt(hint, 15.sp, th.faint)
        BasicTextField(value, { if (it.length <= max) onChange(if (lines == 1) it.replace("\n", "") else it) }, Modifier.fillMaxWidth(),
            textStyle = TextStyle(fontSize = 15.sp, color = th.fg), cursorBrush = SolidColor(th.pal.a), singleLine = lines == 1, minLines = lines,
            keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default)
    }
}

@Composable fun Bar(frac: Float, over: Boolean = false, h: Dp = 6.dp, brush: Brush? = null) {
    val th = LocalTh.current
    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(h)).background(th.chip)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(h)).background(if (over) SolidColor(th.out) else brush ?: th.gradH))
    }
}

// ---------------- 数字键盘 ----------------
fun keyInput(v: String, k: String): String? = when (k) {
    "⌫" -> v.dropLast(1); "C" -> ""; "." -> if (v.contains('.')) v else (v.ifEmpty { "0" }) + "."
    else -> { val b = if (v == "0") "" else v; val nv = b + k; if (Regex("\\.\\d{3}").containsMatchIn(nv) || nv.substringBefore('.').length > 8) null else nv }
}
/** 键盘（含两行高的完成键）——用固定网格布局实现 */
@Composable fun NumPad(value: String, onChange: (String) -> Unit, okText: String, onOk: () -> Unit) {
    val th = LocalTh.current
    val gap = 8.dp; val kh = 52.dp
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(Modifier.weight(3f), verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(".", "0", "00")).forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    r.forEach { k -> Key(Modifier.weight(1f).height(kh), k, value, onChange) }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            Key(Modifier.fillMaxWidth().height(kh), "⌫", value, onChange)
            Key(Modifier.fillMaxWidth().height(kh), "C", value, onChange)
            Box(Modifier.fillMaxWidth().height(kh * 2 + gap).clip(RoundedCornerShape(18.dp)).background(th.grad).tap(onClick = onOk), contentAlignment = Alignment.Center) {
                Txt(okText, 16.sp, Color(0xFF0B1410), FontWeight.Bold)
            }
        }
    }
}
@Composable private fun Key(m: Modifier, k: String, value: String, onChange: (String) -> Unit) {
    val th = LocalTh.current; val fn = k == "⌫" || k == "C"
    Box(m.clip(RoundedCornerShape(16.dp)).background(if (fn) th.chip else th.fg.copy(alpha = if (th.dark) 0.08f else 0.05f))
        .border(1.dp, th.line, RoundedCornerShape(16.dp)).tap { keyInput(value, k)?.let(onChange) }, contentAlignment = Alignment.Center) {
        when (k) { "⌫" -> Icon("del", 22.dp, th.fg); "C" -> Txt(T("清空"), 15.sp, th.sub); else -> Txt(k, 22.sp, th.fg, FontWeight.Medium) }
    }
}

@Composable fun AmountDisplay(v: String, color: Color? = null) {
    val th = LocalTh.current
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Bottom) {
        Txt("¥", 20.sp, th.sub, FontWeight.SemiBold, Modifier.padding(bottom = 6.dp, end = 4.dp))
        Txt(v.ifEmpty { "0" }, 40.sp, color ?: th.fg, FontWeight.Bold, maxLines = 1)
    }
}

// ---------------- 分类网格 ----------------
@Composable fun CatGrid(t: String, cur: String, onPick: (String) -> Unit, onAdd: () -> Unit) {
    val th = LocalTh.current
    val cs = Book.cats(t)
    val items = cs.map { it.first to it.second } + ("+" to "plus")
    items.chunked(5).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            row.forEach { (n, ic) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).tap { if (n == "+") onAdd() else onPick(n) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CatIcon(ic, 40.dp, n == cur)
                    Txt(if (n == "+") T("添加") else tc(n), 12.sp, if (n == cur) th.fg else th.sub, if (n == cur) FontWeight.SemiBold else FontWeight.Normal, Modifier.padding(top = 4.dp), maxLines = 1)
                }
            }
            repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// ---------------- 防误触滑竿 ----------------
/** 只有按在滑块附近并横向拖动才改值；竖向滑动交给页面；点轨道不跳值；松手轻震 */
@Composable fun SafeSlider(value: Int, range: IntRange, onChange: (Int) -> Unit, onDone: () -> Unit, suffix: String = "%") {
    val th = LocalTh.current; val view = LocalView.current; val dens = LocalDensity.current
    var w by remember { mutableIntStateOf(1) }
    var active by remember { mutableStateOf(false) }
    val cur by rememberUpdatedState(value)
    val thumb = 26.dp; val hit = with(dens) { 26.dp.toPx() }
    val scaleThumb by animateFloatAsState(if (active) 1.18f else 1f, label = "th")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(40.dp).onSizeChanged { w = it.width }.pointerInput(range) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val tw = thumb.toPx(); val len = (w - tw).coerceAtLeast(1f)
                val p = (cur - range.first).toFloat() / (range.last - range.first).coerceAtLeast(1)
                val tx = tw / 2 + p * len
                if (abs(down.position.x - tx) > hit) return@awaitEachGesture
                active = true
                var startV = cur; var acc = 0f
                val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { ch, over -> ch.consume(); acc += over }
                if (drag == null) { active = false; return@awaitEachGesture }
                startV = cur
                fun apply(d: Float) { val nv = (startV + d / len * (range.last - range.first)).roundToInt().coerceIn(range); if (nv != cur) onChange(nv) }
                apply(acc)
                horizontalDrag(drag.id) { ch -> acc += ch.positionChange().x; ch.consume(); apply(acc) }
                active = false; view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onDone()
            }
        }, contentAlignment = Alignment.CenterStart) {
            val p = (value - range.first).toFloat() / (range.last - range.first).coerceAtLeast(1)
            Box(Modifier.fillMaxWidth().padding(horizontal = thumb / 2).height(6.dp).clip(RoundedCornerShape(3.dp)).background(th.chip)) {
                Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(th.gradH))
            }
            val off = with(dens) { ((w - thumb.toPx()) * p).toDp() }
            Box(Modifier.offset(x = off).size(thumb).graphicsLayer { scaleX = scaleThumb; scaleY = scaleThumb }.clip(CircleShape).background(Color.White).border(2.dp, th.pal.a, CircleShape))
        }
        Txt("$value$suffix", 14.sp, th.fg, FontWeight.SemiBold, Modifier.width(56.dp), align = TextAlign.End)
    }
}
// ---------------- 滚轮 ----------------
/** 单列滚轮：5 行可见，中间为选中 */
@Composable fun Drum(items: List<String>, index: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val th = LocalTh.current; val view = LocalView.current
    val rowH = 40.dp
    val st = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceIn(0, items.lastIndex))
    val fling = rememberSnapFlingBehavior(st)
    val scope = rememberCoroutineScope()
    val center by remember { derivedStateOf { val o = st.firstVisibleItemScrollOffset; val h = st.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 1; (st.firstVisibleItemIndex + if (o > h / 2) 1 else 0).coerceIn(0, items.lastIndex) } }
    LaunchedEffect(center) { if (center != index) { onChange(center); view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
    LaunchedEffect(index) { if (!st.isScrollInProgress && center != index) scope.launch { st.scrollToItem(index) } }
    Box(modifier.height(rowH * 5)) {
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(rowH).clip(RoundedCornerShape(12.dp)).background(th.chip))
        LazyColumn(state = st, flingBehavior = fling, contentPadding = PaddingValues(vertical = rowH * 2), modifier = Modifier.fillMaxSize()) {
            items(items.size) { i ->
                val d = abs(i - center)
                Box(Modifier.fillMaxWidth().height(rowH), contentAlignment = Alignment.Center) {
                    Txt(items[i], if (d == 0) 19.sp else 16.sp, if (d == 0) th.fg else th.sub.copy(alpha = if (d == 1) 0.8f else 0.4f), if (d == 0) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}
