package com.tong.bookkeeping

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.util.Locale

/** 文案：键即中文原文；英文沿用旧版对照表（assets/en.json），新增文案在 EXTRA 中补充 */
object I18n {
    var en by mutableStateOf(false)
    private var map: Map<String, String> = emptyMap()
    private val EXTRA = mapOf(
        "小满记账" to "Xiaoman Ledger", "液态玻璃" to "Liquid glass", "本设备支持液态玻璃（AGSL）" to "Liquid glass (AGSL) supported",
        "本设备系统低于 Android 13，玻璃以磨砂效果显示" to "Below Android 13: frosted glass fallback", "小满" to "Xiaoman", "长按 ＋ 说话" to "Hold ＋ to speak",
        "保存图片" to "Save image", "分享" to "Share", "今天" to "Today", "昨天" to "Yesterday", "选择日期时间" to "Pick date & time", "确定" to "OK",
        "小满记账：小得盈满，记下每一笔日常。数据只保存在本机，可在「备份」中导出。" to "Xiaoman Ledger keeps every entry on this device. Export anytime from Backup.",
        "添加到桌面" to "Add to home screen", "当前启动器不支持一键添加，请长按桌面 › 小组件 › 小满记账" to "Your launcher can't pin widgets; long-press home › Widgets › Xiaoman Ledger")
    fun init(c: android.content.Context) {
        if (map.isNotEmpty()) return
        map = try { val o = JSONObject(c.assets.open("en.json").bufferedReader().readText()); o.keys().asSequence().associateWith { o.getString(it) } } catch (_: Exception) { emptyMap() }
    }
    fun resolve() {
        val l = Book.D.optString("lang", "system")
        en = l == "en" || (l == "system" && !Locale.getDefault().language.startsWith("zh"))
    }
    fun t(s: String, vararg a: Any?): String {
        var r = if (en) (EXTRA[s] ?: map[s] ?: s) else s
        a.forEachIndexed { i, v -> r = r.replace("{$i}", v.toString()) }
        return r
    }
}
fun T(s: String, vararg a: Any?) = I18n.t(s, *a)
fun tc(n: String) = if (I18n.en) T(n) else n
fun appName() = if (I18n.en) "Xiaoman Ledger" else "小满记账"
const val APP_FILE = "XiaomanLedger"
