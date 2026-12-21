package com.tong.bookkeeping

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.File

object BgImage {
    const val MAX = 1600
    fun file(c: Context) = File(File(c.filesDir, "bg").apply { mkdirs() }, "bg.jpg")
    fun sampleSize(w: Int, h: Int, max: Int = MAX): Int { var s = 1; while (maxOf(w, h) / (s * 2) >= max) s *= 2; return s }

    fun import(c: Context, uri: Uri): String = importTo(c, uri, file(c), MAX)
    fun avatarSrc(c: Context) = File(c.cacheDir, "avatar_src.jpg")
    fun avatar(c: Context) = File(File(c.filesDir, "avatar").apply { mkdirs() }, "avatar.jpg")
    fun dataUrlOf(f: File): String = if (f.exists() && f.length() > 0) "data:image/jpeg;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else ""

    /** 通用：content:// → 采样解码 + EXIF 旋转 → 缩到 ≤max → JPEG 写入 f */
    fun importTo(c: Context, uri: Uri, f: File, max: Int): String {
        val cr = c.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri).use { BitmapFactory.decodeStream(it ?: throw Exception(L.t(c, "无法打开图片", "cannot open image")), null, o) }
        if (o.outWidth <= 0) throw Exception(L.t(c, "不支持的图片格式", "unsupported format"))
        var bm = cr.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize(o.outWidth, o.outHeight, max) }) }
            ?: throw Exception(L.t(c, "图片解码失败", "decode failed"))
        val deg = try { cr.openInputStream(uri).use { ExifInterface(it!!).rotationDegrees } } catch (_: Exception) { 0 }
        val k = max.toFloat() / maxOf(bm.width, bm.height)
        val m = Matrix(); if (k < 1f) m.postScale(k, k); if (deg != 0) m.postRotate(deg.toFloat())
        if (!m.isIdentity) bm = Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, m, true)
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.outputStream().use { if (!bm.compress(Bitmap.CompressFormat.JPEG, 85, it)) throw Exception(L.t(c, "保存失败", "save failed")) }
        if (!tmp.renameTo(f)) { tmp.copyTo(f, true); tmp.delete() }
        return f.absolutePath
    }

    /** 以 data URL 交给网页，避免 file:// / 自定义路径被拦截 */
    fun dataUrl(c: Context): String { val f = file(c); return if (f.exists() && f.length() > 0) "data:image/jpeg;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else "" }
}
