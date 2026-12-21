package com.tong.bookkeeping.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tong.bookkeeping.Book
import com.tong.bookkeeping.T
import com.tong.bookkeeping.appName
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

interface Host {
    fun startVoice(lang: String); fun stopVoice(); fun cancelVoice(); fun pickOcr(); fun pickBg(); fun pickAvatar(); fun restore()
    fun exportFile(name: String, mime: String, body: String); fun savePng(b: Bitmap, name: String); fun sharePng(b: Bitmap, name: String)
    fun pinWidget(k: String): Boolean; fun checkExact(); fun bgBitmap(): Bitmap?; fun avatarBitmap(): Bitmap?
}

class SheetSpec(val key: String, val content: @Composable () -> Unit)
class DialogSpec(val msg: String, val okText: String, val onOk: () -> Unit)
class VoiceUi { var text by mutableStateOf(""); var hint by mutableStateOf(""); var level by mutableFloatStateOf(0f); var hold = false }

object Ui {
    lateinit var host: Host
    var tab by mutableStateOf("home")
    var sel by mutableStateOf(Book.todayKey())
    var calY by mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)); var calM by mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH))
    var statMode by mutableStateOf("month")
    var statY by mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)); var statM by mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH))
    val sheets = mutableStateListOf<SheetSpec>()
    var dialog by mutableStateOf<DialogSpec?>(null)
    var toastMsg by mutableStateOf<String?>(null); var toastSeq by mutableIntStateOf(0)
    var voice by mutableStateOf<VoiceUi?>(null)
    var bgRev by mutableIntStateOf(0); var avRev by mutableIntStateOf(0)
    val scrolls = HashMap<String, ScrollState>()

    fun toast(s: String) { toastMsg = s; toastSeq++ }
    fun open(key: String, c: @Composable () -> Unit) { sheets.removeAll { it.key == key }; sheets.add(SheetSpec(key, c)) }
    fun close() { if (sheets.isNotEmpty()) sheets.removeAt(sheets.lastIndex) }
    fun closeAll() = sheets.clear()
    fun confirm(msg: String, ok: String = T("确定"), onOk: () -> Unit) { dialog = DialogSpec(msg, ok, onOk) }
    fun go(t: String) { scrolls.remove(t); tab = t }
    /** 返回键：true = 已处理 */
    fun back(): Boolean {
        if (voice != null) { host.cancelVoice(); voice = null; return true }
        if (dialog != null) { dialog = null; return true }
        if (sheets.isNotEmpty()) { close(); return true }
        if (tab == "theme" || tab == "wg") { tab = "me"; return true }
        if (tab != "home") { tab = "home"; return true }
        return false
    }
    fun voiceStart(hold: Boolean) {
        voice = VoiceUi().apply { text = T("正在聆听…"); hint = if (hold) T("松开结束") else T("点击结束"); this.hold = hold }
        host.startVoice(if (com.tong.bookkeeping.I18n.en) "en-US" else "zh-CN")
    }
    fun ocrPick() { host.pickOcr() }
}

private val TABS = listOf(Triple("home", "首页", "home"), Triple("cal", "账单", "cal"), Triple("stats", "统计", "chart"), Triple("me", "我的", "user"))

@Composable fun XiaomanApp() {
    Book.rev // 订阅数据变化
    val sysDark = isSystemInDarkTheme()
    val themeK = Book.D.optString("theme", "dark")
    val dark = when (themeK) { "light" -> false; "system" -> sysDark; else -> true }
    val th = makeTheme(dark, Book.D.optString("accent", "cp"), Book.D.optInt("transp", 60))
    val bd = rememberBackdrop()
    val bgBd = rememberBackdrop()
    val base = LocalDensity.current
    val fs = if (Book.D.optString("font") == "lg") 1.18f else 1f
    CompositionLocalProvider(LocalTh provides th, LocalBackdrop provides bd, LocalBgBackdrop provides bgBd, LocalDensity provides Density(base.density, base.fontScale * fs)) {
        Box(Modifier.fillMaxSize().background(th.bgBottom)) {
            Box(Modifier.fillMaxSize().backdropSource(bd)) {
                Box(Modifier.fillMaxSize().backdropSource(bgBd)) { Background() }
                CompositionLocalProvider(LocalCardBackdrop provides bgBd) { Page() }
                // 状态栏后面淡出：滚上去的内容不和状态栏图标叠在一起
                val tIns = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(tIns + 14.dp)
                    .background(Brush.verticalGradient(listOf(th.bgTop.copy(alpha = 0.92f), th.bgTop.copy(alpha = 0.6f), Color.Transparent))))
                // 导航后面的内容轻微压暗（在被折射层里）：内容经过仍能看到弯折，但不和导航文字抢
                val bIns = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bIns + 96.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, th.bgBottom.copy(alpha = if (th.dark) 0.50f else 0.45f), th.bgBottom.copy(alpha = if (th.dark) 0.62f else 0.55f)))))
            }
            TopBar()
            Dock()
            if (Ui.tab == "home" || Ui.tab == "cal") Fab()
            SheetLayer()
            DialogLayer()
            VoiceLayer()
            ToastLayer()
        }
    }
}

