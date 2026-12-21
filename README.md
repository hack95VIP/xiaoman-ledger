[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md)

# 小满记账 · Xiaoman Ledger

**小得盈满，记下每一笔日常。**

小满记账是一款**本地优先（offline-first）**的 Android 记账 App，使用 Kotlin 和 Jetpack Compose 编写，界面采用 iOS 风格的液态玻璃（毛玻璃）设计。从 v2.0.1 起，它是**完全免费、完全开源**的软件（Apache-2.0）：没有会员、没有内购、没有任何功能或次数限制，所有功能装好就能用。

## ✨ 项目理念

- **100% 免费**：没有会员、没有付费解锁、没有每日次数限制，桌面组件、自动记账、导出、统计、主题等全部功能免费开放。
- **本地优先，数据只属于你**：所有账本数据只保存在手机本机，App 自身不声明网络权限，所有识别和计算都在本机完成。
- **无广告、无追踪**：没有广告 SDK，没有统计、埋点或崩溃上报。
- **数据随时可带走**：支持 JSON 备份 / 恢复和 CSV 导出，换机或备份不受限制。
- **开源透明**：源码完全公开，任何人都可以查看、学习、修改和自行构建。

## 📱 功能一览

### 记账
- **收入 / 支出**：记录金额、分类、日期时间和备注，支持编辑和删除。
- **分类管理**：内置支出分类（餐饮、交通、购物、日用、娱乐、住房、医疗、通讯、人情、其他）和收入分类（工资、奖金、兼职、理财等），可自定义添加、修改分类名称和图标。
- **一键记账**：把常用项目（例如「午饭」）保存为快捷项，点一下就记一笔。
- **账单日历**：按日历查看每天的收支明细。
- **预算**：设置每月预算，首页显示已花、剩余或超支金额。

### 语音与截图记账
- **语音记账**：长按 ＋ 说话，例如「午饭二十五」「昨天打车三十二块五」，由本地规则解析金额、分类和日期。语音转文字由系统自带的语音识别服务完成；需要麦克风权限。
- **截图识别**：选择微信 / 支付宝 / 美团 / 淘宝等付款截图，使用 Google ML Kit 在**本机离线**识别文字，自动提取金额、商户和时间，识别不到的内容可以手动补充。

### 固定支出（自动扣款）
- 管理房租、信用卡还款、手机分期等每月固定支出，设置每月扣款日和时间。
- 打开「自动」后，到扣款日会自动记一笔；如果本月扣款日已经过去，会立即补记。扣款日大于当月天数时，在月末最后一天记账。
- 自动扣款使用系统闹钟，Android 12 及以上需要允许「闹钟和提醒」权限才能准点执行。

### 统计
- **月统计**：本月支出、收入、结余、日均支出、支出构成、每日趋势。
- **年统计**：全年总支出、月均支出、每月趋势。

### 导入导出与分享
- **JSON 备份 / 恢复**：完整导出和恢复账本。
- **CSV 导出**：导出账单，方便在表格软件中查看。
- **分享海报**：把本月收支情况生成海报，可保存到相册或分享。

### 桌面组件（共 8 款，全部免费）

| 组件 | 尺寸 | 说明 |
|---|---|---|
| 今日支出 | 2×1 | 显示今日支出，右下角 ＋ 快速记一笔 |
| 快速记账 | 1×1 | 上半部记一笔，下半部语音记账 |
| 本月预算 | 2×2 | 本月预算使用情况 |
| 收支看板 | 4×2 | 今日 / 本周 / 本月收支概览 |
| 分类环形图 | 2×2 | 本月支出分类占比，拉宽后自动切换横版 |
| 日历热力 | 4×3 | 按天显示支出多少的日历热力图 |
| 固定支出提醒 | 4×2 | 固定支出与下次扣款提醒 |
| 透明玻璃大卡片 | 4×2 | 玻璃风格大卡片，可记一笔 / 语音 / 截图 |

组件会在保存数据、切换主题或语言、固定支出到期、每天 0 点等时机自动刷新。更多实现细节见 [WIDGETS.md](WIDGETS.md)。

### 外观与个性化
- **液态玻璃界面**：彩色流体背景上的玻璃卡片、导航栏和弹层，带边缘折射、高光和色散效果。Android 13 及以上显示完整的 AGSL 折射效果，Android 12 为磨砂模糊，更早的系统为半透明底。
- **外观模式**：浅色 / 暗黑 / 跟随系统。
- **4 款主题色**：小满、蓝紫、薄荷青、橙粉。
- **模块透明度**：调节玻璃卡片的通透程度。
- **自定义背景图**：从相册选择背景，可调节背景变暗和背景模糊。
- **字体大小**：标准 / 大。
- **昵称与头像**：可设置个人昵称和头像。
- **语言**：简体中文 / English / 跟随系统。

## 🔒 权限说明

App 自身的 `AndroidManifest.xml` 不声明网络权限，下面这些权限都只用于本地功能：

| 权限 | 用途 |
|---|---|
| `RECORD_AUDIO` | 语音记账（录音交给系统语音识别） |
| `POST_NOTIFICATIONS` | 固定支出自动记账的通知 |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | 固定支出在设定时间准点记账 |
| `RECEIVE_BOOT_COMPLETED` | 手机重启后重新安排自动记账 |

> **说明**：最终安装包里还会出现 `INTERNET` 和 `ACCESS_NETWORK_STATE` 两项权限。它们不是 App 自己声明的，而是截图识别所用的 Google ML Kit 依赖（经 `com.google.android.datatransport:transport-backend-cct`）自动合并进来的，以前发布的 2.0.0 / 2.0.1 安装包也是如此。截图识别在本机离线完成。

## ⬇️ 下载

已签名的安装包发布在 [GitHub Releases](https://github.com/hack95VIP/xiaoman-ledger/releases)。

- 当前版本：**v2.0.1**（versionCode 21），包名 `com.tong.bookkeeping`。
- 安装包只包含 **`arm64-v8a`** 架构，适用于主流 64 位 Android 手机。
- 系统要求：Android 7.0（API 24）及以上。
- 每个 Release 附带 `SHA256SUMS.txt`，可用于校验下载文件是否完整。
- 已安装旧版小满记账的用户，只要签名相同即可直接覆盖安装升级，账本数据会保留。

## 🛠 从源码构建

需要：JDK 17、Android SDK（compileSdk 34，build-tools 34）。Gradle 由仓库自带的 wrapper 提供（8.7）。

```bash
git clone https://github.com/hack95VIP/xiaoman-ledger.git
cd xiaoman-ledger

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

## 🧩 技术栈

- 语言：Kotlin（JVM 17）
- UI：Jetpack Compose（Material 风格组件、Canvas 自绘玻璃效果）
- 最低系统：Android 7.0（API 24），目标 API 34
- 截图文字识别：Google ML Kit 中文文字识别（设备端离线）
- 构建：Gradle 8.7 + Android Gradle Plugin，R8 代码压缩与资源收缩

## 📦 第三方库

- AndroidX / Jetpack Compose：Apache-2.0。
- **Google ML Kit Chinese Text Recognition**（`com.google.mlkit:text-recognition-chinese`）：用于离线截图识别。它是 Google 的**闭源二进制依赖**，遵循 [ML Kit 的服务条款](https://developers.google.com/ml-kit/terms)，不属于 OSI 开源软件。如果你需要完全开源的构建（例如上架 F-Droid），请去掉这个依赖和 `MainActivity.kt` 里的截图识别部分。

详见 [NOTICE](NOTICE)。

## 📄 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源，Copyright 2026 hack95VIP。
