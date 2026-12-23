import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

val localProperties =
  Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
      file.inputStream().use { load(it) }
    }
  }

val versionProperties =
  Properties().apply {
    val file = rootProject.file("version.properties")
    require(file.isFile) { "Missing version.properties at ${file.absolutePath}" }
    file.inputStream().use { load(it) }
  }

val versionMajor = versionProperties.getProperty("VERSION_MAJOR").toInt()
val versionMinor = versionProperties.getProperty("VERSION_MINOR").toInt()
val versionPatch = versionProperties.getProperty("VERSION_PATCH").toInt()
val versionBuild =
  (project.findProperty("versionBuild") as String?)?.toInt()
    ?: versionProperties.getProperty("VERSION_BUILD").toInt()

require(versionMinor in 0..99) { "VERSION_MINOR must be 0..99, got $versionMinor" }
require(versionPatch in 0..99) { "VERSION_PATCH must be 0..99, got $versionPatch" }
require(versionBuild in 0..99) { "VERSION_BUILD must be 0..99, got $versionBuild" }

val computedVersionCode =
  versionMajor * 1_000_000 + versionMinor * 10_000 + versionPatch * 100 + versionBuild
val computedVersionName = "$versionMajor.$versionMinor.$versionPatch"

android {
  namespace = "com.example.todoapp"
  compileSdk = 37
  defaultConfig {
    applicationId = "com.ashish.todos"
    minSdk = 26
    targetSdk = 36
    versionCode = computedVersionCode
    versionName = computedVersionName
  }

  signingConfigs {
    val storeFilePath = localProperties.getProperty("UPLOAD_STORE_FILE")
    val storePassword = localProperties.getProperty("UPLOAD_STORE_PASSWORD")
    val keyAlias = localProperties.getProperty("UPLOAD_KEY_ALIAS")
    val keyPassword = localProperties.getProperty("UPLOAD_KEY_PASSWORD")
    if (
      !storeFilePath.isNullOrBlank() &&
        !storePassword.isNullOrBlank() &&
        !keyAlias.isNullOrBlank() &&
        !keyPassword.isNullOrBlank()
    ) {
      create("release") {
        storeFile = rootProject.file(storeFilePath)
        this.storePassword = storePassword
        this.keyAlias = keyAlias
        this.keyPassword = keyPassword
      }
    }
  }

  buildTypes {
    release {
      signingConfig = signingConfigs.findByName("release")
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "FULL"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

  testOptions {
    unitTests.isReturnDefaultValues = true
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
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

  // Room
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)

  // AppFunctions
  implementation(libs.androidx.appfunctions)
  ksp(libs.androidx.appfunctions.compiler)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
