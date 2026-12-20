// 导入 java.util.Properties 用于读取签名配置文件
// （在 Kotlin DSL 里 "java" 会被解析成 java 插件扩展，必须用 import 才能引用 java.util 包）
import groovy.json.JsonSlurper
import java.net.HttpURLConnection
import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // 构建期收集所有依赖的许可信息，生成 aboutlibraries.json 供许可页读取
    alias(libs.plugins.aboutlibraries.plugin)
}

// 将仓库 docs/ 下的 Markdown 复制到构建产物，保证 GitHub 与 App 使用同一份来源文件：
// - PRIVACY_POLICY.md / TERMS_OF_SERVICE.md：法律文档页离线渲染
// - CHANGELOG.md（中文）/ CHANGELOG.en.md（英文）：「检查更新」页展示当前版本的更新日志
//   （不联网即可显示；按当前应用语言选择文件，缺一个时回退到另一个）
val copyDocsAssets by tasks.registering(Copy::class) {
    from(rootProject.file("docs")) {
        include("PRIVACY_POLICY.md", "TERMS_OF_SERVICE.md", "CHANGELOG*.md")
    }
    into(layout.buildDirectory.dir("generated/docsAssets"))
}

// 打包期拉取贡献者：请求 GitHub 贡献者 API，下载头像并生成 contributors.json 作为 assets 打包进应用。
// 这样贡献者列表随每次构建自动更新，运行时完全离线；网络失败时退回 app/contributors-fallback 的静态清单。
val fetchContributors by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/contributorsAssets")
    val fallbackDir = rootProject.file("app/contributors-fallback")
    outputs.dir(outputDir)
    // 每次构建都重新拉取，保证新贡献者能随下一次打包自动进入应用
    outputs.upToDateWhen { false }
    doLast {
        val outRoot = outputDir.get().asFile
        outRoot.deleteRecursively()
        outRoot.mkdirs()

        val apiUrl = "https://api.github.com/repos/hrsthrt74/exTile/contributors?per_page=100"
        val timeoutMs = 8_000

        fun fetchBytes(url: String): ByteArray {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                // GitHub API 要求必须携带 User-Agent，否则直接 403
                setRequestProperty("User-Agent", "exTile-Android")
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    error("HTTP ${connection.responseCode} for $url")
                }
                return connection.inputStream.use { it.readBytes() }
            } finally {
                connection.disconnect()
            }
        }

        try {
            val body = fetchBytes(apiUrl).toString(Charsets.UTF_8)
            @Suppress("UNCHECKED_CAST")
            val items = JsonSlurper().parseText(body) as List<Map<String, Any?>>
            val entries = mutableListOf<Map<String, String>>()
            val avatarDir = outRoot.resolve("contributors").apply { mkdirs() }
            items.forEach { item ->
                val login = (item["login"] as? String)?.takeIf { it.isNotBlank() } ?: return@forEach
                // 文件名只保留字母数字下划线，避免不同 login 中的特殊字符产生非法资源名
                val safeName = login.replace(Regex("[^A-Za-z0-9_]"), "_")
                val avatarUrl = (item["avatar_url"] as? String)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { if (it.contains("?")) "$it&s=160" else "$it?s=160" }
                    ?: "https://github.com/$login.png?size=160"
                val avatarBytes = fetchBytes(avatarUrl)
                avatarDir.resolve("avatar_$safeName.png").writeBytes(avatarBytes)
                entries += mapOf(
                    "name" to login,
                    "login" to login,
                    "avatar" to "contributors/avatar_$safeName.png",
                )
            }
            if (entries.isEmpty()) error("empty contributors list")

            val json = entries.joinToString(prefix = "[\n", postfix = "\n]\n", separator = ",\n") { entry ->
                "  {\n" +
                    "    \"name\": \"${entry["name"]}\",\n" +
                    "    \"login\": \"${entry["login"]}\",\n" +
                    "    \"avatar\": \"${entry["avatar"]}\"\n" +
                    "  }"
            }
            outRoot.resolve("contributors").resolve("contributors.json").writeText(json, Charsets.UTF_8)
            logger.lifecycle("fetchContributors: fetched ${entries.size} contributors from GitHub")
        } catch (e: Exception) {
            logger.warn("fetchContributors: failed (${e.message}), falling back to bundled snapshot")
            outRoot.deleteRecursively()
            fallbackDir.copyRecursively(outRoot, overwrite = true)
        }
    }
}

