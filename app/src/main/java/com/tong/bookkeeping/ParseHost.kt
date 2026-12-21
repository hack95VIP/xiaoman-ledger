package com.tong.bookkeeping

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONObject

/** 语音 / 截图文字解析：沿用旧版规则脚本 parse.js，在一个不显示的 WebView 里运行（界面本身已全部原生） */
@SuppressLint("SetJavaScriptEnabled")
class ParseHost(c: Context) {
    private val web = WebView(c.applicationContext)
    private var ready = false
    private val queue = mutableListOf<() -> Unit>()
    private var cb: ((JSONObject?) -> Unit)? = null
    inner class J { @JavascriptInterface fun done(s: String) { val f = cb; cb = null; web.post { f?.invoke(try { JSONObject(s) } catch (_: Exception) { null }) } } }
    init {
        web.settings.javaScriptEnabled = true
        web.addJavascriptInterface(J(), "PH")
        web.webViewClient = object : android.webkit.WebViewClient() { override fun onPageFinished(v: WebView, u: String) { ready = true; queue.forEach { it() }; queue.clear() } }
        val js = c.assets.open("parse.js").bufferedReader().readText()
        web.loadDataWithBaseURL("https://local.invalid/", "<html><body><script>$js</script></body></html>", "text/html", "utf-8", null)
    }
    fun parse(kind: String, text: String, cats: JSONObject, done: (JSONObject?) -> Unit) {
        val run = {
            cb = done
            val fn = if (kind == "voice") "parseVoice" else "parseReceipt"
            web.evaluateJavascript("try{var r=BKParse.$fn(${JSONObject.quote(text)},${cats},new Date());PH.done(JSON.stringify(r||{}))}catch(e){PH.done('{}')}", null)
        }
        if (ready) run() else queue.add(run)
    }
}
