plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersionName: String = (findProperty("appVersionName") as String?) ?: rootProject.file("VERSION").readText().trim()
val appVersionCode: Int = (findProperty("appVersionCode") as String?)?.toInt() ?: 1

apply(from = rootProject.file("signing.gradle.kts"))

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
    signingConfigs {
        create("release") {
            storeFile = extra["signingStoreFile"] as File
            storePassword = extra["signingStorePassword"] as String
            keyAlias = extra["signingKeyAlias"] as String
            keyPassword = extra["signingKeyPassword"] as String
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")
    implementation(project(":car"))
    implementation("androidx.car.app:app-automotive:1.4.0")
}
