package com.fbuild.builder.runtime

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.fbuild.builder.data.Project
import com.fbuild.builder.data.ZipImporter
import org.json.JSONObject
import java.io.File

/**
 * Единый движок WebView: применяет все настройки проекта
 * (предпросмотр в редакторе и Runtime-режим).
 */
object WebViewEngine {

    private const val TAG = "WebViewEngine"

    /** Разбор кастомных HTTP-заголовков из JSON. */
    fun parseHeaders(project: Project): Map<String, String> {
        if (project.customHeadersJson.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(project.customHeadersJson)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { map[it] = obj.optString(it) }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /** Применение всех настроек WebView из проекта. */
    fun applySettings(
        webView: WebView,
        project: Project,
        onProgress: (Int) -> Unit = {},
        onShowFileChooser: ((ValueCallback<Array<Uri>>, Intent) -> Unit)? = null
    ) {
        val s = webView.settings
        s.javaScriptEnabled = project.javaScriptEnabled
        s.domStorageEnabled = project.domStorageEnabled
        s.databaseEnabled = project.databaseEnabled
        s.allowFileAccess = project.fileAccessEnabled
        s.allowContentAccess = project.contentAccessEnabled
        s.allowFileAccessFromFileURLs = project.allowFileAccessFromFileUrls
        s.allowUniversalAccessFromFileURLs = project.allowUniversalAccessFromFileUrls
        s.setSupportZoom(project.zoomEnabled)
        s.builtInZoomControls = project.builtInZoomControls
        s.displayZoomControls = project.displayZoomControls
        s.mediaPlaybackRequiresUserGesture = project.mediaPlaybackRequiresUserGesture
        s.setGeolocationEnabled(true)
        s.loadsImagesAutomatically = true
        s.cacheMode = when (project.cacheMode) {
            com.fbuild.builder.data.CacheMode.NO_CACHE -> WebSettings.LOAD_NO_CACHE
            com.fbuild.builder.data.CacheMode.CACHE_ONLY -> WebSettings.LOAD_CACHE_ONLY
            com.fbuild.builder.data.CacheMode.CACHE_ELSE_NETWORK -> WebSettings.LOAD_CACHE_ELSE_NETWORK
            com.fbuild.builder.data.CacheMode.DEFAULT -> WebSettings.LOAD_DEFAULT
        }
        s.mixedContentMode = when (project.mixedContent) {
            com.fbuild.builder.data.MixedContentMode.ALWAYS_ALLOW -> WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            com.fbuild.builder.data.MixedContentMode.NEVER_ALLOW -> WebSettings.MIXED_CONTENT_NEVER_ALLOW
            com.fbuild.builder.data.MixedContentMode.COMPATIBILITY -> WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        if (project.customUserAgent.isNotBlank()) s.userAgentString = project.customUserAgent
        try {
            androidx.webkit.WebSettingsCompat.setSafeBrowsingEnabled(s, project.safeBrowsingEnabled)
        } catch (e: Exception) {
            // WebView слишком старый — пропускаем
        }

        val cookies = android.webkit.CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(webView, project.thirdPartyCookies)

        webView.webViewClient = createClient(project)
        webView.webChromeClient = createChromeClient(project, onProgress, onShowFileChooser)
    }

    /** Загрузка контента проекта в WebView. */
    fun loadProject(webView: WebView, project: Project, context: android.content.Context) {
        when (project.sourceType) {
            com.fbuild.builder.data.SourceType.URL -> {
                val url = project.sourceUrl.trim()
                if (url.isNotBlank()) webView.loadUrl(url, parseHeaders(project))
            }
            com.fbuild.builder.data.SourceType.HTML_CODE -> {
                webView.loadDataWithBaseURL(null, project.htmlCode, "text/html", "UTF-8", null)
            }
            com.fbuild.builder.data.SourceType.HTML_FILE,
            com.fbuild.builder.data.SourceType.ZIP_FILE -> {
                val assets = ZipImporter.assetsDir(context, project.id)
                val index = File(assets, "index.html")
                if (index.exists()) {
                    webView.loadUrl(Uri.fromFile(index).toString())
                } else {
                    webView.loadDataWithBaseURL(null, project.htmlCode, "text/html", "UTF-8", null)
                }
            }
        }
    }

    /** Инжекция кастомных CSS и JS после загрузки страницы. */
    fun injectCustom(webView: WebView, project: Project) {
        if (project.customCss.isNotBlank()) {
            val css = JSONObject.quote(project.customCss)
            webView.evaluateJavascript(
                "(function(){var s=document.createElement('style');s.textContent=$css;" +
                    "document.head.appendChild(s);})()", null
            )
        }
        if (project.customJs.isNotBlank()) {
            webView.evaluateJavascript(project.customJs, null)
        }
    }

    private fun createClient(project: Project): WebViewClient {
        return object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                // Внешние схемы открываем в других приложениях
                if (url.startsWith("tel:") || url.startsWith("mailto:") ||
                    url.startsWith("sms:") || url.startsWith("intent:")
                ) {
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
                injectCustom(view, project)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame && project.offlineCache && project.offlinePageHtml.isNotBlank()) {
                    view.loadDataWithBaseURL(null, project.offlinePageHtml, "text/html", "UTF-8", null)
                }
            }
        }
    }

    private fun createChromeClient(
        project: Project,
        onProgress: (Int) -> Unit,
        onShowFileChooser: ((ValueCallback<Array<Uri>>, Intent) -> Unit)?
    ): WebChromeClient {
        return object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                onProgress(newProgress)
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                Log.d(TAG, "[${consoleMessage.messageLevel()}] ${consoleMessage.message()}")
                return true
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                val chooser = onShowFileChooser ?: return false
                val intent = fileChooserParams.createIntent()
                chooser(filePathCallback, intent)
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                val granted = request.resources.any { res ->
                    (res == PermissionRequest.RESOURCE_VIDEO_CAPTURE && project.permCamera) ||
                        (res == PermissionRequest.RESOURCE_AUDIO_CAPTURE && project.permMicrophone)
                }
                if (granted) request.grant(request.resources) else request.deny()
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                callback.invoke(origin, project.permLocation, false)
            }
        }
    }
}
