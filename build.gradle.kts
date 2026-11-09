// Root build file. Plugin versions come from gradle/libs.versions.toml.
// Kotlin is built into AGP 9, so org.jetbrains.kotlin.android is not applied.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // :domain is plain Kotlin/JVM (DD1). Same version as the Kotlin built into AGP.
    alias(libs.plugins.kotlin.jvm) apply false
    // Increment D: Room code generation (KSP) and the Room Gradle plugin (exported schemas, task 3.3).
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}