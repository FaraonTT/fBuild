package com.fbuild.builder.ui

import android.app.Activity
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.fbuild.builder.data.NavMode
import com.fbuild.builder.data.ProjectRepository
import com.fbuild.builder.runtime.RuntimeActivity
import com.fbuild.builder.runtime.WebViewEngine

/** Живой предпросмотр приложения с применёнными настройками проекта. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    repo: ProjectRepository,
    projectId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val projects by repo.observeProjects().collectAsState(initial = emptyList())
    val project = projects.firstOrNull { it.id == projectId }

    if (project == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Проект не найден")
        }
        return
    }

    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }

    var fileChooserCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project.name + " — предпросмотр") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Назад") }
                },
                actions = {
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(Icons.Filled.Refresh, "Обновить")
                    }
                    IconButton(onClick = { RuntimeActivity.start(context, project.id) }) {
                        Icon(Icons.Filled.PlayArrow, "Открыть как приложение")
                    }
                }
            )
        },
        bottomBar = {
            if (project.navMode == NavMode.BOTTOM_BAR || project.navMode == NavMode.BOTH) {
                NavigationBar {
                    NavigationBarItem(
                        selected = false,
                        onClick = { if (webView?.canGoBack() == true) webView?.goBack() },
                        icon = { Icon(Icons.Filled.ArrowBack, "Назад") },
                        label = { Text("Назад") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { if (webView?.canGoForward() == true) webView?.goForward() },
                        icon = { Icon(Icons.Filled.ArrowForward, "Вперёд") },
                        label = { Text("Вперёд") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { webView?.reload() },
                        icon = { Icon(Icons.Filled.Refresh, "Обновить") },
                        label = { Text("Обновить") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { webView?.let { WebViewEngine.loadProject(it, project, context) } },
                        icon = { Icon(Icons.Filled.Home, "Домой") },
                        label = { Text("Домой") }
                    )
                }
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
                LinearProgressIndicator(
                    progress = progress / 100f,
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
