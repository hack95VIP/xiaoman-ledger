package com.tong.bookkeeping

import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.tong.bookkeeping.ui.Host
import com.tong.bookkeeping.ui.Ui
import com.tong.bookkeeping.ui.XiaomanApp
import com.tong.bookkeeping.ui.openEntry
import com.tong.bookkeeping.ui.openFixedMgr
import org.json.JSONObject
import java.io.File

class MainActivity : ComponentActivity(), Host {
    private var parser: ParseHost? = null
    private fun parser() = parser ?: ParseHost(this).also { parser = it }

    private val restoreL = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            val o = JSONObject(contentResolver.openInputStream(uri)!!.bufferedReader().readText()); if (!o.has("recs")) throw Exception()
            Store.save(this, o); Book.reload(); Ui.toast(T("恢复成功"))
        } catch (e: Exception) { Ui.toast(T("文件无效")) }
    }
    private val bgPickL = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) { Ui.toast(T("未选择图片")); return@registerForActivityResult }
        Ui.toast(T("正在处理图片…"))
        Thread {
            val r = try { BgImage.import(this, uri); null } catch (e: Throwable) { e.message ?: e.javaClass.simpleName }
            runOnUiThread { if (r != null) Ui.toast(T("背景设置失败：") + r) else { Book.D.put("bg", System.currentTimeMillis()); Book.save(); Ui.bgRev++; Ui.toast(T("背景已更换")) } }
        }.start()
    }
    /** 头像：选图 → 居中裁成正方形 512px → filesDir/avatar */
    private val avPickL = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        Thread {
            val ok = try {
                val src = BgImage.avatarSrc(this); BgImage.importTo(this, uri, src, 1600)
                val b = BitmapFactory.decodeFile(src.absolutePath); val s = minOf(b.width, b.height)
                val sq = Bitmap.createScaledBitmap(Bitmap.createBitmap(b, (b.width - s) / 2, (b.height - s) / 2, s, s), 512, 512, true)
                BgImage.avatar(this).outputStream().use { sq.compress(Bitmap.CompressFormat.JPEG, 90, it) }; src.delete(); true
            } catch (e: Throwable) { false }
            runOnUiThread { if (ok) { Book.D.put("avatar", System.currentTimeMillis()); Book.save(); Ui.avRev++; Ui.toast(T("头像已更新")) } else Ui.toast(T("图片读取失败：")) }
        }.start()
    }
    private val ocrPickL = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? -> if (uri != null) runOcr(uri, true) }

    override fun onCreate(b: Bundle?) {
        installSplashScreen()
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 29) { window.isNavigationBarContrastEnforced = false; window.isStatusBarContrastEnforced = false }
        I18n.init(this); Ui.host = this
        Fixed.catchUp(this)
        Book.load(this)
        setContent {
            Book.rev
            val dark = when (Book.D.optString("theme", "dark")) { "light" -> false; "system" -> androidx.compose.foundation.isSystemInDarkTheme(); else -> true }
            LaunchedEffect(dark) { WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark } }
            XiaomanApp()
        }
        handleIntent(intent)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!Ui.back()) { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true } }
        })
        window.decorView.post { flush() }
    }

    private var pendingAct: String? = null
    private var pendingOcr: Uri? = null
    private fun handleIntent(i: Intent?) {
        if (i?.getBooleanExtra("add", false) == true) { pendingAct = "add"; i.removeExtra("add") }
        i?.getStringExtra("act")?.let { pendingAct = it; i.removeExtra("act") }
        if (i?.action == Intent.ACTION_SEND && i.type?.startsWith("image/") == true) {
            @Suppress("DEPRECATION") val u = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else i.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            if (u != null) pendingOcr = u
            i.action = Intent.ACTION_MAIN
        }
    }
    private fun flush() {
        pendingOcr?.let { pendingOcr = null; runOcr(it, false) }
        val a = pendingAct ?: return; pendingAct = null
        when (a) {
            "add" -> { Ui.closeAll(); Ui.tab = "home"; Ui.sel = Book.todayKey(); openEntry(null) }
            "voice" -> { Ui.tab = "home"; Ui.voiceStart(false) }
            "scan" -> { Ui.tab = "home"; Ui.ocrPick() }
            "stats" -> Ui.go("stats"); "cal" -> Ui.go("cal")
            "fixed" -> { Ui.go("home"); openFixedMgr() }
        }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); handleIntent(i); flush() }
    override fun onResume() {
        super.onResume()
        val added = Fixed.catchUp(this).isNotEmpty()
        if (added || (Store.load(this).optJSONArray("recs")?.length() ?: 0) != Book.recsArr().length()) Book.reload()
        Fixed.schedule(this); com.tong.bookkeeping.widget.WidgetHub.refreshAll(this)
    }

    // ---------- 截图识别 ----------
    private fun runOcr(uri: Uri, own: Boolean) {
        Ui.toast(T("正在识别截图…"))
        try {
            val img = InputImage.fromFilePath(this, uri)
            TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()).process(img)
                .addOnSuccessListener { r -> if (r.text.isBlank()) Ui.toast(T("未识别到文字")) else onOcrText(r.text) }
                .addOnFailureListener { Ui.toast(T("识别失败")) }
        } catch (e: Exception) { Ui.toast(T("识别失败")) }
    }
    private fun onOcrText(text: String) {
        if (Ui.tab != "home" && Ui.tab != "cal") Ui.tab = "home"
        parser().parse("ocr", text, Book.D.getJSONObject("cats")) { r ->
            val o = r ?: JSONObject()
            if (Book.amt(o) <= 0) Ui.toast(T("未识别到金额，请补充"))
            openEntry(o.put("src", "ocr").put("raw", (o.optString("note").let { if (it.isNotEmpty()) "$it · " else "" }) + T("截图")).apply { if (optLong("ts") == 0L) put("ts", System.currentTimeMillis()) })
        }
    }

    // ---------- 语音 ----------
    private var sr: SpeechRecognizer? = null
    private var voiceLang = "zh-CN"
    private val micPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) startVoiceNow() else voiceErr("perm") }
    private val voiceIntent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val txt = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (txt.isNullOrBlank()) Ui.voice = null else onVoice(txt)
    }
    private fun recIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLang).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    private fun voiceErr(m: String) { Ui.voice = null; Ui.toast(when (m) { "perm" -> T("需要麦克风权限"); "na" -> T("语音识别不可用"); else -> T("没听清，请再说一次") }) }
    private fun onVoice(text: String) {
        Ui.voice = null
        if (text.isBlank()) { Ui.toast(T("没听清，请再说一次")); return }
        parser().parse("voice", text, Book.D.getJSONObject("cats")) { r ->
            val o = r ?: JSONObject()
            if (Book.amt(o) <= 0) Ui.toast(T("未识别到金额，请补充"))
            openEntry(o.put("src", "voice").put("raw", text).apply { if (optLong("ts") == 0L) put("ts", System.currentTimeMillis()) })
        }
    }
    private fun startVoiceNow() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Ui.voice = null
            try { voiceIntent.launch(recIntent().putExtra(RecognizerIntent.EXTRA_PROMPT, T("请说出要记的账"))) } catch (e: Exception) { voiceErr("na") }
            return
        }
        sr?.destroy(); sr = SpeechRecognizer.createSpeechRecognizer(this)
        var got = false
        sr!!.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) { Ui.voice?.level = ((v + 2) / 12).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { if (!got) voiceErr(if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) "perm" else "miss") }
            override fun onResults(b: Bundle?) { got = true; onVoice(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: "") }
            override fun onPartialResults(b: Bundle?) { b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { if (it.isNotBlank()) Ui.voice?.text = it } }
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        try { sr!!.startListening(recIntent()) } catch (e: Exception) { voiceErr("na") }
    }
    override fun onDestroy() { sr?.destroy(); super.onDestroy() }

    // ---------- Host ----------
    override fun startVoice(lang: String) { voiceLang = lang; if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startVoiceNow() else micPerm.launch(android.Manifest.permission.RECORD_AUDIO) }
    override fun stopVoice() { sr?.stopListening() }
    override fun cancelVoice() { sr?.cancel() }
    override fun pickOcr() = ocrPickL.launch("image/*")
    override fun pickBg() = bgPickL.launch("image/*")
    override fun pickAvatar() = avPickL.launch("image/*")
    override fun restore() = restoreL.launch("*/*")
    override fun exportFile(name: String, mime: String, body: String) {
        try { if (Build.VERSION.SDK_INT >= 29) {
            val cv = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, name); put(MediaStore.Downloads.MIME_TYPE, mime) }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)!!
            contentResolver.openOutputStream(uri)!!.use { it.write(((if (mime.contains("csv")) "\uFEFF" else "") + body).toByteArray()) }
            Ui.toast(T("已保存到 下载/") + name)
        } } catch (_: Exception) {}
        val f = File(cacheDir, name); f.writeText(body)
        val u = FileProvider.getUriForFile(this, "com.tong.bookkeeping.files", f)
        try { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), T("分享"))) } catch (_: Exception) {}
    }
    private fun png(b: Bitmap) = java.io.ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    override fun savePng(b: Bitmap, name: String) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val cv = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/png"); put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Xiaoman") }
                val u = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)!!
                contentResolver.openOutputStream(u)!!.use { it.write(png(b)) }; Ui.toast(T("已保存到相册"))
            } else sharePng(b, name)
        } catch (e: Exception) { Ui.toast(T("保存失败")) }
    }
    override fun sharePng(b: Bitmap, name: String) {
        try { val f = File(cacheDir, name); f.writeBytes(png(b)); val u = FileProvider.getUriForFile(this, "com.tong.bookkeeping.files", f)
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), T("分享海报")))
        } catch (e: Exception) { Ui.toast(T("分享失败")) }
    }
    override fun pinWidget(k: String) = com.tong.bookkeeping.widget.WidgetHub.pin(this, k)
    override fun checkExact() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            val sp = getSharedPreferences("bkflags", 0)
            if (!sp.getBoolean("askedNotif", false)) { sp.edit().putBoolean("askedNotif", true).apply(); requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 5) }
        }
        if (!Fixed.canExact(this) && Build.VERSION.SDK_INT >= 31) {
            Ui.toast(T("请允许「闹钟和提醒」权限，自动扣款才能准点执行"))
            try { startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) } catch (_: Exception) {}
        }
        Fixed.schedule(this)
    }
    override fun bgBitmap(): Bitmap? = BgImage.file(this).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
    override fun avatarBitmap(): Bitmap? = BgImage.avatar(this).takeIf { it.exists() && it.length() > 0 }?.let { BitmapFactory.decodeFile(it.absolutePath) }
}
