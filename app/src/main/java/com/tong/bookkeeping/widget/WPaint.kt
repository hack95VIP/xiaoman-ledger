package com.tong.bookkeeping.widget

import android.graphics.*
import androidx.core.graphics.PathParser

/**
 * 液态玻璃小组件绘制工具（与 assets/www/widgets.js 中的 JS 版一一对应，便于预览图与 App 内画廊保持一致）。
 * 所有坐标以 dp 传入，内部乘以 s（px/dp）。
 */
class WPaint(val bm: Bitmap, val s: Float, val light: Boolean, val pal: IntArray, val fill: Float) {
    val c = Canvas(bm)
    val W = bm.width / s; val H = bm.height / s
    val fg = if (light) 0xFF1C1A2E.toInt() else Color.WHITE
    val fg2 = if (light) 0x9E1C1A2E.toInt() else 0xA6FFFFFF.toInt()
    val fg3 = if (light) 0x661C1A2E.toInt() else 0x66FFFFFF.toInt()
    val line = if (light) 0x171E1446 else 0x1AFFFFFF
    val chip = if (light) 0x99FFFFFF.toInt() else 0x14FFFFFF
    private fun p() = Paint(Paint.ANTI_ALIAS_FLAG)
    fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) = RectF(x * s, y * s, (x + w) * s, (y + h) * s).let { Path().apply { addRoundRect(it, r * s, r * s, Path.Direction.CW) } }

    /** 玻璃底：半透明渐变 + 两团强调色光晕 + 细亮边 + 顶部高光 */
    fun glass(r: Float = 22f, glow: Float = 1f, bgImg: Bitmap? = null) {
        val path = rr(0.5f, 0.5f, W - 1, H - 1, r)
        c.save(); c.clipPath(path)
        if (bgImg != null) {
            val k = maxOf(bm.width / bgImg.width.toFloat(), bm.height / bgImg.height.toFloat())
            val dw = bgImg.width * k; val dh = bgImg.height * k
            c.drawBitmap(bgImg, null, RectF((bm.width - dw) / 2, (bm.height - dh) / 2, (bm.width + dw) / 2, (bm.height + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            c.drawColor(if (light) 0x55FFFFFF else 0x66000000)
        }
        val a = (0.35f + 0.6f * fill)
        val top = if (light) Color.argb((255 * minOf(1f, a + .1f)).toInt(), 255, 255, 255) else Color.argb((255 * a * .55f).toInt(), 48, 40, 72)
        val bot = if (light) Color.argb((255 * a * .75f).toInt(), 248, 245, 255) else Color.argb((255 * a * .75f).toInt(), 14, 12, 28)
        c.drawPaint(p().apply { shader = LinearGradient(0f, 0f, 0f, bm.height.toFloat(), top, bot, Shader.TileMode.CLAMP) })
        blob(W * .12f, H * .1f, maxOf(W, H) * .55f, pal[0], (if (light) .22f else .30f) * glow)
        blob(W * .95f, H * .95f, maxOf(W, H) * .55f, pal[2], (if (light) .18f else .28f) * glow)
        c.restore()
        c.drawPath(path, p().apply { style = Paint.Style.STROKE; strokeWidth = 1f * s; color = if (light) 0xCCFFFFFF.toInt() else 0x47FFFFFF })
        c.drawLine((r) * s, 1.6f * s, (W - r) * s, 1.6f * s, p().apply { strokeWidth = 1.2f * s; shader = LinearGradient(r * s, 0f, (W - r) * s, 0f, intArrayOf(0x00FFFFFF, if (light) 0xFFFFFFFF.toInt() else 0x99FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP) })
    }
    fun blob(x: Float, y: Float, r: Float, col: Int, a: Float) {
        val cc = Color.argb((255 * a).toInt(), Color.red(col), Color.green(col), Color.blue(col))
        c.drawCircle(x * s, y * s, r * s, p().apply { shader = RadialGradient(x * s, y * s, r * s, cc, cc and 0x00FFFFFF, Shader.TileMode.CLAMP) })
    }
    fun gradShader(x0: Float, x1: Float) = LinearGradient(x0 * s, 0f, x1 * s, 0f, pal, null, Shader.TileMode.CLAMP)
    /** 文本；grad=true 使用强调色渐变；align: 0 左 1 中 2 右 */
    fun text(t: String, x: Float, y: Float, size: Float, col: Int = fg, bold: Boolean = false, grad: Boolean = false, align: Int = 0, maxW: Float = 0f): Float {
        val pt = p().apply { textSize = size * s; color = col; typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = if (align == 1) Paint.Align.CENTER else if (align == 2) Paint.Align.RIGHT else Paint.Align.LEFT }
        var str = t
        if (maxW > 0) while (str.length > 1 && pt.measureText(str) > maxW * s) str = str.dropLast(2) + "…"
        val w = pt.measureText(str) / s
        if (grad) { val x0 = when (align) { 1 -> x - w / 2; 2 -> x - w; else -> x }; pt.shader = gradShader(x0, x0 + w) }
        c.drawText(str, x * s, y * s, pt); return w
    }
    fun round(x: Float, y: Float, w: Float, h: Float, r: Float, col: Int, gradFill: Boolean = false) =
        c.drawPath(rr(x, y, w, h, r), p().apply { color = col; if (gradFill) shader = gradShader(x, x + w) })
    fun stroke(path: Path, col: Int, w: Float) = c.drawPath(path, p().apply { style = Paint.Style.STROKE; strokeWidth = w * s; color = col })
    fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, w: Float, col: Int, grad: Boolean = false) {
        val pt = p().apply { style = Paint.Style.STROKE; strokeWidth = w * s; strokeCap = Paint.Cap.ROUND; color = col
            if (grad) shader = SweepGradient(cx * s, cy * s, intArrayOf(pal[0], pal[1], pal[2], pal[0]), null).also { m -> Matrix().apply { setRotate(start - 4, cx * s, cy * s); m.setLocalMatrix(this) } } }
        c.drawArc(RectF((cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s), start, sweep, false, pt)
    }
    fun arcButt(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, w: Float, col: Int) =
        c.drawArc(RectF((cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s), start, sweep, false, p().apply { style = Paint.Style.STROKE; strokeWidth = w * s; color = col })
    /** 24×24 视口的 SVG 线性图标 */
    fun icon(d: String, x: Float, y: Float, size: Float, col: Int, w: Float = 1.8f, grad: Boolean = false) {
        val path = PathParser.createPathFromPathData(d); val k = size / 24f
        c.save(); c.translate(x * s, y * s); c.scale(k * s, k * s)
        c.drawPath(path, p().apply { style = Paint.Style.STROKE; strokeWidth = w / k * k; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = col
            if (grad) shader = LinearGradient(0f, 0f, 24f, 24f, pal[0], pal[2], Shader.TileMode.CLAMP) })
        c.restore()
    }
    companion object {
        const val PLUS = "M12 5v14M5 12h14"
        const val MIC = "M9 3h6v11h-6zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"
        const val SCAN = "M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2M8 9h8M8 12h8M8 15h5"
        fun mix(a: Int, b: Int, t: Float): Int = Color.argb((Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t).toInt(), (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())
        /** 便宜模糊：缩小再放大（两次） */
        fun blur(src: Bitmap, factor: Float = .06f): Bitmap {
            val w = maxOf(2, (src.width * factor).toInt()); val h = maxOf(2, (src.height * factor).toInt())
            val small = Bitmap.createScaledBitmap(src, w, h, true); val mid = Bitmap.createScaledBitmap(small, w * 3, h * 3, true)
            return Bitmap.createScaledBitmap(mid, src.width, src.height, true)
        }
    }
}
