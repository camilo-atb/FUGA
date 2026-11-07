// Root build file. Plugin versions come from gradle/libs.versions.toml.
// Kotlin is built into AGP 9, so org.jetbrains.kotlin.android is not applied.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}