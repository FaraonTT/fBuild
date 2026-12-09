package com.fbuild.builder.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fbuild.builder.data.BackBehavior
import com.fbuild.builder.data.CacheMode
import com.fbuild.builder.data.MixedContentMode
import com.fbuild.builder.data.NavMode
import com.fbuild.builder.data.OrientationMode
import com.fbuild.builder.data.Project
import com.fbuild.builder.data.ProjectRepository
import com.fbuild.builder.data.SourceType
import com.fbuild.builder.data.ThemeMode
import com.fbuild.builder.data.ZipImporter
import com.fbuild.builder.ui.components.CodeRow
import com.fbuild.builder.ui.components.ColorRow
import com.fbuild.builder.ui.components.DropdownRow
import com.fbuild.builder.ui.components.EmojiGrid
import com.fbuild.builder.ui.components.HintText
import com.fbuild.builder.ui.components.RadioRow
import com.fbuild.builder.ui.components.SectionTitle
import com.fbuild.builder.ui.components.SliderRow
import com.fbuild.builder.ui.components.Spacer8
import com.fbuild.builder.ui.components.SwitchRow
import com.fbuild.builder.ui.components.TextRow
import com.fbuild.builder.util.isValidPackageName
import com.fbuild.builder.util.parseColor
import com.fbuild.builder.util.suggestPackageName
import kotlinx.coroutines.launch

