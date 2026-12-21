package com.tong.workhours

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.tong.workhours.ui.AppRoot
import com.tong.workhours.ui.AppState
import com.tong.workhours.ui.Host
import com.tong.workhours.ui.Ui
import com.tong.workhours.ui.cropSheet
import org.json.JSONObject
import java.io.File

/** 小满记工：原生 Compose 界面 + AGSL 液态玻璃。数据层（Store / 小组件 / 自动记工时）沿用旧版，数据格式不变。 */
class MainActivity : ComponentActivity(), Host {
    private lateinit var st: AppState
    private lateinit var ui: Ui

    private val restore = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            val txt = contentResolver.openInputStream(uri)!!.bufferedReader().readText()
            val o = JSONObject(txt); if (!o.has("rec")) throw Exception()
            Store.save(this, o); st.reload(); ui.toast(t("恢复成功", "Restored"))
        } catch (e: Exception) { ui.toast(t("文件无效", "Invalid file")) }
    }
    private val avatarPick = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        Thread { try { val bm = BgImage.decode(this, uri, 1024); runOnUiThread { cropSheet(st, ui, bm) } }
            catch (e: Throwable) { toast(t("头像读取失败：", "Avatar load failed: ") + (e.message ?: "")) } }.start()
    }
    private val bgPick = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) { ui.toast(t("未选择图片", "No image selected")); return@registerForActivityResult }
        ui.toast(t("正在处理图片…", "Processing image…"))
        Thread {
            val r = try { BgImage.import(this, uri) } catch (e: Throwable) { "ERR:" + (e.message ?: e.javaClass.simpleName) }
            runOnUiThread {
                if (r.startsWith("ERR:")) ui.toast(t("背景设置失败：", "Background failed: ") + r.removePrefix("ERR:"))
                else { st.D.put("bg", System.currentTimeMillis()); st.save(); st.loadBg(); ui.toast(t("背景已更换", "Background changed")) }
            }
        }.start()
    }

    override fun onCreate(b: Bundle?) {
        setTheme(R.style.AppTheme)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(0, 0), navigationBarStyle = SystemBarStyle.auto(0, 0))
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        st = AppState(this); ui = Ui(st); ui.host = this
        handleIntent(intent)
        setContent { AppRoot(st, ui) }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); handleIntent(i) }
    /** 小组件点按 → 页面动作（白名单） */
    private fun handleIntent(i: Intent?) {
        when (i?.getStringExtra("wjs")) {
            "cal" -> ui.tab = "cal"; "stats" -> ui.tab = "stats"
            "home" -> { ui.tab = "home"; ui.sel = com.tong.workhours.ui.todayKey() }
        }
        i?.removeExtra("wjs")
    }
    override fun onResume() {
        super.onResume(); AutoRecord.schedule(this); Widgets.scheduleMidnight(this); Widgets.refreshAll(this)
        if (::st.isInitialized) st.reload()
    }
    fun t(zh: String, en: String) = L.t(this, zh, en)
    fun toast(s: String) = runOnUiThread { Toast.makeText(this, s, Toast.LENGTH_SHORT).show() }

    /* ---------------- Host ---------------- */
    override fun pickBg() = bgPick.launch("image/*")
    override fun pickAvatar() = avatarPick.launch("image/*")
    override fun restore() = restore.launch("*/*")
    override fun finishApp() = finish()
    override fun exportFile(name: String, mime: String, body: String) {
        try { val m = writeDownload(name, mime, "\uFEFF".takeIf { mime.contains("csv") }.orEmpty() + body); if (m.isNotEmpty()) ui.toast(m) } catch (_: Exception) {}
        try { share(name, mime, body) } catch (_: Exception) {}
    }
    override fun savePoster(bm: Bitmap) { Thread { try {
        val ok = savePng(getString(R.string.file_prefix) + "-poster-" + System.currentTimeMillis() + ".png", bm)
        runOnUiThread { ui.toast(if (ok) t("海报已保存到 相册/Pictures/", "Poster saved to Pictures/") + getString(R.string.app_name) else t("此系统版本请用分享保存", "Please use Share on this Android version")) }
    } catch (e: Throwable) { runOnUiThread { ui.toast(t("保存失败：", "Save failed: ") + (e.message ?: "")) } } }.start() }
    override fun sharePoster(bm: Bitmap) { try {
        val f = File(cacheDir, "poster.png"); f.outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val u = FileProvider.getUriForFile(this, "com.tong.workhours.files", f)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), t("分享海报", "Share poster")))
    } catch (e: Throwable) { ui.toast(t("分享失败", "Share failed")) } }
    override fun checkExact() {
        if (!AutoRecord.canExact(this) && Build.VERSION.SDK_INT >= 31) {
            toast(t("请允许「闹钟和提醒」权限，自动记工时才能准点执行", "Allow \"Alarms & reminders\" so auto clock-in runs on time"))
            try { startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) } catch (_: Exception) {}
        }
        AutoRecord.schedule(this)
    }
    override fun battery() { try { startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (_: Exception) {} }
    override fun pinWidget(kind: String): Boolean = try { Widgets.pin(this, kind) } catch (_: Throwable) { false }
    override fun widgetPreview(kind: String): Bitmap? = try { val (w, h) = WidgetDraw.defSize(kind); WidgetDraw.render(this, kind, w, h, 2f) } catch (_: Throwable) { null }

    private fun writeDownload(name: String, mime: String, body: String): String {
        if (Build.VERSION.SDK_INT >= 29) {
            val cv = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, mime) }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)!!
            contentResolver.openOutputStream(uri)!!.use { it.write(body.toByteArray()) }
            return t("已保存到 下载/", "Saved to Downloads/") + name
        }
        return ""
    }
    private fun share(name: String, mime: String, body: String) {
        val f = File(cacheDir, name); f.writeText(body)
        val u = FileProvider.getUriForFile(this, "com.tong.workhours.files", f)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), t("分享", "Share")))
    }
    private fun savePng(name: String, bm: Bitmap): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val cv = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/png"); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + getString(R.string.app_name)) }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return false
        contentResolver.openOutputStream(uri)!!.use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }; return true
    }
}
