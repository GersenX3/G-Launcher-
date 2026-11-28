plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.gersenx3.glauncher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gersenx3.glauncher"
        minSdk = 26          // Android 8.0: íconos adaptativos y java.time disponibles
        targetSdk = 34
        // En GitHub Actions cada compilación tiene un número (GITHUB_RUN_NUMBER).
        // Lo usamos como versión para distinguir un APK de otro (Ajustes > Apps > G-Launcher).
        // Compilando en tu PC no existe la variable y queda en 1.
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = build
        versionName = "0.1.$build"
    }

    // Keystore fijo incluido en el repo. Así cada APK que genere GitHub Actions
    // tiene la MISMA firma y puedes actualizar la app sin desinstalarla
    // (y sin perder tus favoritas, hábitos, etc.).
    // Es una llave de depuración: no la uses para publicar en Play Store.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    // Material3 solo se usa para menús emergentes y diálogos.
    implementation("androidx.compose.material3:material3")
}
