import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.google.firebase.crashlytics)
}

// Release signing reads from a gitignored keystore.properties at the repo root (never
// committed — see keystore.properties.example). Absent locally/CI, the release build
// falls back to unsigned, same as before this was added.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.bloodnetwork.bangladesh"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bloodnetwork.bangladesh"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.1.0"

        // Include native debug symbols in the AAB so Play Console can symbolize
        // crashes/ANRs and the "native code without debug symbols" warning goes away.
        ndk {
            debugSymbolLevel = "FULL"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                // keystore.properties lives at the repo root, so resolve the path from there
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
        }
        // Debug build that talks to a backend on the dev machine over plain HTTP
        // (adb reverse tcp:8080 tcp:8080), for testing push/FCM end to end without touching
        // production. Same applicationId as the real app so google-services.json / FCM match.
        // Its overrides live in src/localtest; release and debug builds never see them.
        create("localtest") {
            initWith(getByName("debug"))
            matchingFallbacks += "debug"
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
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // These native .so files ship stripped inside third-party AndroidX AARs, so Play
        // warns about native code without debug symbols. They are only used for
        // multi-process DataStore counters / runtime vector-path parsing, neither of
        // which this single-process app uses.
        jniLibs {
            excludes += listOf(
                "**/libdatastore_shared_counter.so",
                "**/libandroidx.graphics.path.so"
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.androidx.navigation.compose)
    // Pulled in transitively at an old version by Firebase; the activity-result APIs need >= 1.3.0.
    implementation(libs.androidx.fragment)
    // Reads the camera's rotation flag so picked profile photos aren't sideways.
    implementation(libs.androidx.exifinterface)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.signalr)
    implementation(libs.coil.compose)
    implementation(platform(libs.google.firebase.bom))
    implementation(libs.google.firebase.messaging)
    implementation(libs.google.firebase.crashlytics)
    implementation(libs.kotlinx.coroutines.play.services)
    // Sign in with Google (Credential Manager) and Play in-app updates
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    debugImplementation(libs.androidx.ui.tooling)
}