private val TABS = listOf(
    "Источник", "Идентичность", "Внешний вид", "WebView",
    "Навигация", "Разрешения", "Дополнительно"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    repo: ProjectRepository,
    projectId: String,
    onBack: () -> Unit,
    onPreview: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val projects by repo.observeProjects().collectAsState(initial = emptyList())
    val initial = projects.firstOrNull { it.id == projectId }

    if (initial == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Проект не найден")
        }
        return
    }

    var project by remember(projectId) { mutableStateOf(initial) }
    var tabIndex by remember { mutableIntStateOf(0) }
    var showDelete by remember { mutableStateOf(false) }

    fun update(mut: Project.() -> Unit) {
        val copy = project.copy()
        copy.mut()
        project = copy
    }

    fun save(onDone: () -> Unit = {}) {
        scope.launch {
            repo.save(project)
            snackbar.showSnackbar("Сохранено")
            onDone()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(project.name) },
                navigationIcon = {
                    IconButton(onClick = { save(onBack) }) {
                        Icon(Icons.Filled.ArrowBack, "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { save(onPreview) }) {
                        Icon(Icons.Filled.Visibility, "Предпросмотр")
                    }
                    TextButton(onClick = { save() }) { Text("Сохранить") }
                }
            )
        },
        bottomBar = {
            ScrollableTabRow(selectedTabIndex = tabIndex) {
                TABS.forEachIndexed { i, title ->
                    Tab(
                        selected = tabIndex == i,
                        onClick = { tabIndex = i },
                        text = { Text(title, fontSize = 12.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tabIndex) {
                0 -> SourceTab(project, ::update, onPreview = { save(onPreview) })
                1 -> IdentityTab(project, ::update)
                2 -> AppearanceTab(project, ::update)
                3 -> WebViewTab(project, ::update)
                4 -> NavigationTab(project, ::update)
                5 -> PermissionsTab(project, ::update)
                6 -> AdvancedTab(project, ::update, onDelete = { showDelete = true })
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Удалить проект?") },
            text = { Text("«${project.name}» будет удалён без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repo.delete(project.id)
                        showDelete = false
                        onBack()
                    }
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Отмена") }
            }
        )
    }
}

// ---------------------------------------------------------------- Источник

@Composable
private fun SourceTab(
    project: Project,
    update: (Project.() -> Unit) -> Unit,
    onPreview: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importMsg by remember { mutableStateOf("") }

    val htmlPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = ZipImporter.importHtmlFile(context, project.id, uri)
                importMsg = res.message
                if (res.success) update { sourceFileName = uri.lastPathSegment ?: "index.html" }
            }
        }
    }

    val zipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = ZipImporter.importZip(context, project.id, uri)
                importMsg = res.message
                if (res.success) update { sourceFileName = uri.lastPathSegment ?: "archive.zip" }
            }
        }
    }

    val assetFiles = remember(project.id, importMsg) {
        ZipImporter.listAssetFiles(context, project.id)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Тип источника")
        RadioRow("URL", "Загружать сайт по адресу", project.sourceType == SourceType.URL) {
            update { sourceType = SourceType.URL }
        }
        RadioRow("HTML-код", "Встроенный редактор HTML", project.sourceType == SourceType.HTML_CODE) {
            update { sourceType = SourceType.HTML_CODE }
        }
        RadioRow("HTML-файл", "Импорт .html с устройства", project.sourceType == SourceType.HTML_FILE) {
            update { sourceType = SourceType.HTML_FILE }
        }
        RadioRow("ZIP-архив", "Готовый сайт/приложение в ZIP", project.sourceType == SourceType.ZIP_FILE) {
            update { sourceType = SourceType.ZIP_FILE }
        }

        when (project.sourceType) {
            SourceType.URL -> {
                SectionTitle("Адрес сайта")
                TextRow(
                    "URL", project.sourceUrl, { update { sourceUrl = it } },
                    placeholder = "https://example.com"
                )
                Spacer8()
                Button(onClick = onPreview) { Text("Открыть предпросмотр") }
            }
            SourceType.HTML_CODE -> {
                SectionTitle("HTML-код")
                CodeRow("HTML", project.htmlCode, { update { htmlCode = it } }, minLines = 14)
                Spacer8()
                Button(onClick = onPreview) { Text("Открыть предпросмотр") }
            }
            SourceType.HTML_FILE -> {
                SectionTitle("HTML-файл")
                Button(onClick = { htmlPicker.launch(arrayOf("text/html", "text/plain")) }) {
                    Text("Выбрать HTML-файл")
                }
                if (project.sourceFileName.isNotBlank()) HintText("Файл: ${project.sourceFileName}")
                if (importMsg.isNotBlank()) HintText(importMsg)
                Spacer8()
                Button(onClick = onPreview) { Text("Открыть предпросмотр") }
            }
            SourceType.ZIP_FILE -> {
                SectionTitle("ZIP-архив")
                Button(onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }) {
                    Text("Выбрать ZIP-архив")
                }
                if (project.sourceFileName.isNotBlank()) HintText("Архив: ${project.sourceFileName}")
                if (importMsg.isNotBlank()) HintText(importMsg)
                if (assetFiles.isNotEmpty()) {
                    SectionTitle("Файлы в архиве (${assetFiles.size})")
                    assetFiles.take(30).forEach { HintText("📄 $it") }
                    if (assetFiles.size > 30) HintText("…и ещё ${assetFiles.size - 30}")
                }
                Spacer8()
                Button(onClick = onPreview) { Text("Открыть предпросмотр") }
            }
        }
        Spacer8()
        HintText("Предпросмотр и Runtime-режим загружают контент с учётом всех настроек WebView.")
    }
}

// ---------------------------------------------------------------- Идентичность

@Composable
private fun IdentityTab(project: Project, update: (Project.() -> Unit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var iconMsg by remember { mutableStateOf("") }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = ZipImporter.saveIconImage(context, project.id, uri)
                if (path != null) update { iconImagePath = path }
                else iconMsg = "Не удалось загрузить изображение"
            }
        }
    }

    val iconBitmap = remember(project.iconImagePath) { loadBitmap(project.iconImagePath) }
    val pkgValid = isValidPackageName(project.packageName)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Основное")
        TextRow("Название приложения", project.name, { update { name = it } })
        TextRow(
            "Package ID", project.packageName, { update { packageName = it } },
            isError = !pkgValid,
            supportingText = if (!pkgValid) "Формат: com.example.myapp (строчные буквы, цифры, точки)" else null
        )
        TextButton(onClick = { update { packageName = suggestPackageName(project.name) } }) {
            Text("Сгенерировать из названия")
        }
        TextRow("Версия (versionName)", project.versionName, { update { versionName = it } })
        TextRow(
            "Код версии (versionCode)", project.versionCode.toString(),
            { update { versionCode = it.toIntOrNull() ?: 1 } }
        )
        TextRow("Описание", project.description, { update { description = it } }, singleLine = false)
        TextRow("Автор", project.author, { update { author = it } })

        SectionTitle("Иконка")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                    .background(parseColor(project.iconColor)),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap, contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Text(project.iconEmoji, fontSize = 32.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Button(onClick = { iconPicker.launch(arrayOf("image/*")) }) {
                    Text("Своё изображение")
                }
                if (project.iconImagePath.isNotBlank()) {
                    TextButton(onClick = { update { iconImagePath = "" } }) {
                        Text("Убрать изображение")
                    }
                }
            }
        }
        if (iconMsg.isNotBlank()) HintText(iconMsg)
        Spacer8()
        EmojiGrid(project.iconEmoji) { update { iconEmoji = it } }
        ColorRow("Цвет иконки", project.iconColor) { update { iconColor = it } }
    }
}

