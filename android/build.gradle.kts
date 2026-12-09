// Top-level build file. Plugin versions are defined in gradle/libs.versions.toml
// AGP 9+ provides built-in Kotlin support, so kotlin-android is not applied separately.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