@Composable private fun Background() {
    val th = LocalTh.current
    val bgOn = Book.D.has("bg") && !Book.D.isNull("bg")
    val bm = remember(Ui.bgRev, bgOn) { if (bgOn) Ui.host.bgBitmap() else null }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(th.bgTop, th.bgBottom)))) {
        if (bm != null) {
            Image(bm.asImageBitmap(), null, Modifier.fillMaxSize().blur(Book.D.optInt("bgBlur", 0).dp), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (if (Book.D.has("bgDim") && !Book.D.isNull("bgDim")) Book.D.optInt("bgDim", 25) else 25) / 100f)))
        } else {
            // 彩色流体背景：大光斑 + 流动色带 + 散景光点，玻璃有东西可折射
            Box(Modifier.fillMaxSize().drawBehind { drawFluid(th) })
        }
    }
}

@Composable fun bigTitle(): String = when (Ui.tab) { "home" -> appName(); "cal" -> T("账单"); "stats" -> T("统计"); "me" -> T("我的"); "theme" -> T("主题外观"); "wg" -> T("桌面组件"); else -> "" }

@Composable private fun Page() {
    val tab = Ui.tab
    val st = Ui.scrolls.getOrPut(tab) { ScrollState(0) }
    val ins = WindowInsets.systemBars.asPaddingValues()
    val dens = LocalDensity.current
    val fadePx = with(dens) { 56.dp.toPx() }
    Column(Modifier.fillMaxSize().verticalScroll(st).padding(top = ins.calculateTopPadding() + 58.dp, bottom = ins.calculateBottomPadding() + 120.dp).padding(horizontal = 16.dp)) {
        Txt(bigTitle(), 32.sp, weight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 14.dp).graphicsLayer { alpha = (1f - st.value / fadePx).coerceIn(0f, 1f); translationY = st.value * 0.25f })
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            when (tab) { "home" -> HomePage(); "cal" -> CalPage(); "stats" -> StatsPage(); "me" -> MePage(); "theme" -> ThemePage(); "wg" -> WidgetPage() }
        }
    }
}

@Composable private fun TopBar() {
    val th = LocalTh.current; val bd = LocalBackdrop.current
    val st = Ui.scrolls[Ui.tab]
    val dens = LocalDensity.current
    val p = ((st?.value ?: 0) / with(dens) { 56.dp.toPx() }).coerceIn(0f, 1f)
    val sub = Ui.tab == "theme" || Ui.tab == "wg"
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().padding(top = top + 6.dp).padding(horizontal = 12.dp).height(48.dp)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }.liquidGlass(bd, GlassStyle(24.dp, blur = 2.dp, tint = th.glassTint, fallback = th.glassFallback, strength = 53.dp, depth = 22.dp, dispersion = 0.45f, shadow = 0.6f), th.dark, p > 0.01f))
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (sub) {
                Box(Modifier.size(38.dp).clip(CircleShape).then(if (p < 0.5f) Modifier.liquidGlass(bd, GlassStyle(19.dp, blur = 2.dp, tint = th.glassTint, fallback = th.glassFallback, strength = 36.dp, depth = 19.dp, dispersion = 0.45f, magnify = 0.08f), th.dark) else Modifier)
                    .tap { Ui.back() }, contentAlignment = Alignment.Center) { Icon("l", 20.dp, th.fg) }
            } else Spacer(Modifier.size(38.dp))
            Txt(bigTitle(), 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f).alpha(p), align = TextAlign.Center, maxLines = 1)
            Spacer(Modifier.size(38.dp))
        }
    }
}

