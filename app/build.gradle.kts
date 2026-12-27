plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace="ai.aura.app"; compileSdk=35
 defaultConfig { applicationId="ai.aura.app"; minSdk=30; targetSdk=34; versionCode=1; versionName="1.0.0" }
 buildTypes { release { isMinifyEnabled=false } }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }
}