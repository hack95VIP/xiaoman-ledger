package com.tong.bookkeeping.ui

import android.graphics.BlurMaskFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * 液态玻璃（AGSL）2.0.1。
 * 两层取景：
 *  - 背景层 [LocalCardBackdrop]：只录彩色流体背景，页面里的卡片用它做玻璃（卡片随滚动经过光斑时边缘会弯折）。
 *  - 内容层 [LocalBackdrop]：背景 + 整个页面（含卡片和文字），顶栏 / Dock / ＋ / 弹层用它做玻璃，滚动的文字经过时会被透镜弯折。
 * 效果链：轻模糊 → 饱和度提升 → AGSL（圆弧剖面透镜折射 + 中心轻微放大 + 边缘 RGB 色散 + 菲涅尔边缘光 + 双向镜面高光）。
 * Android 13 以下没有 RuntimeShader：12 只做模糊磨砂，更早版本用半透明实底。
 */
class Backdrop {
    var layer: GraphicsLayer? = null
    var coords: LayoutCoordinates? = null
    var origin by mutableStateOf(Offset.Zero)
    fun originNow(): Offset = coords?.takeIf { it.isAttached }?.positionInRoot() ?: origin
}

@Composable fun rememberBackdrop() = remember { Backdrop() }

fun Modifier.backdropSource(b: Backdrop): Modifier = composed {
    val layer = rememberGraphicsLayer()
    b.layer = layer
    this
        .onGloballyPositioned { b.coords = it; b.origin = it.positionInRoot() }
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}

/** 卡片用的背景取景（弹层里为 null → 卡片退化为半透明面板） */
val LocalCardBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalBgBackdrop = staticCompositionLocalOf<Backdrop?> { null }

object GlassCaps {
    val agsl = Build.VERSION.SDK_INT >= 33
    val blur = Build.VERSION.SDK_INT >= 31
}

const val LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float pad;
uniform float radius;
uniform float depth;
uniform float amount;
uniform float disp;
uniform float mag;
uniform float rim;
uniform float dp;
uniform float dark;

float sdRR(float2 q, float2 hs, float r) {
    float2 d = abs(q) - (hs - float2(r, r));
    return length(max(d, float2(0.0))) + min(max(d.x, d.y), 0.0) - r;
}

