package com.fbuild.builder.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Экспорт проекта:
 * 1) Готовый Android-проект (ZIP) для сборки APK
 * 2) Конфигурация JSON
 * 3) HTML-бандл (ZIP)
 */
object Exporter {

    fun configJson(project: Project): String = project.toJson().toString(2)

    /** Сборка ZIP с готовым Android-проектом standalone-приложения. */
    fun exportProjectZip(context: Context, project: Project): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val zipFile = File(outDir, "${project.packageName}-project.zip")
        ZipOutputStream(zipFile.outputStream()).use { zip ->
            fun put(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            fun putFile(path: String, file: File) {
                if (file.exists()) {
                    zip.putNextEntry(ZipEntry(path))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            fun putDir(prefix: String, dir: File) {
                if (!dir.exists()) return
                dir.walkTopDown().filter { it.isFile }.forEach {
                    putFile("$prefix/${it.relativeTo(dir).path}", it)
                }
            }

            val pkgPath = project.packageName.replace('.', '/')

            put("settings.gradle.kts", ProjectGenerator.settingsGradle())
            put("build.gradle.kts", ProjectGenerator.rootBuildGradle())
            put("gradle.properties", ProjectGenerator.gradleProperties())
            put("gradle/libs.versions.toml", ProjectGenerator.versionCatalog())
            put("gradle/wrapper/gradle-wrapper.properties", ProjectGenerator.wrapperProperties())
            put("app/build.gradle.kts", ProjectGenerator.appBuildGradle(project))
            put("app/src/main/AndroidManifest.xml", ProjectGenerator.manifest(project))
            put("app/src/main/java/$pkgPath/MainActivity.kt", ProjectGenerator.mainActivity(project))
            put("app/src/main/assets/config.json", configJson(project))

            // Контент приложения
            val assets = ZipImporter.assetsDir(context, project.id)
            if (assets.exists() && assets.listFiles()?.isNotEmpty() == true) {
                putDir("app/src/main/assets", assets)
            } else {
                put("app/src/main/assets/index.html", project.htmlCode)
            }

            // Ресурсы
            put("app/src/main/res/values/strings.xml", ProjectGenerator.strings(project))
            put("app/src/main/res/values/themes.xml", ProjectGenerator.themes(project))
            put("app/src/main/res/values/colors.xml", ProjectGenerator.colors(project))
            put("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml", ProjectGenerator.adaptiveIcon(project))
            put("app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml", ProjectGenerator.adaptiveIcon(project))
            put("app/src/main/res/drawable/ic_launcher_foreground.xml", ProjectGenerator.iconForeground())

            // CI и документация
            put(".github/workflows/build-apk.yml", ProjectGenerator.workflow(project))
            put("README.md", ProjectGenerator.readme(project))
            put("config.json", configJson(project))
        }
        return zipFile
    }

    /** HTML-бандл: index.html + assets + config.json. */
    fun exportHtmlBundle(context: Context, project: Project): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val zipFile = File(outDir, "${project.packageName}-html.zip")
        ZipOutputStream(zipFile.outputStream()).use { zip ->
            fun put(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            fun putFile(path: String, file: File) {
                if (file.exists()) {
                    zip.putNextEntry(ZipEntry(path))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            val assets = ZipImporter.assetsDir(context, project.id)
            if (assets.exists() && assets.listFiles()?.isNotEmpty() == true) {
                assets.walkTopDown().filter { it.isFile }.forEach {
                    putFile(it.relativeTo(assets).path, it)
                }
            } else {
                put("index.html", project.htmlCode)
            }
            put("config.json", configJson(project))
            put("README.txt", "HTML-бандл приложения ${project.name}\nСгенерировано fBuild Builder\n")
        }
        return zipFile
    }

    /** Отдельный файл конфигурации JSON. */
    fun exportConfigFile(context: Context, project: Project): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, "${project.packageName}-config.json")
        file.writeText(configJson(project), Charsets.UTF_8)
        return file
    }

    /** Шаринг файла через системный chooser (FileProvider). */
    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться файлом"))
    }
}
