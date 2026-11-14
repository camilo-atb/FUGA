plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.fuga.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fuga.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    testOptions {
        // Robolectric (Room and Compose JVM tests, Increment D) needs the merged resources and manifest.
        unitTests.isIncludeAndroidResources = true
        // JVM tests read the string XML files from the project directory.
        unitTests.all {
            it.useJUnitPlatform()
            it.systemProperty("app.res.dir", layout.projectDirectory.dir("src/main/res").asFile.absolutePath)
            // Migration test: the committed Room schemas (task 3.3).
            it.systemProperty("app.schema.dir", layout.projectDirectory.dir("schemas").asFile.absolutePath)
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Exported Room schemas are committed (task 3.3, requirement 13.8).
room {
    schemaDirectory("$projectDir/schemas")
}


dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    // Per-app language backport for API 29 to 32 (and AppCompatDelegate.setApplicationLocales on all levels).
    implementation(libs.androidx.appcompat)
    // Preferences DataStore: onboarding progress and Theme_Mode (task 2.4, partial).
    implementation(libs.androidx.datastore.preferences)
    // Room: Intentions (Increment D, tasks 3.2 to 3.4).
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    // Robolectric tests are JUnit 4; the vintage engine runs them on the JUnit Platform next to the Jupiter tests.
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
