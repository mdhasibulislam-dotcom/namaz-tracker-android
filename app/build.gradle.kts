plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.mdhasibulislam.namaztracker"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.mdhasibulislam.namaztracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "4.0"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("noor.keystore")
            storePassword = "noor123"
            keyAlias = "noor"
            keyPassword = "noor123"
        }
    }
    buildTypes { release { isMinifyEnabled = false } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}
