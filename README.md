# 小满记账 · Xiaoman Ledger

小得盈满，记下每一笔日常。一款本地优先的 Android 记账 App，**完全免费、完全开源**（Apache-2.0）。

> A free, open-source, offline-first bookkeeping app for Android (Jetpack Compose, liquid-glass UI). No ads, no tracking, no in-app purchases, no INTERNET permission.

## 特点

- **100% 免费**：没有会员、没有付费功能、没有每日次数限制，所有功能一开始就可用。
- **数据只在本机**：不申请网络权限（`INTERNET`），没有广告、统计或崩溃上报，数据可以随时导出备份。
- **记账**：收入 / 支出、分类、备注、日历账单、月 / 年统计、预算。
- **语音记账**：长按 ＋ 说话，例如「午饭二十五」「昨天打车三十二块五」，本地规则解析金额、分类和日期（语音转文字由系统语音识别服务完成）。
- **截图识别**：选择微信 / 支付宝 / 美团 / 淘宝的付款截图，离线识别金额、商户和时间（ML Kit 中文文字识别）。
- **固定支出**：房租、信用卡等每月自动记账。
- **一键记账**：常用项目一键记一笔。
- **导入导出**：JSON 备份 / 恢复，CSV 导出，分享海报。
- **桌面组件**：8 款（今日支出、快速记账、本月预算、收支看板、分类环形图、日历热力、固定支出提醒、透明玻璃大卡片），详见 [WIDGETS.md](WIDGETS.md)。
- **外观**：深色 / 浅色 / 跟随系统、4 款主题色、模块透明度、自定义背景图、中文 / English。Android 13+ 有液态玻璃折射效果，Android 12 为磨砂，更早系统为半透明底。

## 构建

需要：JDK 17、Android SDK（compileSdk 34，build-tools 34）。Gradle 由仓库自带的 wrapper 提供（8.7）。

```bash
# 告诉 Gradle Android SDK 在哪（任选其一）
export ANDROID_HOME=/path/to/android-sdk
# 或者新建 local.properties：sdk.dir=/path/to/android-sdk   （该文件已被 .gitignore 忽略）

./gradlew assembleDebug      # 调试包：app/build/outputs/apk/debug/
./gradlew assembleRelease    # 发布包：没有签名配置时是未签名的 APK
```

目前只打包 `arm64-v8a`（见 `app/build.gradle.kts` 里的 `abiFilters`），需要其他架构请自行修改。

### 可选：给发布包签名

签名信息不在仓库里。在仓库根目录新建 `signing.properties`（已被 .gitignore 忽略；也可以用环境变量 `XM_SIGNING` 指向任意路径）：

```properties
storeFile=/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

再执行 `./gradlew assembleRelease`。自己签名的包与官方发布的包签名不同，不能互相覆盖安装。

## 第三方库

- AndroidX / Jetpack Compose：Apache-2.0。
- **Google ML Kit Chinese Text Recognition**（`com.google.mlkit:text-recognition-chinese`）：用于离线截图识别。它是 Google 的**闭源二进制依赖**，遵循 [ML Kit 的服务条款](https://developers.google.com/ml-kit/terms)，不属于 OSI 开源软件。如果你需要完全开源的构建（例如上架 F-Droid），请去掉这个依赖和 `MainActivity.kt` 里的截图识别部分。

详见 [NOTICE](NOTICE)。

## 许可证

[Apache License 2.0](LICENSE)