// 读取项目根目录下的 keystore.properties（含签名密码等敏感信息，已被 .gitignore 忽略）
val keystoreProperties = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.hrsthrt74.qstile"
    // miuix 0.9.5-beta01 起要求 compileSdk 37.2（其内部使用了该版本新增的 API）。
    // AGP 9.x 通过 release(minorApiLevel) 指定次版本号，与 miuix 自身构建配置保持一致。
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    // release 签名配置：仅当 keystore.properties 存在且填写完整时才生效，
    // 缺失时保持默认（unsigned），避免其他人克隆仓库后构建失败
    signingConfigs {
        if (
            keystoreProperties["storeFile"] != null &&
            keystoreProperties["storePassword"] != null &&
            keystoreProperties["keyAlias"] != null &&
            keystoreProperties["keyPassword"] != null
        ) {
            create("release") {
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    defaultConfig {
        applicationId = "com.hrsthrt74.qstile"
        minSdk = 34
        targetSdk = 36
        versionCode = 4
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 构建时间：崩溃报告（CrashHandler）的 Build Time 字段用它。
        // 用户反馈闪退时，靠它能区分「是哪个批次打出来的包」——
        // versionName 只到版本号粒度，同一个版本可能对应多次本地/CI 构建。
        buildConfigField("long", "BUILD_TIMESTAMP_MS", "${System.currentTimeMillis()}L")
    }

    buildTypes {
        debug {
            // 调试包使用独立的 applicationId 后缀，使 debug 与 release 可以同时安装在同一台设备上，
            // 且两者的数据目录、Shizuku 授权、磁贴配置互不干扰。
            applicationIdSuffix = ".debug"
            // 变体名写进崩溃报告：release 开了混淆，堆栈里的类名是重命名后的，
            // 必须知道该用哪个变体的 mapping.txt 才能还原。
            buildConfigField("String", "APP_VARIANT_NAME", "\"debug\"")
        }
        release {
            buildConfigField("String", "APP_VARIANT_NAME", "\"release\"")
            isMinifyEnabled = true
            isShrinkResources = true
            // 挂载上面的签名配置，使 assembleRelease 直接产出已签名的 APK
            signingConfig = signingConfigs.findByName("release")
            // proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        // Java 21：miuix-nav 的 `NavEntryBuilder.entry<T>` 是 reified inline 函数，
        // 而该库自身按 JVM target 21 编译；工程侧低于 21 时 Kotlin 会直接拒绝内联
        // （"Cannot inline bytecode built with JVM target 21 into bytecode ... target 11"）。
        // minSdk 33 + AGP 9 的 D8 会把 Java 21 字节码正确 desugar，不影响运行。
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        aidl = true
        // 生成 BuildConfig：磁贴 spec 与 Shizuku 组件名需要用 APPLICATION_ID 区分 release/debug，
        // debug 变体带 .debug 后缀时不能继续硬编码 release 包名。
        buildConfig = true
    }

    // 使用确定的生成目录，避免 Android SourceSet API 拒绝 Provider 类型目录。
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/docsAssets").get().asFile)
    // 打包期生成的贡献者清单与头像（contributors/contributors.json + contributors/avatar_*.png）
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/contributorsAssets").get().asFile)
}

// Android 资源任务不会自动依赖自定义 Copy 任务，因此显式建立构建顺序。
tasks.named("preBuild") {
    dependsOn(copyDocsAssets)
    dependsOn(fetchContributors)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    // SplashScreen 兼容库：安装启动画面并支持 keepOnScreenCondition 挂屏控制
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.miuix.ui)
    // 0.9.5-rc03：旧的 miuix-icons / miuix-glass-icons 已被 miuix-icons-symbol 取代
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.material)
    // 官方导航运行时：单 Activity 的子页面转场（NavDisplay + NavTransitions.MiuixDefault）
    implementation(libs.miuix.nav)
    implementation(libs.reorderable)
    implementation(libs.devicecompat)
    implementation(libs.clarity.compose)
    implementation(libs.markwon.core)
    // kyant shapes：连续曲率形状库（提供 Capsule() 等），用于玻璃底栏的胶囊轮廓
    implementation(libs.shapes)
    // AboutLibraries 核心库：解析插件生成的许可数据
    implementation(libs.aboutlibraries.core)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
