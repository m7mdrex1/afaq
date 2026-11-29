import java.util.Properties

// Single source of truth for the app version: /version.properties
val releaseVersion = Properties().apply {
  rootProject.file("version.properties").inputStream().use { load(it) }
}

// GitHub repo used by the in-app updater (direct/sideload build only): /update.properties
val updateRepo: String = Properties().apply {
  rootProject.file("update.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("UPDATE_REPO", "").trim()

// Play upload key (optional for normal builds; REQUIRED for the Play release/bundle).
val uploadKey: Properties? = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
  Properties().apply { f.inputStream().use { load(it) } }
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }
  ndkVersion = "28.2.13676358"

  defaultConfig {
    applicationId = "com.aistudio.nurprayer.kxzypm"
    minSdk = 24
    targetSdk = 36
    versionCode = releaseVersion.getProperty("VERSION").trim().toInt()
    versionName = releaseVersion.getProperty("VERSION_NAME").trim()

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
  }

  signingConfigs {
    // Google Play upload key — created on the developer's PC by tools/create-upload-key.bat,
    // which writes keystore.properties (never committed / never shared).
    create("release") {
      if (uploadKey != null) {
        storeFile = file(uploadKey.getProperty("storeFile"))
        storePassword = uploadKey.getProperty("storePassword")
        keyAlias = uploadKey.getProperty("keyAlias", "upload")
        keyPassword = uploadKey.getProperty("keyPassword")
      }
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // R8 optimisation + resource shrinking: much smoother Compose UI than debug builds.
      isMinifyEnabled = true
      isShrinkResources = true
      // Native libraries are rebuilt from their pinned source so these are real, matching symbols.
      ndk { debugSymbolLevel = "FULL" }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Play upload key when its password is provided; otherwise the same key as the builds
      // already installed on the phone, so this APK installs as an update.
      // signing is chosen per flavor (direct → debugConfig, play → upload key)
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  // Two distributions from the same code:
  //  - "direct": APK shared by the developer (has the in-app "Check for updates" self-updater)
  //  - "play":   Google Play build (self-update code & install permission removed — Play policy)
  flavorDimensions += "store"
  productFlavors {
    create("direct") {
      dimension = "store"
      signingConfig = signingConfigs.getByName("debugConfig")
      buildConfigField("boolean", "SELF_UPDATE", "true")
    }
    create("play") {
      dimension = "store"
      // Final Google Play identity (never changes after the first upload). The "direct" build
      // keeps the old id so the developer's installed copy keeps updating.
      applicationId = "com.afaq.prayer"
      signingConfig = signingConfigs.getByName(if (uploadKey != null) "release" else "debugConfig")
      buildConfigField("boolean", "SELF_UPDATE", "false")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  bundle {
    language {
      // Language is selected inside Afaq, independently of the phone language.
      // Both translations must be available before the user switches languages offline.
      enableSplit = false
    }
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      // Native screen tests recreate activities and retain large rendered images.
      all { it.maxHeapSize = "2g"; it.forkEvery = 1 }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.adhan)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.play.services.location)
  // Google Play Billing — "Support Afaq" donations, Play build only (direct APK has none).
  // "playImplementation"(libs.billing.ktx)  // donations disabled (no merchant account in Iraq)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}

// Google's graphics-path AAR is already stripped. Use the same 1.0.1 sources, built locally
// with debug information, so Play can symbolicate crashes instead of reporting missing symbols.
configurations.configureEach {
  resolutionStrategy.dependencySubstitution {
    substitute(module("androidx.graphics:graphics-path"))
      .using(project(":graphics-path"))
      .because("Rebuild the unchanged 1.0.1 implementation with native debug symbols")
  }
}

// A Play bundle signed with the debug key is rejected by Google Play — fail early and clearly.
gradle.taskGraph.whenReady {
  val playRelease = allTasks.any { it.name == "bundlePlayRelease" || it.name == "assemblePlayRelease" }
  if (playRelease && uploadKey == null) {
    throw GradleException("Play release needs the upload key: run tools\\create-upload-key.bat first (creates keystore.properties).")
  }
}
