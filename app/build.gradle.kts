plugins {
    id("com.android.application")
}

android {
    namespace = "de.wichtelwuerfel.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.wichtelwuerfel.app"
        // Android 5.0 (Lollipop) bis Android 16+: deckt praktisch alle aktiven Geräte ab.
        minSdk = 21
        targetSdk = 36
        versionCode = 11
        versionName = "1.10.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    lint {
        // Keine Abhängigkeiten, keine Netzwerkzugriffe – Lint soll den Build nicht blockieren.
        abortOnError = false
    }
}

// Bewusst KEINE dependencies { } – nur Android-Framework-APIs.
