import java.util.Properties
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
// 签名信息不随源码分发。可选：在仓库根目录放一个 signing.properties（已被 .gitignore 忽略），或用环境变量 XM_SIGNING 指定路径，
// 内容见 README。没有它时只构建未签名的 release。
val spf = file(System.getenv("XM_SIGNING") ?: "../signing.properties")
val sp = Properties().apply { if (spf.exists()) spf.inputStream().use { load(it) } }
android {
    namespace = "com.tong.bookkeeping"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.tong.bookkeeping"; minSdk = 24; targetSdk = 34
        versionCode = 21; versionName = "2.0.1"
        resourceConfigurations += listOf("zh-rCN", "zh", "en")
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    signingConfigs { create("release") { if (spf.exists()) {
        storeFile = file(sp.getProperty("storeFile")); storePassword = sp.getProperty("storePassword"); keyAlias = sp.getProperty("keyAlias"); keyPassword = sp.getProperty("keyPassword")
    } } }
    buildTypes { release {
        isMinifyEnabled = true; isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        if (spf.exists()) signingConfig = signingConfigs.getByName("release")
    } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources { excludes += listOf("META-INF/*.version", "META-INF/LICENSE*", "META-INF/NOTICE*", "kotlin/**", "DebugProbesKt.bin") } }
}
dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.google.mlkit:text-recognition-chinese:16.0.1")
}
