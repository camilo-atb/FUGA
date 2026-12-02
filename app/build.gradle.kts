import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Signing data, in order: (1) env FUGA_KEYSTORE_FILE / FUGA_KEYSTORE_PASSWORD / FUGA_KEY_ALIAS / FUGA_KEY_PASSWORD;
// (2) a properties file (keys storeFile, storePassword, keyAlias, keyPassword) whose PATH comes from env FUGA_SIGNING_FILE,
// -PfugaSigning=<path> or the Gradle property fuga.signing.file. Returns null when nothing is present.
fun fugaSigningData(): Map<String, String>? {
    fun env(name: String) = System.getenv(name)?.takeIf { it.isNotBlank() }
    val fromEnv = mapOf(
        "storeFile" to env("FUGA_KEYSTORE_FILE"),
        "storePassword" to env("FUGA_KEYSTORE_PASSWORD"),
        "keyAlias" to env("FUGA_KEY_ALIAS"),
        "keyPassword" to env("FUGA_KEY_PASSWORD"),
    )
    if (fromEnv.values.any { it != null }) {
        val missing = fromEnv.filterValues { it == null }.keys
        if (missing.isNotEmpty()) throw GradleException("FUGA signing: incomplete environment variables, missing $missing")
        return fromEnv.mapValues { it.value!! }
    }
    val path = env("FUGA_SIGNING_FILE")
        ?: (findProperty("fugaSigning") as String?)?.takeIf { it.isNotBlank() }
        ?: (findProperty("fuga.signing.file") as String?)?.takeIf { it.isNotBlank() }
        ?: return null
    val file = File(path)
    if (!file.isFile) throw GradleException("FUGA signing: the properties file was not found: $path")
    val props = Properties().apply { file.inputStream().use { load(it) } }
    val keys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    val missing = keys.filter { props.getProperty(it).isNullOrBlank() }
    if (missing.isNotEmpty()) throw GradleException("FUGA signing: the properties file lacks $missing")
    return keys.associateWith { props.getProperty(it) }
}
android {
    namespace = "com.fuga.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fuga.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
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

    // Release signing data is read from OUTSIDE the repository (docs/release-signing.md). With no data the release
    // build stays unsigned and debug builds, tests and lint are unaffected. Values are never logged.
    val signing = fugaSigningData()
    if (signing != null) {
        signingConfigs {
            create("release") {
                storeFile = file(signing.getValue("storeFile"))
                storePassword = signing.getValue("storePassword")
                keyAlias = signing.getValue("keyAlias")
                keyPassword = signing.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = false
            if (signing != null) signingConfig = signingConfigs.getByName("release")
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
    // Splash screen (D33, approved by the owner on 1 Dec 2026): Theme.SplashScreen and installSplashScreen().
    implementation(libs.androidx.core.splashscreen)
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