@Composable private fun Dock() {
    val th = LocalTh.current; val bd = LocalBackdrop.current
    val bot = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val act = if (Ui.tab in listOf("theme", "wg")) "me" else Ui.tab
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(Modifier.padding(bottom = bot + 12.dp).padding(horizontal = 22.dp).fillMaxWidth().height(66.dp)
            .liquidGlass(bd, GlassStyle(33.dp, blur = 2.dp, tint = th.glassTint, fallback = th.glassFallback, strength = 53.dp, depth = 22.dp, dispersion = 0.45f, magnify = 0.04f, shadow = 1f), th.dark).padding(6.dp)) {
            TABS.forEach { (k, n, ic) ->
                val on = k == act
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(27.dp)).then(if (on) Modifier.background(th.pal.a.copy(alpha = if (th.dark) 0.16f else 0.20f)) else Modifier)
                    .tap { Ui.go(k) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (on) Icon(ic, 24.dp, brush = th.grad, stroke = 1.9f) else Icon(ic, 24.dp, th.sub)
                    Txt(T(n), 11.sp, if (on) th.fg else th.sub, if (on) FontWeight.SemiBold else FontWeight.Normal, Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable private fun Fab() {
    val th = LocalTh.current; val bd = LocalBackdrop.current; val view = LocalView.current
    val bot = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val press = remember { Animatable(1f) }
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) { press.animateTo(if (pressed) 0.9f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        Column(Modifier.padding(end = 26.dp, bottom = bot + 12.dp + 66.dp + 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(46.dp).liquidGlass(bd, GlassStyle(23.dp, blur = 2.dp, tint = th.glassTint, fallback = th.glassFallback, strength = 44.dp, depth = 22.dp, dispersion = 0.45f, magnify = 0.10f, shadow = 0.8f), th.dark).tap { Ui.ocrPick() }, contentAlignment = Alignment.Center) {
                Icon("scan", 22.dp, th.fg)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.size(64.dp).graphicsLayer { scaleX = press.value; scaleY = press.value }
                .liquidGlass(bd, GlassStyle(32.dp, blur = 2.dp, tint = th.pal.a.copy(alpha = if (th.dark) 0.30f else 0.34f), fallback = th.pal.a, strength = 53.dp, depth = 22.dp, dispersion = 0.5f, magnify = 0.14f, rimLight = 1.2f, shadow = 1f), th.dark)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(); pressed = true
                        val up = withTimeoutOrNull(420) { waitForUpOrCancellation() }
                        if (up != null) { pressed = false; view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); openEntry(null) }
                        else {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); Ui.voiceStart(true)
                            waitForUpOrCancellation(); pressed = false
                            if (Ui.voice?.hold == true) { Ui.voice?.hint = "…"; Ui.host.stopVoice() }
                        }
                    }
                }, contentAlignment = Alignment.Center) {
                Icon("plus", 30.dp, th.fg, stroke = 2.4f)
            }
        }
    }
}

@Composable private fun SheetLayer() {
    val th = LocalTh.current; val bd = LocalBackdrop.current
    val h = LocalConfiguration.current.screenHeightDp.dp
    Ui.sheets.forEachIndexed { i, s ->
        key(s.key) {
            val anim = remember { Animatable(1f) }
            LaunchedEffect(Unit) { anim.animateTo(0f, spring(0.86f, 420f)) }
            // 遮罩单独一层：玻璃的父容器不能带 background，否则部分 GPU 上玻璃层不显示
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1 - anim.value }.background(Color.Black.copy(alpha = 0.38f)))
            Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); val u = waitForUpOrCancellation(); if (u != null && i == Ui.sheets.lastIndex) Ui.close() } },
                contentAlignment = Alignment.BottomCenter) {
                val bot = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(Modifier.padding(horizontal = 8.dp).padding(bottom = bot + 8.dp).imePadding().fillMaxWidth().heightIn(max = h * 0.9f)
                    .layout { m, c -> val pl = m.measure(c); layout(pl.width, pl.height) { pl.place(0, (anim.value * pl.height).toInt()) } }) {
                    // 玻璃底单独一层（不和滚动 / 手势修饰符挂在同一节点上）
                    Box(Modifier.matchParentSize().liquidGlass(bd, GlassStyle(30.dp, blur = 9.dp, tint = if (th.dark) Color(0xFF07110D).copy(alpha = 0.50f) else Color.White.copy(alpha = 0.52f), fallback = th.glassFallback, strength = 62.dp, depth = 26.dp, dispersion = 0.45f, magnify = 0.02f, shadow = 0.5f), th.dark))
                    Column(Modifier.fillMaxWidth()
                        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }
                        .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 18.dp)) {
                        Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp).size(38.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(th.sub.copy(alpha = 0.4f)))
                        s.content()
                    }
                }
            }
        }
    }
}