// ---------------------------------------------------------------- Внешний вид

@Composable
private fun AppearanceTab(project: Project, update: (Project.() -> Unit) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Тема")
        DropdownRow(
            "Режим темы",
            listOf("Системная", "Светлая", "Тёмная"),
            when (project.themeMode) {
                ThemeMode.SYSTEM -> "Системная"
                ThemeMode.LIGHT -> "Светлая"
                ThemeMode.DARK -> "Тёмная"
            }
        ) { selected ->
            update {
                themeMode = when (selected) {
                    "Светлая" -> ThemeMode.LIGHT
                    "Тёмная" -> ThemeMode.DARK
                    else -> ThemeMode.SYSTEM
                }
            }
        }
        ColorRow("Основной цвет", project.primaryColor) { update { primaryColor = it } }
        ColorRow("Цвет фона", project.backgroundColor) { update { backgroundColor = it } }
        ColorRow("Цвет статус-бара", project.statusBarColor) { update { statusBarColor = it } }
        ColorRow("Цвет навигационного бара", project.navigationBarColor) { update { navigationBarColor = it } }

        SectionTitle("Сплэш-экран")
        SwitchRow("Показывать сплэш", "Экран загрузки при запуске", project.splashEnabled) {
            update { splashEnabled = it }
        }
        if (project.splashEnabled) {
            ColorRow("Цвет сплэша", project.splashColor) { update { splashColor = it } }
            SliderRow(
                "Длительность", project.splashDurationMs.toFloat(),
                "${project.splashDurationMs} мс", 0f..5000f
            ) { update { splashDurationMs = it.toInt() } }
            TextRow("Текст на сплэше", project.splashText, { update { splashText = it } })
            HintText("Эмодзи сплэша:")
            EmojiGrid(project.splashEmoji) { update { splashEmoji = it } }
        }

        SectionTitle("Экран и ориентация")
        SwitchRow("Полный экран", "Скрыть системные бары", project.fullscreen) {
            update { fullscreen = it }
        }
        SwitchRow("Скрыть статус-бар", null, project.hideStatusBar) {
            update { hideStatusBar = it }
        }
        SwitchRow("Скрыть навигационный бар", null, project.hideNavigationBar) {
            update { hideNavigationBar = it }
        }
        SwitchRow("Не гасить экран", "Keep screen on", project.keepScreenOn) {
            update { keepScreenOn = it }
        }
        DropdownRow(
            "Ориентация",
            listOf("Автоматически", "Портрет", "Альбомная"),
            when (project.orientation) {
                OrientationMode.SENSOR -> "Автоматически"
                OrientationMode.PORTRAIT -> "Портрет"
                OrientationMode.LANDSCAPE -> "Альбомная"
            }
        ) { selected ->
            update {
                orientation = when (selected) {
                    "Портрет" -> OrientationMode.PORTRAIT
                    "Альбомная" -> OrientationMode.LANDSCAPE
                    else -> OrientationMode.SENSOR
                }
            }
        }
    }
}

// ---------------------------------------------------------------- WebView

