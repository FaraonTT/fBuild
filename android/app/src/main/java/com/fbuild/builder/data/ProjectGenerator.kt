package com.fbuild.builder.data

/**
 * Генератор standalone Android-приложения из проекта fBuild.
 * Создаёт исходники Kotlin-приложения (WebView-обёртка), которое
 * читает assets/config.json и применяет все настройки проекта.
 */
object ProjectGenerator {

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    fun settingsGradle(): String = """
        pluginManagement {
            repositories {
                google()
                mavenCentral()
                gradlePluginPortal()
            }
        }
        dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                google()
                mavenCentral()
            }
        }
        rootProject.name = "generated-app"
        include(":app")
    """.trimIndent()

    fun rootBuildGradle(): String = """
        plugins {
            alias(libs.plugins.android.application) apply false
            alias(libs.plugins.kotlin.android) apply false
        }
    """.trimIndent()

    fun gradleProperties(): String = """
        org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
        android.useAndroidX=true
        kotlin.code.style=official
    """.trimIndent()

    fun wrapperProperties(): String = """
        distributionBase=GRADLE_USER_HOME
        distributionPath=wrapper/dists
        distributionUrl=https\://services.gradle.org/distributions/gradle-8.7-bin.zip
        networkTimeout=10000
        validateDistributionUrl=true
        zipStoreBase=GRADLE_USER_HOME
        zipStorePath=wrapper/dists
    """.trimIndent()

    fun versionCatalog(): String = """
        [versions]
        agp = "8.5.2"
        kotlin = "2.0.20"
        coreKtx = "1.13.1"
        activityCompose = "1.9.2"
        webkit = "1.10.0"

        [libraries]
        androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
        androidx-activity-ktx = { group = "androidx.activity", name = "activity-ktx", version.ref = "activityCompose" }
        androidx-webkit = { group = "androidx.webkit", name = "webkit", version.ref = "webkit" }

        [plugins]
        android-application = { id = "com.android.application", version.ref = "agp" }
        kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
    """.trimIndent()

    fun appBuildGradle(project: Project): String {
        val version = project.versionName.replace("\"", "")
        return """
            plugins {
                alias(libs.plugins.android.application)
                alias(libs.plugins.kotlin.android)
            }

            android {
                namespace = "${project.packageName}"
                compileSdk = 34

                defaultConfig {
                    applicationId = "${project.packageName}"
                    minSdk = 24
                    targetSdk = 34
                    versionCode = ${project.versionCode}
                    versionName = "$version"
                }

                buildTypes {
                    release {
                        isMinifyEnabled = false
                    }
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                kotlinOptions { jvmTarget = "17" }
            }

            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.activity.ktx)
                implementation(libs.androidx.webkit)
            }
        """.trimIndent()
    }

    fun manifest(project: Project): String {
        val perms = StringBuilder()
        perms.append("    <uses-permission android:name=\"android.permission.INTERNET\" />\n")
        perms.append("    <uses-permission android:name=\"android.permission.ACCESS_NETWORK_STATE\" />\n")
        if (project.permCamera) perms.append("    <uses-permission android:name=\"android.permission.CAMERA\" />\n")
        if (project.permMicrophone) perms.append("    <uses-permission android:name=\"android.permission.RECORD_AUDIO\" />\n")
        if (project.permLocation) {
            perms.append("    <uses-permission android:name=\"android.permission.ACCESS_FINE_LOCATION\" />\n")
            perms.append("    <uses-permission android:name=\"android.permission.ACCESS_COARSE_LOCATION\" />\n")
        }
        if (project.permStorage) {
            perms.append("    <uses-permission android:name=\"android.permission.READ_EXTERNAL_STORAGE\" android:maxSdkVersion=\"32\" />\n")
        }
        if (project.permNotifications) perms.append("    <uses-permission android:name=\"android.permission.POST_NOTIFICATIONS\" />\n")
        if (project.permContacts) perms.append("    <uses-permission android:name=\"android.permission.READ_CONTACTS\" />\n")
        if (project.permPhoneState) perms.append("    <uses-permission android:name=\"android.permission.READ_PHONE_STATE\" />\n")

        return """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

            ${perms.toString().trimEnd()}
                <uses-feature android:name="android.hardware.camera" android:required="false" />
                <uses-feature android:name="android.hardware.microphone" android:required="false" />
                <uses-feature android:name="android.hardware.location" android:required="false" />

                <application
                    android:allowBackup="true"
                    android:icon="@mipmap/ic_launcher"
                    android:label="@string/app_name"
                    android:roundIcon="@mipmap/ic_launcher_round"
                    android:supportsRtl="true"
                    android:theme="@style/Theme.App"
                    android:usesCleartextTraffic="true">

                    <activity
                        android:name=".MainActivity"
                        android:exported="true"
                        android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"
                        android:windowSoftInputMode="adjustResize">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>
            </manifest>
        """.trimIndent()
    }