@Composable private fun DialogLayer() {
    val d = Ui.dialog ?: return
    val th = LocalTh.current; val bd = LocalBackdrop.current
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
    Box(Modifier.fillMaxSize().pointerInput(d) { awaitEachGesture { awaitFirstDown(); if (waitForUpOrCancellation() != null) Ui.dialog = null } }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp).fillMaxWidth().liquidGlass(bd, GlassStyle(26.dp, blur = 8.dp, tint = if (th.dark) Color(0xFF07110D).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.6f), fallback = th.glassFallback, strength = 62.dp, depth = 26.dp, dispersion = 0.45f, shadow = 0.5f), th.dark)
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() } }.padding(22.dp)) {
            Txt(d.msg, 16.sp, th.fg, FontWeight.Medium, lh = 24.sp)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn2(T("取消"), Modifier.weight(1f)) { Ui.dialog = null }
                Btn2(d.okText, Modifier.weight(1f), red = true) { Ui.dialog = null; d.onOk() }
            }
        }
    }
}

@Composable private fun VoiceLayer() {
    val v = Ui.voice ?: return
    val th = LocalTh.current; val bd = LocalBackdrop.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(v) { while (true) { delay(60); tick++ } }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)))
    Box(Modifier.fillMaxSize().pointerInput(v) { awaitEachGesture { awaitFirstDown(); if (waitForUpOrCancellation() != null && !v.hold) { v.hint = "…"; Ui.host.stopVoice() } } }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(36.dp).fillMaxWidth().liquidGlass(bd, GlassStyle(30.dp, blur = 9.dp, tint = if (th.dark) Color(0xFF07110D).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.55f), fallback = th.glassFallback, strength = 62.dp, depth = 26.dp, dispersion = 0.45f), th.dark).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(th.grad), contentAlignment = Alignment.Center) { Icon("mic", 30.dp, Color(0xFF0B1410), stroke = 2f) }
            Spacer(Modifier.height(16.dp))
            Txt(v.text, 17.sp, th.fg, FontWeight.SemiBold, align = TextAlign.Center)
            Row(Modifier.padding(vertical = 16.dp).height(36.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(14) { i ->
                    val k = 0.18f + v.level * (0.5f + 0.5f * kotlin.math.abs(kotlin.math.sin(i * 1.7 + tick / 2.6).toFloat()))
                    Box(Modifier.width(4.dp).fillMaxHeight(k.coerceIn(0.1f, 1f)).clip(RoundedCornerShape(2.dp)).background(th.gradH))
                }
            }
            Txt(v.hint, 13.sp, th.sub)
            Spacer(Modifier.height(14.dp))
            Btn2(T("取消")) { Ui.host.cancelVoice(); Ui.voice = null }
        }
    }
}

@Composable private fun ToastLayer() {
    val msg = Ui.toastMsg ?: return
    val seq = Ui.toastSeq
    val th = LocalTh.current; val bd = LocalBackdrop.current
    val a = remember(seq) { Animatable(0f) }
    LaunchedEffect(seq) { a.animateTo(1f, tween(160)); delay(1800); a.animateTo(0f, tween(200)); if (Ui.toastSeq == seq) Ui.toastMsg = null }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize().padding(top = top + 64.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1 - a.value) * -20f }.padding(horizontal = 32.dp)
            .liquidGlass(bd, GlassStyle(20.dp, blur = 5.dp, tint = if (th.dark) Color(0xFF07110D).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.62f), fallback = th.glassFallback, strength = 40.dp, depth = 20.dp, dispersion = 0.45f, shadow = 0.7f), th.dark)
            .padding(horizontal = 18.dp, vertical = 11.dp)) {
            Txt(msg, 14.sp, th.fg, FontWeight.Medium, align = TextAlign.Center)
        }
    }
}

