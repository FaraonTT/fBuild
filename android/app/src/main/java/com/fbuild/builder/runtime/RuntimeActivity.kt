package com.fbuild.builder.runtime

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.fbuild.builder.FBuildApp
import com.fbuild.builder.data.BackBehavior
import com.fbuild.builder.data.NavMode
import com.fbuild.builder.data.OrientationMode
import com.fbuild.builder.data.Project
import com.fbuild.builder.ui.theme.FBuildTheme
import com.fbuild.builder.util.parseColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

/**
 * Standalone-режим: приложение работает как готовое приложение из проекта.
 */
class RuntimeActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PROJECT_ID = "extra_project_id"

        fun start(context: Context, projectId: String) {
            context.startActivity(
                Intent(context, RuntimeActivity::class.java).putExtra(EXTRA_PROJECT_ID, projectId)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val projectId = intent.getStringExtra(EXTRA_PROJECT_ID) ?: run {
            finish()
            return
        }
        val repo = (application as FBuildApp).repository
        val project = runBlocking { repo.getById(projectId) } ?: run {
            finish()
            return
        }

        requestedOrientation = when (project.orientation) {
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            OrientationMode.SENSOR -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
        }
        if (project.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = parseColor(project.statusBarColor).toArgb()
        window.navigationBarColor = parseColor(project.navigationBarColor).toArgb()
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (project.fullscreen || project.hideStatusBar) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
        if (project.fullscreen || project.hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        }
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            FBuildTheme {
                RuntimeScreen(project)
            }
        }
    }
}

@Composable
private fun RuntimeScreen(project: Project) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var showSplash by remember { mutableStateOf(project.splashEnabled) }

    var fileChooserCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cb = fileChooserCallback
        fileChooserCallback = null
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val uris = mutableListOf<Uri>()
            if (data.clipData != null) {
                for (i in 0 until data.clipData!!.itemCount) uris.add(data.clipData!!.getItemAt(i).uri)
            } else if (data.data != null) {
                uris.add(data.data!!)
            }
            cb?.onReceiveValue(uris.toTypedArray())
        } else {
            cb?.onReceiveValue(null)
        }
    }

    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(project.id) {
        val perms = buildList {
            if (project.permCamera) add(Manifest.permission.CAMERA)
            if (project.permMicrophone) add(Manifest.permission.RECORD_AUDIO)
            if (project.permLocation) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (project.permContacts) add(Manifest.permission.READ_CONTACTS)
            if (project.permPhoneState) add(Manifest.permission.READ_PHONE_STATE)
            if (project.permNotifications && Build.VERSION.SDK_INT >= 33) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (perms.isNotEmpty()) permLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(showSplash) {
        if (showSplash) {
            delay(project.splashDurationMs.toLong())
            showSplash = false
        }
    }

    BackHandler {
        val wv = webView
        when (project.backBehavior) {
            BackBehavior.EXIT -> (context as? Activity)?.finish()
            BackBehavior.CUSTOM_URL -> {
                if (project.customBackUrl.isNotBlank()) wv?.loadUrl(project.customBackUrl)
                else (context as? Activity)?.finish()
            }
            BackBehavior.WEB_BACK -> {
                if (wv?.canGoBack() == true) wv?.goBack()
                else (context as? Activity)?.finish()
            }
        }
    }

    val primary = parseColor(project.primaryColor)

    Scaffold(
        containerColor = parseColor(project.backgroundColor),
        topBar = {
            if (project.navMode == NavMode.TOP_BAR || project.navMode == NavMode.BOTH) {
                RuntimeBar(
                    color = primary,
                    title = if (project.showTitle) project.name else null,
                    onBack = { if (webView?.canGoBack() == true) webView?.goBack() },
                    onForward = { if (webView?.canGoForward() == true) webView?.goForward() },
                    onReload = { webView?.reload() }
                )
            }
        },
        bottomBar = {
            if (project.navMode == NavMode.BOTTOM_BAR || project.navMode == NavMode.BOTH) {
                RuntimeBar(
                    color = primary,
                    title = null,
                    onBack = { if (webView?.canGoBack() == true) webView?.goBack() },
                    onForward = null,
                    onReload = { webView?.reload() },
                    onHome = { webView?.let { WebViewEngine.loadProject(it, project, context) } }
                )
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).also { wv ->
                        webView = wv
                        WebViewEngine.applySettings(
                            wv, project,
                            onProgress = { progress = it },
                            onShowFileChooser = { cb, intent ->
                                fileChooserCallback = cb
                                fileChooserLauncher.launch(intent)
                            }
                        )
                        WebViewEngine.loadProject(wv, project, ctx)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (progress in 1..99) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = progress / 100f,
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                )
            }
        }
    }

    if (showSplash) {
        Box(
            Modifier.fillMaxSize().background(parseColor(project.splashColor)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(project.splashEmoji, fontSize = 72.sp)
                if (project.splashText.isNotBlank()) {
                    Text(project.splashText, color = Color.White, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun RuntimeBar(
    color: Color,
    title: String?,
    onBack: () -> Unit,
    onForward: (() -> Unit)?,
    onReload: () -> Unit,
    onHome: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().background(color).padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (title != null) {
            Text(
                title, color = Color.White, fontSize = 17.sp,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
        } else {
            Box(Modifier.weight(1f))
        }
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = Color.White) }
        if (onForward != null) {
            IconButton(onClick = onForward) { Icon(Icons.Filled.ArrowForward, "Вперёд", tint = Color.White) }
        }
        IconButton(onClick = onReload) { Icon(Icons.Filled.Refresh, "Обновить", tint = Color.White) }
        if (onHome != null) {
            IconButton(onClick = onHome) { Icon(Icons.Filled.Home, "Домой", tint = Color.White) }
        }
    }
}
