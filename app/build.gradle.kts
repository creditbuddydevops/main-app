import java.util.Properties

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val releaseStoreFile = System.getenv("RELEASE_STORE_FILE") ?: keystoreProperties.getProperty("storeFile")
val releaseStorePassword = System.getenv("RELEASE_STORE_PASSWORD") ?: keystoreProperties.getProperty("storePassword")
val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS") ?: keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD") ?: keystoreProperties.getProperty("keyPassword")
val hasReleaseSigning = !releaseStoreFile.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    file(releaseStoreFile).exists()

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.services)
  id("com.google.firebase.crashlytics")
}

android {
    namespace = "in.org.creditbuddy.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "in.org.creditbuddy.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 11
        versionName = "1.7.3"
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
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
            // H-01 / H-09 fix: enable R8 shrinking and fail closed on missing release keystore unless explicitly opted into local debug signing
            val allowDebugReleaseSigning = (project.findProperty("allowDebugReleaseSigning") as String?)?.toBoolean() == true
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            ndk {
                debugSymbolLevel = "FULL"
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            } else if (allowDebugReleaseSigning) {
                logger.warn("WARNING: signing release with debug keystore via -PallowDebugReleaseSigning=true. Local testing ONLY — do NOT distribute to users/Play Store.")
                signingConfig = signingConfigs.getByName("debug")
            } else {
                logger.warn("WARNING: release keystore not configured (keystore.properties / RELEASE_* env vars). Pass -PallowDebugReleaseSigning=true for local test builds only.")
                // Fail release assembly tasks when keystore is absent (allow IDE sync/debug builds to proceed)
                gradle.taskGraph.whenReady {
                    val runningRelease = allTasks.any { it.name.contains("Release", ignoreCase = true) && (it.name.contains("assemble") || it.name.contains("bundle")) }
                    if (runningRelease && !hasReleaseSigning && !allowDebugReleaseSigning) {
                        throw GradleException("Release keystore missing. Configure keystore.properties or RELEASE_* env vars (or pass -PallowDebugReleaseSigning=true for local test builds only).")
                    }
                }
                signingConfig = signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
      compose = true
      aidl = false
      buildConfig = false
      shaders = false
    }

    packaging {
      resources {
        excludes += "/META-INF/{AL2.0,LGPL2.1}"
      }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)

  // Coil Image & GIF Loader
  implementation(libs.coil.compose)
  implementation(libs.coil.gif)

  // Firebase & Google Sign-In
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation("com.google.firebase:firebase-crashlytics")
  implementation(libs.play.services.auth)

  // Telemetry & Lifecycle & Network & Security
  implementation("androidx.lifecycle:lifecycle-process:2.8.4")
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation("androidx.navigation:navigation-compose:2.8.5")
  implementation("androidx.biometric:biometric:1.1.0")
  implementation("androidx.fragment:fragment-ktx:1.8.5")

  // Room & SQLite DB
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)

  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
