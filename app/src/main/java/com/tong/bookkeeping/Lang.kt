package com.tong.bookkeeping

import android.content.Context
import java.util.Locale

/** 原生端文案：跟随 App 内语言设置（system / zh / en） */
object L {
    fun en(c: Context): Boolean = when (Store.load(c).optString("lang", "system")) {
        "en" -> true; "zh" -> false
        else -> !Locale.getDefault().language.startsWith("zh")
    }
    fun t(c: Context, zh: String, en: String) = if (en(c)) en else zh
}