/** 彩色流体背景（固定在屏幕上，不随页面滚动） */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFluid(th: Th) {
    val w = size.width; val h = size.height; val u = w / 100f
    val p = th.pal; val dk = th.dark
    fun blob(cx: Float, cy: Float, r: Float, c: Color) = drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = c.alpha * 0.45f), c.copy(alpha = 0f)), Offset(cx, cy), r), r, Offset(cx, cy))
    // 大光斑
    blob(w * 0.02f, h * 0.06f, w * 0.95f, th.blobs[0])
    blob(w * 1.02f, h * 0.30f, w * 0.80f, th.blobs[1])
    blob(w * 0.10f, h * 0.62f, w * 0.85f, th.blobs[2])
    blob(w * 0.92f, h * 0.88f, w * 0.85f, th.blobs[0].copy(alpha = th.blobs[0].alpha * 0.85f))
    blob(w * 0.60f, h * 0.48f, w * 0.50f, Color(0xFF14B8A6).copy(alpha = if (dk) 0.55f else 0.40f))
    // 流动色带：边缘清晰，滚动经过玻璃时能看到弯折
    fun ribbon(y0: Float, amp: Float, thick: Float, c1: Color, c2: Color, phase: Float) {
        val n = 6
        fun topCurve(pp: androidx.compose.ui.graphics.Path) {
            pp.moveTo(-10f * u, y0)
            for (i in 0 until n) {
                val x0 = -10f * u + i * w * 1.2f / n; val x1 = x0 + w * 1.2f / n
                val s0 = if ((i + phase.toInt()) % 2 == 0) 1f else -1f
                pp.cubicTo(x0 + (x1 - x0) * 0.35f, y0 - amp * s0, x0 + (x1 - x0) * 0.65f, y0 - amp * s0, x1, y0)
            }
        }
        val top = androidx.compose.ui.graphics.Path().apply { topCurve(this) }
        val path = androidx.compose.ui.graphics.Path().apply {
            topCurve(this)
            lineTo(w * 1.1f, y0 + thick)
            for (i in n - 1 downTo 0) {
                val x1 = -10f * u + i * w * 1.2f / n; val x0 = x1 + w * 1.2f / n
                val s0 = if ((i + phase.toInt()) % 2 == 0) 1f else -1f
                cubicTo(x0 + (x1 - x0) * 0.35f, y0 + thick - amp * 0.7f * s0, x0 + (x1 - x0) * 0.65f, y0 + thick - amp * 0.7f * s0, x1, y0 + thick)
            }
            close()
        }
        drawPath(path, Brush.linearGradient(listOf(c1, c2, c1.copy(alpha = c1.alpha * 0.3f)), Offset(0f, y0), Offset(w, y0 + thick)))
        drawPath(top, Color.White.copy(alpha = if (dk) 0.22f else 0.55f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f * u / 4f))
    }
    ribbon(h * 0.20f, 7f * u, 13f * u, p.b.copy(alpha = if (dk) 0.55f else 0.55f), p.c.copy(alpha = if (dk) 0.60f else 0.60f), 0f)
    ribbon(h * 0.52f, 9f * u, 10f * u, p.a.copy(alpha = if (dk) 0.55f else 0.50f), Color(0xFF2DD4BF).copy(alpha = if (dk) 0.50f else 0.50f), 1f)
    ribbon(h * 0.80f, 6f * u, 14f * u, p.a.copy(alpha = if (dk) 0.50f else 0.50f), p.b.copy(alpha = if (dk) 0.50f else 0.50f), 0f)
    // 散景光点（确定性的位置，带清晰的边）
    val rnd = java.util.Random(20261207L)
    repeat(18) { i ->
        val cx = rnd.nextFloat() * w; val cy = rnd.nextFloat() * h
        val r = (2.5f + rnd.nextFloat() * rnd.nextFloat() * 11f) * u
        val c = when (i % 4) { 0 -> p.a; 1 -> p.b; 2 -> p.c; else -> Color.White }
        val a = if (dk) 0.30f + rnd.nextFloat() * 0.35f else 0.35f + rnd.nextFloat() * 0.35f
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a * 0.35f), c.copy(alpha = a)), Offset(cx, cy), r), r, Offset(cx, cy))
        drawCircle(Color.White.copy(alpha = if (dk) 0.25f else 0.6f), r, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(0.35f * u))
    }
    // 深色主题压一点暗角，保证白字可读
    if (dk) drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.18f))))
}
