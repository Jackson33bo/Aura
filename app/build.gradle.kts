plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ai.aura.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.aura.app"
        minSdk = 30
        targetSdk = 34
        versionCode = 2
        versionName = "2.0.0"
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
}

dependencies {
    // org.json real para las pruebas JVM del parser (en Android viene con la plataforma).
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