@Composable
private fun WebViewTab(project: Project, update: (Project.() -> Unit) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Движок WebView")
        SwitchRow("JavaScript", "Включить JS", project.javaScriptEnabled) {
            update { javaScriptEnabled = it }
        }
        SwitchRow("DOM Storage", "localStorage / sessionStorage", project.domStorageEnabled) {
            update { domStorageEnabled = it }
        }
        SwitchRow("База данных", "Web SQL Database", project.databaseEnabled) {
            update { databaseEnabled = it }
        }
        SwitchRow("Доступ к файлам", "file:// доступ", project.fileAccessEnabled) {
            update { fileAccessEnabled = it }
        }
        SwitchRow("Доступ к контенту", "content:// провайдеры", project.contentAccessEnabled) {
            update { contentAccessEnabled = it }
        }
        SwitchRow("Файлы из file:// URL", "allowFileAccessFromFileURLs", project.allowFileAccessFromFileUrls) {
            update { allowFileAccessFromFileUrls = it }
        }
        SwitchRow("Универсальный доступ из file://", "allowUniversalAccessFromFileURLs", project.allowUniversalAccessFromFileUrls) {
            update { allowUniversalAccessFromFileUrls = it }
        }
        SwitchRow("Масштабирование", "Pinch-zoom", project.zoomEnabled) {
            update { zoomEnabled = it }
        }
        SwitchRow("Встроенные кнопки зума", null, project.builtInZoomControls) {
            update { builtInZoomControls = it }
        }
        SwitchRow("Экранные кнопки зума", null, project.displayZoomControls) {
            update { displayZoomControls = it }
        }
        SwitchRow("Медиа только по жесту", "Автоплей только после касания", project.mediaPlaybackRequiresUserGesture) {
            update { mediaPlaybackRequiresUserGesture = it }
        }
        SwitchRow("Безопасный просмотр", "Safe Browsing", project.safeBrowsingEnabled) {
            update { safeBrowsingEnabled = it }
        }
        SwitchRow("Third-party cookies", null, project.thirdPartyCookies) {
            update { thirdPartyCookies = it }
        }

        SectionTitle("Кэш и сеть")
        DropdownRow(
            "Режим кэша",
            listOf("По умолчанию", "Без кэша", "Только кэш", "Кэш или сеть"),
            when (project.cacheMode) {
                CacheMode.DEFAULT -> "По умолчанию"
                CacheMode.NO_CACHE -> "Без кэша"
                CacheMode.CACHE_ONLY -> "Только кэш"
                CacheMode.CACHE_ELSE_NETWORK -> "Кэш или сеть"
            }
        ) { selected ->
            update {
                cacheMode = when (selected) {
                    "Без кэша" -> CacheMode.NO_CACHE
                    "Только кэш" -> CacheMode.CACHE_ONLY
                    "Кэш или сеть" -> CacheMode.CACHE_ELSE_NETWORK
                    else -> CacheMode.DEFAULT
                }
            }
        }
        DropdownRow(
            "Mixed content",
            listOf("Совместимость", "Разрешать всё", "Запрещать"),
            when (project.mixedContent) {
                MixedContentMode.COMPATIBILITY -> "Совместимость"
                MixedContentMode.ALWAYS_ALLOW -> "Разрешать всё"
                MixedContentMode.NEVER_ALLOW -> "Запрещать"
            }
        ) { selected ->
            update {
                mixedContent = when (selected) {
                    "Разрешать всё" -> MixedContentMode.ALWAYS_ALLOW
                    "Запрещать" -> MixedContentMode.NEVER_ALLOW
                    else -> MixedContentMode.COMPATIBILITY
                }
            }
        }
        TextRow(
            "Кастомный User-Agent", project.customUserAgent,
            { update { customUserAgent = it } },
            placeholder = "Оставьте пустым для стандартного"
        )

        SectionTitle("Офлайн и жесты")
        SwitchRow("Pull-to-refresh", "Применяется в экспортированном приложении", project.pullToRefresh) {
            update { pullToRefresh = it }
        }
        SwitchRow("Офлайн-страница", "Показывать при ошибке загрузки", project.offlineCache) {
            update { offlineCache = it }
        }
        if (project.offlineCache) {
            CodeRow("HTML офлайн-страницы", project.offlinePageHtml, { update { offlinePageHtml = it } }, minLines = 5)
        }
    }
}

// ---------------------------------------------------------------- Навигация

