import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing comes only from a dedicated owner-held keystore, injected as environment
// variables or Gradle properties (CI uses encrypted GitHub Actions secrets). Never commit a
// keystore/password and never fall back to the debug key for release builds.
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    FileInputStream(localPropertiesFile).use { stream ->
        localProperties.load(stream)
    }
}

fun releaseSetting(name: String, localKey: String): String =
    (System.getenv(name) ?: providers.gradleProperty(name).orNull ?: localProperties.getProperty(localKey))
        ?.trim()
        .orEmpty()

val releaseStoreFile = releaseSetting("YOOTUBE_RELEASE_STORE_FILE", "STORE_FILE")
val releaseStorePassword = releaseSetting("YOOTUBE_RELEASE_STORE_PASSWORD", "STORE_PASSWORD")
val releaseKeyAlias = releaseSetting("YOOTUBE_RELEASE_KEY_ALIAS", "KEY_ALIAS")
val releaseKeyPassword = releaseSetting("YOOTUBE_RELEASE_KEY_PASSWORD", "KEY_PASSWORD")
val releaseSigningPartial = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).any { it.isNotEmpty() }
val releaseSigningReady = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { it.isNotEmpty() } &&
    file(releaseStoreFile).isFile
if (releaseSigningPartial && !releaseSigningReady) {
    throw GradleException(
        "Release signing is partially configured or the keystore file is missing. Set all four of " +
            "YOOTUBE_RELEASE_STORE_FILE, YOOTUBE_RELEASE_STORE_PASSWORD, YOOTUBE_RELEASE_KEY_ALIAS, " +
            "YOOTUBE_RELEASE_KEY_PASSWORD (environment or Gradle properties), or STORE_FILE, STORE_PASSWORD, " +
            "KEY_ALIAS, KEY_PASSWORD in local.properties, or leave all unset for an unsigned release build.",
    )
}

android {
    namespace = "com.hiaashuu.yootube"
    compileSdk = 36

    // Unit tests run code that logs through AppLog (android.util.Log): stubbed, it answers 0 instead of throwing.
    testOptions { unitTests.isReturnDefaultValues = true }

    defaultConfig {
        applicationId = "com.hiaashuu.yootube"
        minSdk = 26
        targetSdk = 36
        versionCode = 100
        versionName = "1.0.0"
    }

    androidResources {
        // Keep only locales shipped by YooTube (drops unused library translations from resources.arsc).
        localeFilters += listOf("en", "ar", "de", "es", "fr", "hi", "in", "it", "ja", "pl", "pt", "ru", "tr", "vi")
    }

    signingConfigs {
        // Created only when a dedicated release keystore is supplied; otherwise release is unsigned.
        if (releaseSigningReady) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            ndk {
                // Keep real Android device ABIs; removes ~16.9 MB of emulator-only x86 / x86_64 native libs.
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }

        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // NewPipeExtractor uses java.nio / java.time APIs that need desugaring below API 33.
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }

    packaging {
        // Compressed in the APK (unpacked on install): the translator's library shrinks from 16 MB to under 7.
        jniLibs { useLegacyPackaging = true }
        resources {
            excludes += listOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/*.kotlin_module",
                "META-INF/DEPENDENCIES",
                "META-INF/*.version",
                "META-INF/INDEX.LIST",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    val media3 = "1.10.1"

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-dash:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-datasource-okhttp:$media3")
    implementation("androidx.media3:media3-session:$media3")
    implementation("androidx.media3:media3-ui-compose:$media3")

    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.5")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.google.guava:guava:33.3.1-android")
    // Captions translated on the phone (YouTube refuses its own auto-translate): a model per language, downloaded on first use.
    implementation("com.google.mlkit:translate:17.0.3")
    // What language a comment is written in, so "Translate" only shows when it is another one.
    implementation("com.google.mlkit:language-id:17.0.6")
    // The bell's new-video check runs every 15 minutes with no window open (NewVideos).
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // Foldables: where the fold runs and whether the phone is half open (Adaptive.kt).
    implementation("androidx.window:window:1.3.0")

    // Parser tests run on the JVM against real InnerTube responses (src/test/resources).
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
