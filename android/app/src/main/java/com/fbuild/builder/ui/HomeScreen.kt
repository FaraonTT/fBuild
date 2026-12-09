package com.fbuild.builder.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fbuild.builder.data.Exporter
import com.fbuild.builder.data.Project
import com.fbuild.builder.data.ProjectRepository
import com.fbuild.builder.data.SourceType
import com.fbuild.builder.runtime.RuntimeActivity
import com.fbuild.builder.ui.components.HintText
import com.fbuild.builder.ui.components.RadioRow
import com.fbuild.builder.ui.components.Spacer8
import com.fbuild.builder.ui.components.TextRow
import com.fbuild.builder.util.formatDate
import com.fbuild.builder.util.parseColor
import com.fbuild.builder.util.suggestPackageName
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repo: ProjectRepository,
    onOpenEditor: (String) -> Unit,
    onOpenPreview: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val projects by repo.observeProjects().collectAsState(initial = emptyList())
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                    if (text != null) {
                        val p = Project.fromJson(JSONObject(text))
                        repo.save(p)
                        snackbar.showSnackbar("Конфигурация импортирована: ${p.name}")
                    }
                } catch (e: Exception) {
                    snackbar.showSnackbar("Ошибка импорта: ${e.message}")
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("fBuild Builder") },
                actions = {
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "Импорт конфигурации")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Новый проект") }
            )
        }
    ) { padding ->
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🚀", fontSize = 64.sp)
                    Spacer8()
                    Text("Нет проектов", style = MaterialTheme.typography.titleLarge)
                    HintText("Создайте первое приложение из URL, HTML или ZIP")
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        onOpen = { RuntimeActivity.start(context, project.id) },
                        onPreview = { onOpenPreview(project.id) },
                        onEdit = { onOpenEditor(project.id) },
                        onDuplicate = { scope.launch { repo.duplicate(project.id) } },
                        onDelete = { deleteTarget = project },
                        onExportProject = {
                            scope.launch {
                                try {
                                    val f = Exporter.exportProjectZip(context, project)
                                    Exporter.shareFile(context, f, "application/zip")
                                } catch (e: Exception) {
                                    snackbar.showSnackbar("Ошибка экспорта: ${e.message}")
                                }
                            }
                        },
                        onExportConfig = {
                            scope.launch {
                                try {
                                    val f = Exporter.exportConfigFile(context, project)
                                    Exporter.shareFile(context, f, "application/json")
                                } catch (e: Exception) {
                                    snackbar.showSnackbar("Ошибка экспорта: ${e.message}")
                                }
                            }
                        },
                        onExportHtml = {
                            scope.launch {
                                try {
                                    val f = Exporter.exportHtmlBundle(context, project)
                                    Exporter.shareFile(context, f, "application/zip")
                                } catch (e: Exception) {
                                    snackbar.showSnackbar("Ошибка экспорта: ${e.message}")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showCreate) {
        CreateProjectDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, sourceType ->
                scope.launch {
                    val p = Project(
                        name = name,
                        sourceType = sourceType,
                        packageName = suggestPackageName(name)
                    )
                    repo.save(p)
                    showCreate = false
                    onOpenEditor(p.id)
                }
            }
        )
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить проект?") },
            text = { Text("«${p.name}» и все его файлы будут удалены без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.delete(p.id) }
                    deleteTarget = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onOpen: () -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onExportProject: () -> Unit,
    onExportConfig: () -> Unit,
    onExportHtml: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val iconBitmap = remember(project.iconImagePath) { loadBitmap(project.iconImagePath) }

    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                    .background(parseColor(project.iconColor)),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap, contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Text(project.iconEmoji, fontSize = 28.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    project.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    sourceBadge(project.sourceType) + " • " + formatDate(project.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Меню")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Открыть (Runtime)") },
                        leadingIcon = { Icon(Icons.Filled.PlayArrow, null) },
                        onClick = { menuExpanded = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("Предпросмотр") },
                        leadingIcon = { Icon(Icons.Filled.Visibility, null) },
                        onClick = { menuExpanded = false; onPreview() }
                    )
                    DropdownMenuItem(
                        text = { Text("Редактировать") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Дублировать") },
                        leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text("Экспорт: Android-проект (ZIP)") },
                        leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                        onClick = { menuExpanded = false; onExportProject() }
                    )
                    DropdownMenuItem(
                        text = { Text("Экспорт: конфигурация (JSON)") },
                        leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = { menuExpanded = false; onExportConfig() }
                    )
                    DropdownMenuItem(
                        text = { Text("Экспорт: HTML-бандл (ZIP)") },
                        leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                        onClick = { menuExpanded = false; onExportHtml() }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

private fun sourceBadge(type: SourceType): String = when (type) {
    SourceType.URL -> "🌐 URL"
    SourceType.HTML_CODE -> "💻 HTML-код"
    SourceType.HTML_FILE -> "📄 HTML-файл"
    SourceType.ZIP_FILE -> "📦 ZIP"
}

@Composable
private fun CreateProjectDialog(onDismiss: () -> Unit, onCreate: (String, SourceType) -> Unit) {
    var name by remember { mutableStateOf("My App") }
    var sourceType by remember { mutableStateOf(SourceType.URL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый проект") },
        text = {
            Column {
                TextRow("Название приложения", name, { name = it })
                Spacer8()
                RadioRow("URL", "Сайт по адресу", sourceType == SourceType.URL) { sourceType = SourceType.URL }
                RadioRow("HTML-код", "Встроенный редактор", sourceType == SourceType.HTML_CODE) { sourceType = SourceType.HTML_CODE }
                RadioRow("HTML-файл", "Импорт .html", sourceType == SourceType.HTML_FILE) { sourceType = SourceType.HTML_FILE }
                RadioRow("ZIP-архив", "Готовый сайт в ZIP", sourceType == SourceType.ZIP_FILE) { sourceType = SourceType.ZIP_FILE }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name.ifBlank { "My App" }, sourceType) }) { Text("Создать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

internal fun loadBitmap(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    return try {
        BitmapFactory.decodeFile(path)?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}
