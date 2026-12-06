plugins {
    alias(libs.plugins.ktlint)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "ru.navigator.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "ru.navigator.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 104
        versionName = "1.4.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.decompose)
    implementation(libs.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(project(":app:shared:navigation"))
    implementation(project(":app:shared:domain"))
    implementation(project(":app:shared:map"))
    implementation(project(":app:shared:ui"))
    implementation(project(":core:model"))

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