half4 main(float2 c) {
    float2 hs = size * 0.5;
    float2 q = c - float2(pad, pad) - hs;
    float r = min(radius, min(hs.x, hs.y));
    float sd = sdRR(q, hs, r);
    if (sd > 0.0) { return content.eval(c); }
    float inside = -sd;
    float e = 0.75;
    float2 g = float2(sdRR(q + float2(e, 0.0), hs, r) - sdRR(q - float2(e, 0.0), hs, r),
                      sdRR(q + float2(0.0, e), hs, r) - sdRR(q - float2(0.0, e), hs, r));
    float gl = length(g);
    float2 n = gl > 0.0001 ? g / gl : float2(0.0, 0.0);
    float dpt = min(depth, min(hs.x, hs.y));
    float t = clamp(1.0 - inside / dpt, 0.0, 1.0);
    // 圆弧剖面：越靠近边缘，表面越陡，折射越强
    float bend = 1.0 - sqrt(max(0.0, 1.0 - t * t));
    float2 off = -n * amount * bend - q * mag;
    float k = disp * (0.25 + bend);
    half4 base = content.eval(c + off);
    half4 col = base;
    col.r = content.eval(c + off * (1.0 + k)).r;
    col.b = content.eval(c + off * (1.0 - k)).b;
    // 菲涅尔：边缘带变亮
    float fres = pow(t, 2.6);
    // 镜面高光：左上和右下两道亮边，细且亮
    float2 L = normalize(float2(-0.55, -0.85));
    float ndl = dot(n, L);
    float spec = pow(max(ndl, 0.0), 1.6) + 0.55 * pow(max(-ndl, 0.0), 2.2);
    float edge = 1.0 - smoothstep(0.0, 2.2 * dp, inside);
    float halo = 1.0 - smoothstep(0.0, 9.0 * dp, inside);
    float lit = rim * (edge * (0.30 + 0.95 * spec) + halo * 0.22 * spec + fres * (dark > 0.5 ? 0.10 : 0.16));
    col.rgb = min(col.rgb + half3(lit) * col.a, half3(col.a));
    return col;
}
"""

/** 玻璃外观参数 */
data class GlassStyle(
    val radius: Dp,
    val blur: Dp = 4.dp,
    /** 边缘折射带宽度 */
    val depth: Dp = 22.dp,
    /** 折射位移量 */
    val strength: Dp = 30.dp,
    val dispersion: Float = 0.30f,
    val tint: Color = Color.White.copy(alpha = 0.06f),
    val rimLight: Float = 1f,
    val saturation: Float = 1.6f,
    /** 中心放大（凸透镜感） */
    val magnify: Float = 0.035f,
    /** 投影强度（0 = 无） */
    val shadow: Float = 0f,
    val fallback: Color = Color(0xE6202826),
)

private class GlassCache {
    var key: List<Any>? = null
    var effect: androidx.compose.ui.graphics.RenderEffect? = null
}

private fun buildEffect(w: Float, h: Float, pad: Float, r: Float, blurPx: Float, depth: Float, amount: Float, disp: Float, sat: Float, mag: Float, rim: Float, dp: Float, dark: Boolean): androidx.compose.ui.graphics.RenderEffect? {
    if (!GlassCaps.blur) return null
    val cm = ColorMatrix().apply { setSaturation(sat) }
    var e: RenderEffect = if (blurPx > 0.5f) RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP) else RenderEffect.createOffsetEffect(0f, 0f)
    e = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm), e)
    if (GlassCaps.agsl) {
        val sh = RuntimeShader(LENS_AGSL)
        sh.setFloatUniform("size", w, h); sh.setFloatUniform("pad", pad); sh.setFloatUniform("radius", r)
        sh.setFloatUniform("depth", depth); sh.setFloatUniform("amount", amount); sh.setFloatUniform("disp", disp)
        sh.setFloatUniform("mag", mag); sh.setFloatUniform("rim", rim); sh.setFloatUniform("dp", dp); sh.setFloatUniform("dark", if (dark) 1f else 0f)
        e = RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(sh, "content"), e)
    }
    return e.asComposeRenderEffect()
}

/** 给任意元素加液态玻璃底（元素必须不在 b 的 backdropSource 内部） */
fun Modifier.liquidGlass(b: Backdrop?, style: GlassStyle, dark: Boolean = true, enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val layer = rememberGraphicsLayer()
    val cache = remember { GlassCache() }
    var pos by remember { mutableStateOf(Offset.Zero) }
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    this
        .onGloballyPositioned { holder[0] = it; pos = it.positionInRoot() }
        .drawBehind {
            val r = minOf(style.radius.toPx(), size.minDimension / 2f)
            val rr = RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))
            val path = Path().apply { addRoundRect(rr) }
            // 投影：贴身的柔和阴影，只画在玻璃外圈下方
            if (style.shadow > 0f) drawIntoCanvas { cv ->
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.Black.copy(alpha = (if (dark) 0.30f else 0.13f) * style.shadow).toArgb()
                    maskFilter = BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                cv.nativeCanvas.drawRoundRect(0f, 5.dp.toPx(), size.width, size.height + 3.dp.toPx(), r, r, p)
            }
            val src = b?.layer
            if (src != null && GlassCaps.blur) {
                val blurPx = style.blur.toPx()
                val pad = (blurPx * 2.5f).coerceAtLeast(4f)
                val k = listOf(size.width, size.height, r, blurPx, style.depth.value, style.strength.value, style.dispersion, style.saturation, style.magnify, style.rimLight, dark)
                if (cache.key != k) {
                    cache.key = k
                    cache.effect = buildEffect(size.width, size.height, pad, r, blurPx, style.depth.toPx(), style.strength.toPx(), style.dispersion, style.saturation,
                        style.magnify, style.rimLight, 1.dp.toPx(), dark)
                }
                layer.renderEffect = cache.effect
                val me = holder[0]?.takeIf { it.isAttached }?.positionInRoot() ?: pos
                val o = b.originNow()
                val dx = me.x - o.x; val dy = me.y - o.y
                layer.record(IntSize((size.width + pad * 2).toInt().coerceAtLeast(1), (size.height + pad * 2).toInt().coerceAtLeast(1))) {
                    translate(-dx + pad, -dy + pad) { drawLayer(src) }
                }
                clipPath(path) { translate(-pad, -pad) { drawLayer(layer) } }
                drawPath(path, style.tint)
            } else {
                drawPath(path, style.fallback)
            }
            // 顶部淡淡的光泽
            drawPath(path, Brush.verticalGradient(0f to Color.White.copy(alpha = if (dark) 0.07f else 0.16f), 0.4f to Color.Transparent, 1f to Color.Transparent))
            // 细亮边（镜面边框）：左上最亮、右下次亮
            val sw = 1.dp.toPx()
            val inset = RoundRect(sw / 2, sw / 2, size.width - sw / 2, size.height - sw / 2, CornerRadius((r - sw / 2).coerceAtLeast(0f)))
            val rl = style.rimLight
            drawPath(Path().apply { addRoundRect(inset) },
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = (0.75f * rl).coerceAtMost(1f)),
                    0.3f to Color.White.copy(alpha = 0.10f * rl),
                    0.7f to Color.White.copy(alpha = 0.06f * rl),
                    1f to Color.White.copy(alpha = (0.50f * rl).coerceAtMost(1f)),
                    start = Offset.Zero, end = Offset(size.width, size.height)),
                style = Stroke(sw))
            if (!dark) drawPath(path, Color(0xFF0E2A1E).copy(alpha = 0.10f), style = Stroke(0.6f * sw))
        }
}
