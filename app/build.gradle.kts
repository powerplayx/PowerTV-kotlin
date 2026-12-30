import java.util.Locale

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Versioning follows the PowerTV Kotlin release rule:
//     versionName = 2.5 + build / 100      (build 0 -> 2.50, build 1 -> 2.51)
//     versionCode = 250 + build            (keeps upgrades ahead of the old 2.0.x WebView app)
//
// Resolution order: -PbuildNumber=N, BUILD_NUMBER environment variable, then
// build-number.txt. Increment build-number.txt after a successful release build.
val buildNumberText = providers.gradleProperty("buildNumber").orNull
    ?: System.getenv("BUILD_NUMBER")
    ?: rootProject.file("build-number.txt").let { file ->
        if (file.isFile) file.readText().trim() else "0"
    }
val buildNumber = buildNumberText.toIntOrNull()
    ?: throw GradleException("Build number must be an integer (found '$buildNumberText').")
if (buildNumber < 0) throw GradleException("Build number must be zero or greater (found $buildNumber).")
val computedVersionName = String.format(Locale.US, "%.2f", 2.5 + buildNumber / 100.0)
val computedVersionCode = 250 + buildNumber

android {
    namespace = "com.powerplayx.powertv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.powerplayx.powertv"
        minSdk = 23
        targetSdk = 35
        versionCode = computedVersionCode
        versionName = computedVersionName
        buildConfigField("int", "BUILD_NUMBER", buildNumber.toString())
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "AUTO_UPDATE_CHECK", "false")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "AUTO_UPDATE_CHECK", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE.md,LICENSE-notice.md}"
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    testImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
