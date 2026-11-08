// DISPOSABLE PoC build (PoC-4). Kotlin is built into AGP 9. No dependencies, no INTERNET.
plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "com.fuga.poc.service"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fuga.poc.service"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "poc4-0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
