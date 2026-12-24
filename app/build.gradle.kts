// PixChord 1.3.3-alpha: brand-new application module (package com.pixchord),
// written from scratch in the PixelPlayerOSS structure. The BitChord
// application module that used to live here is gone from this branch's
// build; the old module remains reachable on main for comparison.
// Feature/data code from BitChord is ported in screen by screen (Step C);
// this module starts as navigation + theme + first-run wizard only.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.pixchord"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.pixchord.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 53
        versionName = "1.3.3-alpha"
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

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.0.4")
    // Feature/data engine ported from BitChord (Step C): InnerTube,
    // sources/addons, downloads, lyrics. UI lives in this module now.
    implementation(project(":shared"))
}
