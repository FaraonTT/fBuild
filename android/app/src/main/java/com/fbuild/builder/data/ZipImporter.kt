package com.fbuild.builder.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Импорт контента: ZIP-архивы, HTML-файлы, изображения иконок.
 * Файлы проектов хранятся в filesDir/projects/<id>/assets и .../icons.
 */
object ZipImporter {

    data class ImportResult(
        val success: Boolean,
        val message: String,
        val fileCount: Int = 0,
        val hasIndexHtml: Boolean = false
    )

    fun projectDir(context: Context, projectId: String): File =
        File(context.filesDir, "projects/$projectId").apply { mkdirs() }

    fun assetsDir(context: Context, projectId: String): File =
        File(projectDir(context, projectId), "assets").apply { mkdirs() }

    fun iconsDir(context: Context, projectId: String): File =
        File(projectDir(context, projectId), "icons").apply { mkdirs() }

    /** Распаковка ZIP в assets проекта. Защита от Zip-Slip. */
    fun importZip(context: Context, projectId: String, uri: Uri): ImportResult {
        val dest = assetsDir(context, projectId)
        dest.deleteRecursively()
        dest.mkdirs()
        var count = 0
        var hasIndex = false
        return try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return ImportResult(false, "Не удалось открыть файл")
            input.use { stream ->
                ZipInputStream(stream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val outFile = File(dest, entry.name)
                        // Защита от Zip-Slip: выход за пределы dest запрещён
                        if (outFile.canonicalPath.startsWith(dest.canonicalPath)) {
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                outFile.outputStream().use { out -> zip.copyTo(out) }
                                count++
                                val n = entry.name.lowercase()
                                if (n == "index.html" || n.endsWith("/index.html")) hasIndex = true
                            }
                        }
                        entry = zip.nextEntry
                    }
                }
            }
            val msg = "Импортировано файлов: $count" +
                if (!hasIndex) ". ⚠️ index.html не найден — приложение может не запуститься" else ""
            ImportResult(true, msg, count, hasIndex)
        } catch (e: Exception) {
            ImportResult(false, "Ошибка импорта ZIP: ${e.message}")
        }
    }

    /** Импорт одного HTML-файла как index.html. */
    fun importHtmlFile(context: Context, projectId: String, uri: Uri): ImportResult {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                ?: return ImportResult(false, "Не удалось прочитать файл")
            val dest = assetsDir(context, projectId)
            File(dest, "index.html").writeText(text, Charsets.UTF_8)
            ImportResult(true, "HTML-файл импортирован как index.html", 1, true)
        } catch (e: Exception) {
            ImportResult(false, "Ошибка импорта HTML: ${e.message}")
        }
    }

    /** Копирование изображения иконки в icons проекта. Возвращает путь или null. */
    fun saveIconImage(context: Context, projectId: String, uri: Uri): String? {
        return try {
            val dir = iconsDir(context, projectId)
            val out = File(dir, "icon_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            out.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    /** Список файлов в assets (для отображения в редакторе). */
    fun listAssetFiles(context: Context, projectId: String): List<String> {
        val dir = assetsDir(context, projectId)
        if (!dir.exists()) return emptyList()
        return dir.walkTopDown().filter { it.isFile }
            .map { it.relativeTo(dir).path }
            .sorted()
            .toList()
    }
}