@Composable
private fun NavigationTab(project: Project, update: (Project.() -> Unit) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Панели навигации")
        DropdownRow(
            "Режим панелей",
            listOf("Без панелей", "Верхняя", "Нижняя", "Обе"),
            when (project.navMode) {
                NavMode.NONE -> "Без панелей"
                NavMode.TOP_BAR -> "Верхняя"
                NavMode.BOTTOM_BAR -> "Нижняя"
                NavMode.BOTH -> "Обе"
            }
        ) { selected ->
            update {
                navMode = when (selected) {
                    "Верхняя" -> NavMode.TOP_BAR
                    "Нижняя" -> NavMode.BOTTOM_BAR
                    "Обе" -> NavMode.BOTH
                    else -> NavMode.NONE
                }
            }
        }
        SwitchRow("Показывать заголовок", "Название приложения в верхней панели", project.showTitle) {
            update { showTitle = it }
        }

        SectionTitle("Кнопка «назад»")
        DropdownRow(
            "Поведение кнопки «назад»",
            listOf("Назад по истории", "Выход из приложения", "Переход по URL"),
            when (project.backBehavior) {
                BackBehavior.WEB_BACK -> "Назад по истории"
                BackBehavior.EXIT -> "Выход из приложения"
                BackBehavior.CUSTOM_URL -> "Переход по URL"
            }
        ) { selected ->
            update {
                backBehavior = when (selected) {
                    "Выход из приложения" -> BackBehavior.EXIT
                    "Переход по URL" -> BackBehavior.CUSTOM_URL
                    else -> BackBehavior.WEB_BACK
                }
            }
        }
        if (project.backBehavior == BackBehavior.CUSTOM_URL) {
            TextRow(
                "URL при нажатии «назад»", project.customBackUrl,
                { update { customBackUrl = it } },
                placeholder = "https://example.com"
            )
        }
    }
}

// ---------------------------------------------------------------- Разрешения

@Composable
private fun PermissionsTab(project: Project, update: (Project.() -> Unit) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Разрешения приложения")
        HintText("Разрешения добавляются в AndroidManifest и запрашиваются при запуске.")
        SwitchRow("Камера", "Доступ к камере (в т.ч. для WebView)", project.permCamera) {
            update { permCamera = it }
        }
        SwitchRow("Микрофон", "Запись аудио", project.permMicrophone) {
            update { permMicrophone = it }
        }
        SwitchRow("Геолокация", "Точное и приблизительное местоположение", project.permLocation) {
            update { permLocation = it }
        }
        SwitchRow("Хранилище", "Чтение файлов (Android ≤ 12)", project.permStorage) {
            update { permStorage = it }
        }
        SwitchRow("Уведомления", "Push-уведомления (Android 13+)", project.permNotifications) {
            update { permNotifications = it }
        }
        SwitchRow("Контакты", "Чтение контактов", project.permContacts) {
            update { permContacts = it }
        }
        SwitchRow("Состояние телефона", "ID устройства, оператор, сеть", project.permPhoneState) {
            update { permPhoneState = it }
        }
    }
}

// ---------------------------------------------------------------- Дополнительно

@Composable
private fun AdvancedTab(
    project: Project,
    update: (Project.() -> Unit) -> Unit,
    onDelete: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionTitle("Инжекция кода")
        CodeRow("Кастомный CSS", project.customCss, { update { customCss = it } }, minLines = 4)
        CodeRow("Кастомный JavaScript", project.customJs, { update { customJs = it } }, minLines = 4)
        CodeRow(
            "Кастомные HTTP-заголовки (JSON)", project.customHeadersJson,
            { update { customHeadersJson = it } }, minLines = 3
        )
        HintText("Пример: {\"Authorization\": \"Bearer token\"}. Применяются к главному запросу при загрузке URL.")

        SectionTitle("Монетизация и аналитика")
        TextRow("AdMob App ID", project.admobAppId, { update { admobAppId = it } }, placeholder = "ca-app-pub-...")
        TextRow("Analytics ID", project.analyticsId, { update { analyticsId = it } }, placeholder = "G-XXXXXXXXXX")

        SectionTitle("Опасная зона")
        Button(onClick = onDelete) { Text("Удалить проект") }
    }
}