    fun strings(project: Project): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <string name="app_name">${xmlEscape(project.name)}</string>
        </resources>
    """.trimIndent()

    fun colors(project: Project): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <color name="primary">${xmlEscape(project.primaryColor)}</color>
            <color name="app_background">${xmlEscape(project.backgroundColor)}</color>
            <color name="status_bar">${xmlEscape(project.statusBarColor)}</color>
            <color name="navigation_bar">${xmlEscape(project.navigationBarColor)}</color>
            <color name="icon_background">${xmlEscape(project.iconColor)}</color>
        </resources>
    """.trimIndent()

    fun themes(project: Project): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <style name="Theme.App" parent="android:Theme.Material.NoActionBar">
                <item name="android:windowBackground">@color/app_background</item>
                <item name="android:statusBarColor">@color/status_bar</item>
                <item name="android:navigationBarColor">@color/navigation_bar</item>
            </style>
        </resources>
    """.trimIndent()

    fun adaptiveIcon(project: Project): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
            <background android:drawable="@color/icon_background" />
            <foreground android:drawable="@drawable/ic_launcher_foreground" />
        </adaptive-icon>
    """.trimIndent()

    fun iconForeground(): String = """
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="108dp"
            android:height="108dp"
            android:viewportWidth="108"
            android:viewportHeight="108">
            <path
                android:fillColor="#FFFFFF"
                android:fillType="evenOdd"
                android:pathData="M54,28 A26,26 0 1,0 54,80 A26,26 0 1,0 54,28 Z" />
            <path
                android:fillColor="#FFFFFF"
                android:pathData="M54,40 A14,14 0 1,0 54,68 A14,14 0 1,0 54,40 Z" />
        </vector>
    """.trimIndent()

    fun workflow(project: Project): String = """
        name: Build APK

        on:
          push:
            branches: [main]
          workflow_dispatch:

        jobs:
          build:
            runs-on: ubuntu-latest
            steps:
              - name: Checkout
                uses: actions/checkout@v4

              - name: Set up JDK 17
                uses: actions/setup-java@v4
                with:
                  distribution: temurin
                  java-version: '17'

              - name: Set up Android SDK
                uses: android-actions/setup-android@v3

              - name: Set up Gradle
                uses: gradle/actions/setup-gradle@v3
                with:
                  gradle-version: '8.7'

              - name: Generate Gradle wrapper
                run: gradle wrapper --gradle-version 8.7

              - name: Build debug APK
                run: ./gradlew assembleDebug

              - name: Upload APK
                uses: actions/upload-artifact@v4
                with:
                  name: app-debug
                  path: app/build/outputs/apk/debug/app-debug.apk
    """.trimIndent()

    fun readme(project: Project): String = """
        # ${project.name}

        Сгенерировано в **fBuild Builder**. Package: ${project.packageName}

        ## Сборка APK

        ### Android Studio
        Откройте эту папку в Android Studio и нажмите Run.

        ### Командная строка
        Требуется JDK 17 и Android SDK.
        ```bash
        gradle wrapper --gradle-version 8.7
        ./gradlew assembleDebug
        ```
        APK: app/build/outputs/apk/debug/app-debug.apk

        ### GitHub Actions
        Workflow .github/workflows/build-apk.yml собирает APK автоматически при push в main.

        ## Конфигурация
        Все настройки приложения хранятся в app/src/main/assets/config.json
        и применяются MainActivity при запуске.
    """.trimIndent()

