plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "ru.navigator.shared.map"
        compileSdk = 36
        minSdk = 26
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(project(":app:shared:domain"))
        }
        androidMain.dependencies {
            implementation(libs.maplibre.compose)
            implementation(libs.maplibre.compose.location.android)
            implementation(libs.androidx.lifecycle.runtime.compose)
            runtimeOnly(libs.maplibre.compose.runtime.opengl.android)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
