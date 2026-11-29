plugins {
  alias(libs.plugins.android.library)
}

group = "androidx.graphics"
version = "1.0.1-afaq-symbols"

android {
  namespace = "androidx.graphics.path"
  compileSdk { version = release(36) { minorApiLevel = 1 } }
  ndkVersion = "28.2.13676358"
  testBuildType = "release"

  defaultConfig {
    minSdk = 24
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    consumerProguardFiles("proguard-rules.pro")
    externalNativeBuild {
      cmake {
        // Original AndroidX 1.0.1 compiler flags, with debug information retained.
        cppFlags += listOf(
          "-std=c++17", "-g", "-Wno-unused-command-line-argument",
          "-fno-exceptions", "-fno-unwind-tables", "-fno-asynchronous-unwind-tables",
          "-fno-rtti", "-ffast-math", "-ffp-contract=fast", "-fvisibility-inlines-hidden",
          "-fvisibility=hidden", "-fomit-frame-pointer", "-ffunction-sections", "-fdata-sections",
          "-Wl,--hash-style=both", "-Wl,--gc-sections", "-Wl,-Bsymbolic-functions", "-nostdlib++"
        )
        arguments += "-DANDROID_STL=c++_static"
      }
    }
  }

  externalNativeBuild {
    cmake {
      path = file("src/main/cpp/CMakeLists.txt")
      version = "3.22.1"
    }
  }

  // Keep symbols in this intermediate library. The app strips its runtime libraries and
  // puts matching .dbg files in BUNDLE-METADATA/com.android.tools.build.debugsymbols/.
  packaging { jniLibs.keepDebugSymbols += "**/libandroidx.graphics.path.so" }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
}
