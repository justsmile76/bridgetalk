plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.bridgetalk.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bridgetalk.app"
        minSdk = 21
        targetSdk = 35
        versionCode = 27
        versionName = "0.4.14"

        // Yalnızca gerçek telefon mimarileri (x86 emülatör hariç): APK boyutunu yarıya indirir
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // Herkese açık, sabit DEBUG anahtarı: her CI derlemesi aynı imzayı taşır, böylece
    // sürümler birbirinin üstüne kurulur. (Yayın/release anahtarı repoya ASLA girmez.)
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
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
    kotlinOptions {
        jvmTarget = "17"
    }
    // Eski Android'de çökmesin: API 21 üstü çağrı korumasız kullanılırsa derleme kırılır.
    lint {
        checkOnly.add("NewApi")
        abortOnError = true
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
