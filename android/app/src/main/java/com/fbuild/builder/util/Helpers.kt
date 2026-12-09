package com.fbuild.builder.util

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Парсинг HEX-цвета (#RRGGBB или #AARRGGBB). Невалидный → фиолетовый по умолчанию. */
fun parseColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(0xFF000000 or clean.toLong(16).toInt())
            8 -> Color(clean.toLong(16))
            else -> Color(0xFF6750A4)
        }
    } catch (e: Exception) {
        Color(0xFF6750A4)
    }
}

private val PACKAGE_REGEX = Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$")

/** Проверка package ID вида com.example.myapp */
fun isValidPackageName(pkg: String): Boolean = PACKAGE_REGEX.matches(pkg.trim())

/** Автогенерация package ID из названия приложения. */
fun suggestPackageName(appName: String): String {
    val transliterated = appName.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), ".")
        .trim('.')
    val base = if (transliterated.isBlank()) "myapp" else transliterated
    val safe = if (base.first().isDigit()) "app.$base" else base
    return "com.example.$safe"
}

fun formatDate(ts: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))

/** Пресетные цвета для палитры. */
val PRESET_COLORS = listOf(
    "#6750A4", "#0B57D0", "#00696D", "#006D36", "#B3261E",
    "#7D5260", "#9C27B0", "#E91E63", "#FF5722", "#FF9800",
    "#4CAF50", "#009688", "#03A9F4", "#3F51B5", "#795548",
    "#000000", "#424242", "#757575", "#BDBDBD", "#FFFFFF"
)

/** Набор эмодзи для иконок. */
val EMOJI_SET = listOf(
    "🚀", "🌐", "📱", "💻", "🎮", "🎵", "🎬", "📸", "🛒", "💰",
    "📚", "🎓", "🏥", "🍔", "✈️", "🚗", "🏠", "💬", "📧", "📅",
    "⏰", "🗺️", "🎨", "🔧", "⚙️", "🔒", "💡", "🌟", "❤️", "🔥",
    "⭐", "🎯", "🧠", "🤖", "👾", "🐱", "🐶", "🦊", "🐼", "🌈",
    "☀️", "🌙", "⚡", "🎁", "🏆", "📊", "💼", "🏋️", "🧘", "🎧"
)
