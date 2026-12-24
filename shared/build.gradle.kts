// Tual'in tamamı burada: iPhone ve Android aynı Kotlin/Compose kodunu kullanır.
plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
}

kotlin {
  androidLibrary {
    namespace = "akin.tual.shared"
    compileSdk = 36
    minSdk = 24
    experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
  }

  // iosX64 yalnızca GitHub'ın Intel Mac simülatörü için
  listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { target ->
    target.binaries.framework {
      baseName = "Shared"
      isStatic = true
    }
  }

  sourceSets {
    commonMain.dependencies {
      api(compose.runtime)
      api(compose.foundation)
      api(compose.material3)
      api(compose.components.resources)
      implementation(libs.compose.ui.backhandler)
      implementation(libs.kotlinx.coroutines.core)
      implementation(libs.kotlinx.serialization.json)
      implementation(libs.kotlinx.datetime)
    }
    androidMain.dependencies {
      implementation(libs.androidx.core.ktx)
      implementation(libs.androidx.activity.compose)
      implementation(libs.kotlinx.coroutines.android)
    }
  }
}

compose.resources {
  publicResClass = true
  packageOfResClass = "akin.tual.resources"
  generateResClass = always
}
