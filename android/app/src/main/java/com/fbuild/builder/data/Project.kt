package com.fbuild.builder.data

import org.json.JSONObject
import java.util.UUID

/** Тип источника контента приложения. */
enum class SourceType { URL, HTML_CODE, HTML_FILE, ZIP_FILE }

/** Ориентация экрана. */
enum class OrientationMode { SENSOR, PORTRAIT, LANDSCAPE }

/** Режим панелей навигации. */
enum class NavMode { NONE, TOP_BAR, BOTTOM_BAR, BOTH }

/** Поведение системной кнопки «назад». */
enum class BackBehavior { WEB_BACK, EXIT, CUSTOM_URL }

/** Тема оформления. */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** Режим кэша WebView. */
enum class CacheMode { DEFAULT, NO_CACHE, CACHE_ONLY, CACHE_ELSE_NETWORK }

/** Режим mixed content. */
enum class MixedContentMode { ALWAYS_ALLOW, NEVER_ALLOW, COMPATIBILITY }

/**
 * Полная конфигурация одного приложения, собираемого в fBuild.
 * Все поля сериализуются в JSON (org.json, без внешних зависимостей).
 */
data class Project(
    val id: String = UUID.randomUUID().toString(),
    // --- Идентичность ---
    var name: String = "My App",
    var packageName: String = "com.example.myapp",
    var versionName: String = "1.0.0",
    var versionCode: Int = 1,
    var description: String = "",
    var author: String = "",
    // --- Источник ---
    var sourceType: SourceType = SourceType.URL,
    var sourceUrl: String = "https://example.com",
    var htmlCode: String = DEFAULT_HTML,
    var sourceFileName: String = "",
    // --- Иконка ---
    var iconEmoji: String = "🚀",
    var iconColor: String = "#6750A4",
    var iconImagePath: String = "", // путь в filesDir/icons, пусто = эмодзи
    // --- Сплэш ---
    var splashEnabled: Boolean = true,
    var splashColor: String = "#6750A4",
    var splashDurationMs: Int = 1500,
    var splashText: String = "",
    var splashEmoji: String = "🚀",
    // --- Внешний вид ---
    var primaryColor: String = "#6750A4",
    var backgroundColor: String = "#FFFFFF",
    var statusBarColor: String = "#6750A4",
    var navigationBarColor: String = "#FFFFFF",
    var themeMode: ThemeMode = ThemeMode.SYSTEM,
    var fullscreen: Boolean = false,
    var hideStatusBar: Boolean = false,
    var hideNavigationBar: Boolean = false,
    var keepScreenOn: Boolean = false,
    var orientation: OrientationMode = OrientationMode.SENSOR,
    // --- WebView ---
    var javaScriptEnabled: Boolean = true,
    var domStorageEnabled: Boolean = true,
    var databaseEnabled: Boolean = true,
    var fileAccessEnabled: Boolean = true,
    var contentAccessEnabled: Boolean = true,
    var allowFileAccessFromFileUrls: Boolean = false,
    var allowUniversalAccessFromFileUrls: Boolean = false,
    var zoomEnabled: Boolean = true,
    var builtInZoomControls: Boolean = false,
    var displayZoomControls: Boolean = false,
    var mediaPlaybackRequiresUserGesture: Boolean = true,
    var mixedContent: MixedContentMode = MixedContentMode.COMPATIBILITY,
    var safeBrowsingEnabled: Boolean = true,
    var thirdPartyCookies: Boolean = true,
    var cacheMode: CacheMode = CacheMode.DEFAULT,
    var customUserAgent: String = "",
    var pullToRefresh: Boolean = false,
    var offlineCache: Boolean = true,
    var offlinePageHtml: String = "",
    // --- Навигация ---
    var navMode: NavMode = NavMode.BOTTOM_BAR,
    var showTitle: Boolean = true,
    var backBehavior: BackBehavior = BackBehavior.WEB_BACK,
    var customBackUrl: String = "",
    // --- Разрешения ---
    var permCamera: Boolean = false,
    var permMicrophone: Boolean = false,
    var permLocation: Boolean = false,
    var permStorage: Boolean = false,
    var permNotifications: Boolean = false,
    var permContacts: Boolean = false,
    var permPhoneState: Boolean = false,
    // --- Продвинутое ---
    var customCss: String = "",
    var customJs: String = "",
    var customHeadersJson: String = "{}",
    var admobAppId: String = "",
    var analyticsId: String = "",
    // --- Мета ---
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id)
        o.put("name", name)
        o.put("packageName", packageName)
        o.put("versionName", versionName)
        o.put("versionCode", versionCode)
        o.put("description", description)
        o.put("author", author)
        o.put("sourceType", sourceType.name)
        o.put("sourceUrl", sourceUrl)
        o.put("htmlCode", htmlCode)
        o.put("sourceFileName", sourceFileName)
        o.put("iconEmoji", iconEmoji)
        o.put("iconColor", iconColor)
        o.put("iconImagePath", iconImagePath)
        o.put("splashEnabled", splashEnabled)
        o.put("splashColor", splashColor)
        o.put("splashDurationMs", splashDurationMs)
        o.put("splashText", splashText)
        o.put("splashEmoji", splashEmoji)
        o.put("primaryColor", primaryColor)
        o.put("backgroundColor", backgroundColor)
        o.put("statusBarColor", statusBarColor)
        o.put("navigationBarColor", navigationBarColor)
        o.put("themeMode", themeMode.name)
        o.put("fullscreen", fullscreen)
        o.put("hideStatusBar", hideStatusBar)
        o.put("hideNavigationBar", hideNavigationBar)
        o.put("keepScreenOn", keepScreenOn)
        o.put("orientation", orientation.name)
        o.put("javaScriptEnabled", javaScriptEnabled)
        o.put("domStorageEnabled", domStorageEnabled)
        o.put("databaseEnabled", databaseEnabled)
        o.put("fileAccessEnabled", fileAccessEnabled)
        o.put("contentAccessEnabled", contentAccessEnabled)
        o.put("allowFileAccessFromFileUrls", allowFileAccessFromFileUrls)
        o.put("allowUniversalAccessFromFileUrls", allowUniversalAccessFromFileUrls)
        o.put("zoomEnabled", zoomEnabled)
        o.put("builtInZoomControls", builtInZoomControls)
        o.put("displayZoomControls", displayZoomControls)
        o.put("mediaPlaybackRequiresUserGesture", mediaPlaybackRequiresUserGesture)
        o.put("mixedContent", mixedContent.name)
        o.put("safeBrowsingEnabled", safeBrowsingEnabled)
        o.put("thirdPartyCookies", thirdPartyCookies)
        o.put("cacheMode", cacheMode.name)
        o.put("customUserAgent", customUserAgent)
        o.put("pullToRefresh", pullToRefresh)
        o.put("offlineCache", offlineCache)
        o.put("offlinePageHtml", offlinePageHtml)
        o.put("navMode", navMode.name)
        o.put("showTitle", showTitle)
        o.put("backBehavior", backBehavior.name)
        o.put("customBackUrl", customBackUrl)
        o.put("permCamera", permCamera)
        o.put("permMicrophone", permMicrophone)
        o.put("permLocation", permLocation)
        o.put("permStorage", permStorage)
        o.put("permNotifications", permNotifications)
        o.put("permContacts", permContacts)
        o.put("permPhoneState", permPhoneState)
        o.put("customCss", customCss)
        o.put("customJs", customJs)
        o.put("customHeadersJson", customHeadersJson)
        o.put("admobAppId", admobAppId)
        o.put("analyticsId", analyticsId)
        o.put("createdAt", createdAt)
        o.put("updatedAt", updatedAt)
        return o
    }

    companion object {
        const val DEFAULT_HTML = "<!DOCTYPE html>\n<html lang=\"ru\">\n<head>\n<meta charset=\"UTF-8\">\n<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n<title>My App</title>\n<style>\nbody{font-family:system-ui,sans-serif;margin:0;padding:24px;background:#f5f5f5;color:#222}\nh1{color:#6750A4}\n.card{background:#fff;border-radius:16px;padding:20px;box-shadow:0 2px 8px rgba(0,0,0,.1)}\nbutton{background:#6750A4;color:#fff;border:0;border-radius:12px;padding:12px 20px;font-size:16px}\n</style>\n</head>\n<body>\n<div class=\"card\">\n<h1>🚀 Hello from fBuild!</h1>\n<p>Это ваше приложение. Отредактируйте HTML-код в fBuild Builder или загрузите свой сайт.</p>\n<button onclick=\"alert('Работает!')\">Нажмите меня</button>\n</div>\n</body>\n</html>"

        private inline fun <reified E : Enum<E>> enumOf(json: JSONObject, key: String, default: E): E =
            runCatching { enumValueOf<E>(json.optString(key, default.name)) }.getOrDefault(default)

        fun fromJson(json: JSONObject): Project = Project(
            id = json.optString("id", UUID.randomUUID().toString()),
            name = json.optString("name", "My App"),
            packageName = json.optString("packageName", "com.example.myapp"),
            versionName = json.optString("versionName", "1.0.0"),
            versionCode = json.optInt("versionCode", 1),
            description = json.optString("description", ""),
            author = json.optString("author", ""),
            sourceType = enumOf(json, "sourceType", SourceType.URL),
            sourceUrl = json.optString("sourceUrl", "https://example.com"),
            htmlCode = json.optString("htmlCode", DEFAULT_HTML),
            sourceFileName = json.optString("sourceFileName", ""),
            iconEmoji = json.optString("iconEmoji", "🚀"),
            iconColor = json.optString("iconColor", "#6750A4"),
            iconImagePath = json.optString("iconImagePath", ""),
            splashEnabled = json.optBoolean("splashEnabled", true),
            splashColor = json.optString("splashColor", "#6750A4"),
            splashDurationMs = json.optInt("splashDurationMs", 1500),
            splashText = json.optString("splashText", ""),
            splashEmoji = json.optString("splashEmoji", "🚀"),
            primaryColor = json.optString("primaryColor", "#6750A4"),
            backgroundColor = json.optString("backgroundColor", "#FFFFFF"),
            statusBarColor = json.optString("statusBarColor", "#6750A4"),
            navigationBarColor = json.optString("navigationBarColor", "#FFFFFF"),
            themeMode = enumOf(json, "themeMode", ThemeMode.SYSTEM),
            fullscreen = json.optBoolean("fullscreen", false),
            hideStatusBar = json.optBoolean("hideStatusBar", false),
            hideNavigationBar = json.optBoolean("hideNavigationBar", false),
            keepScreenOn = json.optBoolean("keepScreenOn", false),
            orientation = enumOf(json, "orientation", OrientationMode.SENSOR),
            javaScriptEnabled = json.optBoolean("javaScriptEnabled", true),
            domStorageEnabled = json.optBoolean("domStorageEnabled", true),
            databaseEnabled = json.optBoolean("databaseEnabled", true),
            fileAccessEnabled = json.optBoolean("fileAccessEnabled", true),
            contentAccessEnabled = json.optBoolean("contentAccessEnabled", true),
            allowFileAccessFromFileUrls = json.optBoolean("allowFileAccessFromFileUrls", false),
            allowUniversalAccessFromFileUrls = json.optBoolean("allowUniversalAccessFromFileUrls", false),
            zoomEnabled = json.optBoolean("zoomEnabled", true),
            builtInZoomControls = json.optBoolean("builtInZoomControls", false),
            displayZoomControls = json.optBoolean("displayZoomControls", false),
            mediaPlaybackRequiresUserGesture = json.optBoolean("mediaPlaybackRequiresUserGesture", true),
            mixedContent = enumOf(json, "mixedContent", MixedContentMode.COMPATIBILITY),
            safeBrowsingEnabled = json.optBoolean("safeBrowsingEnabled", true),
            thirdPartyCookies = json.optBoolean("thirdPartyCookies", true),
            cacheMode = enumOf(json, "cacheMode", CacheMode.DEFAULT),
            customUserAgent = json.optString("customUserAgent", ""),
            pullToRefresh = json.optBoolean("pullToRefresh", false),
            offlineCache = json.optBoolean("offlineCache", true),
            offlinePageHtml = json.optString("offlinePageHtml", ""),
            navMode = enumOf(json, "navMode", NavMode.NONE),
            showTitle = json.optBoolean("showTitle", true),
            backBehavior = enumOf(json, "backBehavior", BackBehavior.WEB_BACK),
            customBackUrl = json.optString("customBackUrl", ""),
            permCamera = json.optBoolean("permCamera", false),
            permMicrophone = json.optBoolean("permMicrophone", false),
            permLocation = json.optBoolean("permLocation", false),
            permStorage = json.optBoolean("permStorage", false),
            permNotifications = json.optBoolean("permNotifications", false),
            permContacts = json.optBoolean("permContacts", false),
            permPhoneState = json.optBoolean("permPhoneState", false),
            customCss = json.optString("customCss", ""),
            customJs = json.optString("customJs", ""),
            customHeadersJson = json.optString("customHeadersJson", "{}"),
            admobAppId = json.optString("admobAppId", ""),
            analyticsId = json.optString("analyticsId", ""),
            createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = json.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
