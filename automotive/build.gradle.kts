plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersionName: String = (findProperty("appVersionName") as String?) ?: rootProject.file("VERSION").readText().trim()
val appVersionCode: Int = (findProperty("appVersionCode") as String?)?.toInt() ?: 1

android {
    namespace = "com.gundil.planner.automotive"
    compileSdk = 35

    defaultConfig {
        // Same package as the phone app so both publish under one Play listing (automotive track).
        applicationId = "com.gundil.planner"
        minSdk = 29
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":car"))
    implementation("androidx.car.app:app-automotive:1.4.0")
}
