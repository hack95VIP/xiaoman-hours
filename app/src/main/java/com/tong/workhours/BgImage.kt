package com.tong.workhours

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

    fun import(c: Context, uri: Uri): String {
        val bm = decode(c, uri, MAX)
        val f = file(c); val tmp = File(f.parentFile, "bg.tmp")
        tmp.outputStream().use { if (!bm.compress(Bitmap.CompressFormat.JPEG, 85, it)) throw Exception("保存失败") }
        if (!tmp.renameTo(f)) { tmp.copyTo(f, true); tmp.delete() }
        return f.absolutePath
    }

    /** 读取 content:// 图片：先读尺寸→按 2 的幂采样→EXIF 旋转→缩到 max */
    fun decode(c: Context, uri: Uri, max: Int): Bitmap {
        val cr = c.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri).use { BitmapFactory.decodeStream(it ?: throw Exception("无法打开图片"), null, o) }
        if (o.outWidth <= 0) throw Exception("不支持的图片格式")
        var bm = cr.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize(o.outWidth, o.outHeight, max) }) }
            ?: throw Exception("图片解码失败")
        val deg = try { cr.openInputStream(uri).use { ExifInterface(it!!).rotationDegrees } } catch (_: Exception) { 0 }
        val k = max.toFloat() / maxOf(bm.width, bm.height)
        val m = Matrix(); if (k < 1f) m.postScale(k, k); if (deg != 0) m.postRotate(deg.toFloat())
        if (!m.isIdentity) bm = Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, m, true)
        return bm
    }
    fun toDataUrl(bm: Bitmap, fmt: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG, q: Int = 88): String {
        val o = java.io.ByteArrayOutputStream(); bm.compress(fmt, q, o)
        return "data:image/" + (if (fmt == Bitmap.CompressFormat.PNG) "png" else "jpeg") + ";base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }
    fun avatarFile(c: Context) = File(c.filesDir, "avatar.png")
    fun avatarUrl(c: Context): String { val f = avatarFile(c); return if (f.exists() && f.length() > 0) "data:image/png;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else "" }
    fun b64(dataUrl: String): ByteArray = Base64.decode(dataUrl.substringAfter(","), Base64.DEFAULT)

    /** 以 data URL 交给网页，避免 file:// / 自定义路径被拦截 */
    fun dataUrl(c: Context): String { val f = file(c); return if (f.exists() && f.length() > 0) "data:image/jpeg;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else "" }
}
