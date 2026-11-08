// :domain (DD1): pure Kotlin/JVM. No Android plugin, no android.* / androidx.* (enforced by
// the compiler and by ArchitectureTest). Package: app.fuga.domain (design.md, Package structure).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.kotest.property)
    testImplementation(libs.kotlinx.coroutines.core)
}

tasks.test {
    useJUnitPlatform()
    // Resolve the :domain main source directory for ArchitectureTest independent of the working directory.
    systemProperty("domain.main.dir", layout.projectDirectory.dir("src/main").asFile.absolutePath)
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = false
    }
}