    /** Главный экран standalone-приложения (чистые Views, без Compose). */
    fun mainActivity(project: Project): String {
        val code = """
            package __PACKAGE__

            import android.Manifest
            import android.app.Activity
            import android.content.Intent
            import android.content.pm.ActivityInfo
            import android.graphics.Color
            import android.graphics.drawable.ColorDrawable
            import android.net.Uri
            import android.os.Build
            import android.os.Bundle
            import android.os.Handler
            import android.os.Looper
            import android.util.Log
            import android.view.Gravity
            import android.view.View
            import android.view.ViewGroup
            import android.view.WindowManager
            import android.webkit.ConsoleMessage
            import android.webkit.CookieManager
            import android.webkit.GeolocationPermissions
            import android.webkit.PermissionRequest
            import android.webkit.ValueCallback
            import android.webkit.WebChromeClient
            import android.webkit.WebResourceError
            import android.webkit.WebResourceRequest
            import android.webkit.WebSettings
            import android.webkit.WebView
            import android.webkit.WebViewClient
            import android.widget.Button
            import android.widget.FrameLayout
            import android.widget.LinearLayout
            import android.widget.TextView
            import androidx.activity.ComponentActivity
            import androidx.activity.OnBackPressedCallback
            import androidx.activity.result.contract.ActivityResultContracts
            import androidx.core.view.WindowInsetsCompat
            import androidx.core.view.WindowInsetsControllerCompat
            import androidx.webkit.WebSettingsCompat
            import org.json.JSONObject

            /**
             * Сгенерировано fBuild Builder.
             * Standalone WebView-приложение. Конфигурация: assets/config.json.
             */
            class MainActivity : ComponentActivity() {

                private lateinit var webView: WebView
                private lateinit var config: JSONObject

                private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
                private val fileChooserLauncher = registerForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    val cb = fileChooserCallback
                    fileChooserCallback = null
                    if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                        val data = result.data!!
                        val uris = mutableListOf<Uri>()
                        if (data.clipData != null) {
                            for (i in 0 until data.clipData!!.itemCount) {
                                uris.add(data.clipData!!.getItemAt(i).uri)
                            }
                        } else if (data.data != null) {
                            uris.add(data.data!!)
                        }
                        cb?.onReceiveValue(uris.toTypedArray())
                    } else {
                        cb?.onReceiveValue(null)
                    }
                }

                private val permissionLauncher = registerForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { }

                override fun onCreate(savedInstanceState: Bundle?) {
                    super.onCreate(savedInstanceState)
                    config = JSONObject(assets.open("config.json").bufferedReader().readText())
                    applyWindowAndOrientation()
                    buildUi()
                    requestRuntimePermissions()
                    loadContent()
                    showSplashIfNeeded()
                }

                private fun parseColor(hex: String): Int {
                    return try {
                        Color.parseColor(hex)
                    } catch (e: Exception) {
                        Color.parseColor("#6750A4")
                    }
                }

                private fun applyWindowAndOrientation() {
                    when (config.optString("orientation", "SENSOR")) {
                        "PORTRAIT" -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        "LANDSCAPE" -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        else -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
                    }
                    if (config.optBoolean("keepScreenOn", false)) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    window.setBackgroundDrawable(ColorDrawable(parseColor(config.optString("backgroundColor", "#FFFFFF"))))
                    window.statusBarColor = parseColor(config.optString("statusBarColor", "#6750A4"))
                    window.navigationBarColor = parseColor(config.optString("navigationBarColor", "#FFFFFF"))
                    val controller = WindowInsetsControllerCompat(window, window.decorView)
                    if (config.optBoolean("fullscreen", false) || config.optBoolean("hideStatusBar", false)) {
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    }
                    if (config.optBoolean("fullscreen", false) || config.optBoolean("hideNavigationBar", false)) {
                        controller.hide(WindowInsetsCompat.Type.navigationBars())
                    }
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }

                private fun navButton(text: String, action: () -> Unit): Button {
                    val b = Button(this)
                    b.text = text
                    b.setOnClickListener { action() }
                    b.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    return b
                }

                private fun buildUi() {
                    val root = LinearLayout(this)
                    root.orientation = LinearLayout.VERTICAL
                    val navMode = config.optString("navMode", "NONE")

                    if (navMode == "TOP_BAR" || navMode == "BOTH") {
                        val top = LinearLayout(this)
                        top.orientation = LinearLayout.HORIZONTAL
                        top.setBackgroundColor(parseColor(config.optString("primaryColor", "#6750A4")))
                        if (config.optBoolean("showTitle", true)) {
                            val title = TextView(this)
                            title.text = config.optString("name", "App")
                            title.setTextColor(Color.WHITE)
                            title.textSize = 18f
                            title.gravity = Gravity.CENTER_VERTICAL
                            title.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                            top.addView(title)
                        }
                        top.addView(navButton("◀") { if (webView.canGoBack()) webView.goBack() })
                        top.addView(navButton("▶") { if (webView.canGoForward()) webView.goForward() })
                        top.addView(navButton("↻") { webView.reload() })
                        root.addView(top)
                    }

                    webView = WebView(this)
                    webView.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                    )
                    setupWebView()
                    root.addView(webView)

                    if (navMode == "BOTTOM_BAR" || navMode == "BOTH") {
                        val bottom = LinearLayout(this)
                        bottom.orientation = LinearLayout.HORIZONTAL
                        bottom.setBackgroundColor(parseColor(config.optString("primaryColor", "#6750A4")))
                        bottom.addView(navButton("◀ Назад") { if (webView.canGoBack()) webView.goBack() })
                        bottom.addView(navButton("↻") { webView.reload() })
                        bottom.addView(navButton("⌂ Домой") { loadContent() })
                        root.addView(bottom)
                    }

                    val frame = FrameLayout(this)
                    frame.addView(root)
                    setContentView(frame)
                }

                private fun setupWebView() {
                    val s = webView.settings
                    s.javaScriptEnabled = config.optBoolean("javaScriptEnabled", true)
                    s.domStorageEnabled = config.optBoolean("domStorageEnabled", true)
                    s.databaseEnabled = config.optBoolean("databaseEnabled", true)
                    s.allowFileAccess = config.optBoolean("fileAccessEnabled", true)
                    s.allowContentAccess = config.optBoolean("contentAccessEnabled", true)
                    s.allowFileAccessFromFileURLs = config.optBoolean("allowFileAccessFromFileUrls", false)
                    s.allowUniversalAccessFromFileURLs = config.optBoolean("allowUniversalAccessFromFileUrls", false)
                    s.setSupportZoom(config.optBoolean("zoomEnabled", true))
                    s.builtInZoomControls = config.optBoolean("builtInZoomControls", false)
                    s.displayZoomControls = config.optBoolean("displayZoomControls", false)
                    s.mediaPlaybackRequiresUserGesture = config.optBoolean("mediaPlaybackRequiresUserGesture", true)
                    s.setGeolocationEnabled(true)
                    s.cacheMode = when (config.optString("cacheMode", "DEFAULT")) {
                        "NO_CACHE" -> WebSettings.LOAD_NO_CACHE
                        "CACHE_ONLY" -> WebSettings.LOAD_CACHE_ONLY
                        "CACHE_ELSE_NETWORK" -> WebSettings.LOAD_CACHE_ELSE_NETWORK
                        else -> WebSettings.LOAD_DEFAULT
                    }
                    s.mixedContentMode = when (config.optString("mixedContent", "COMPATIBILITY")) {
                        "ALWAYS_ALLOW" -> WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        "NEVER_ALLOW" -> WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        else -> WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }
                    val ua = config.optString("customUserAgent", "")
                    if (ua.isNotBlank()) s.userAgentString = ua

                    val cookies = CookieManager.getInstance()
                    cookies.setAcceptCookie(true)
                    cookies.setAcceptThirdPartyCookies(webView, config.optBoolean("thirdPartyCookies", true))

                    webView.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url.toString()
                            if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("sms:") || url.startsWith("intent:")) {
                                return try {
                                    view.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    true
                                } catch (e: Exception) {
                                    false
                                }
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            super.onPageFinished(view, url)
                            injectCustom()
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            super.onReceivedError(view, request, error)
                            val offline = config.optString("offlinePageHtml", "")
                            if (request.isForMainFrame && config.optBoolean("offlineCache", true) && offline.isNotBlank()) {
                                view.loadDataWithBaseURL(null, offline, "text/html", "UTF-8", null)
                            }
                        }
                    }

                    webView.webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                            Log.d("AppWebView", m.message())
                            return true
                        }

                        override fun onShowFileChooser(
                            view: WebView,
                            callback: ValueCallback<Array<Uri>>,
                            params: FileChooserParams
                        ): Boolean {
                            fileChooserCallback = callback
                            fileChooserLauncher.launch(params.createIntent())
                            return true
                        }

                        override fun onPermissionRequest(request: PermissionRequest) {
                            val granted = request.resources.any { res ->
                                (res == PermissionRequest.RESOURCE_VIDEO_CAPTURE && config.optBoolean("permCamera", false)) ||
                                    (res == PermissionRequest.RESOURCE_AUDIO_CAPTURE && config.optBoolean("permMicrophone", false))
                            }
                            if (granted) request.grant(request.resources) else request.deny()
                        }

                        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                            callback.invoke(origin, config.optBoolean("permLocation", false), false)
                        }
                    }

                    onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                        override fun handleOnBackPressed() {
                            when (config.optString("backBehavior", "WEB_BACK")) {
                                "EXIT" -> finish()
                                "CUSTOM_URL" -> {
                                    val u = config.optString("customBackUrl", "")
                                    if (u.isNotBlank()) webView.loadUrl(u) else finish()
                                }
                                else -> if (webView.canGoBack()) webView.goBack() else finish()
                            }
                        }
                    })
                }

                private fun injectCustom() {
                    val css = config.optString("customCss", "")
                    if (css.isNotBlank()) {
                        val js = "(function(){var s=document.createElement('style');s.textContent=" + JSONObject.quote(css) + ";document.head.appendChild(s);})()"
                        webView.evaluateJavascript(js, null)
                    }
                    val js = config.optString("customJs", "")
                    if (js.isNotBlank()) webView.evaluateJavascript(js, null)
                }

                private fun headers(): Map<String, String> {
                    val raw = config.optString("customHeadersJson", "{}")
                    if (raw.isBlank()) return emptyMap()
                    return try {
                        val obj = JSONObject(raw)
                        val map = mutableMapOf<String, String>()
                        obj.keys().forEach { map[it] = obj.optString(it) }
                        map
                    } catch (e: Exception) {
                        emptyMap()
                    }
                }

                private fun loadContent() {
                    when (config.optString("sourceType", "URL")) {
                        "HTML_CODE" -> webView.loadDataWithBaseURL(null, config.optString("htmlCode", ""), "text/html", "UTF-8", null)
                        "HTML_FILE", "ZIP_FILE" -> webView.loadUrl("file:///android_asset/index.html")
                        else -> {
                            val url = config.optString("sourceUrl", "")
                            if (url.isNotBlank()) webView.loadUrl(url, headers())
                        }
                    }
                }

                private fun requestRuntimePermissions() {
                    val perms = mutableListOf<String>()
                    if (config.optBoolean("permCamera", false)) perms.add(Manifest.permission.CAMERA)
                    if (config.optBoolean("permMicrophone", false)) perms.add(Manifest.permission.RECORD_AUDIO)
                    if (config.optBoolean("permLocation", false)) {
                        perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
                        perms.add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    if (config.optBoolean("permContacts", false)) perms.add(Manifest.permission.READ_CONTACTS)
                    if (config.optBoolean("permPhoneState", false)) perms.add(Manifest.permission.READ_PHONE_STATE)
                    if (config.optBoolean("permNotifications", false) && Build.VERSION.SDK_INT >= 33) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (perms.isNotEmpty()) permissionLauncher.launch(perms.toTypedArray())
                }

                private fun showSplashIfNeeded() {
                    if (!config.optBoolean("splashEnabled", true)) return
                    val overlay = FrameLayout(this)
                    overlay.setBackgroundColor(parseColor(config.optString("splashColor", "#6750A4")))
                    val box = LinearLayout(this)
                    box.orientation = LinearLayout.VERTICAL
                    box.gravity = Gravity.CENTER
                    val emoji = TextView(this)
                    emoji.text = config.optString("splashEmoji", "🚀")
                    emoji.textSize = 72f
                    emoji.gravity = Gravity.CENTER
                    box.addView(emoji)
                    val text = config.optString("splashText", "")
                    if (text.isNotBlank()) {
                        val tv = TextView(this)
                        tv.text = text
                        tv.setTextColor(Color.WHITE)
                        tv.textSize = 20f
                        tv.gravity = Gravity.CENTER
                        box.addView(tv)
                    }
                    val lp = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    lp.gravity = Gravity.CENTER
                    box.layoutParams = lp
                    overlay.addView(box)
                    (window.decorView as? FrameLayout)?.addView(overlay)
                    val duration = config.optInt("splashDurationMs", 1500).toLong()
                    Handler(Looper.getMainLooper()).postDelayed({
                        (overlay.parent as? ViewGroup)?.removeView(overlay)
                    }, duration)
                }

                override fun onDestroy() {
                    webView.destroy()
                    super.onDestroy()
                }
            }
        """.trimIndent()
        return code.replace("__PACKAGE__", project.packageName)
    }
}
