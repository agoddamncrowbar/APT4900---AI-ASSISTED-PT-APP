plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.sharad.healthapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sharad.healthapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // ML Kit Pose Detection
    implementation ("com.google.mlkit:pose-detection:17.0.0")
    implementation ("com.google.mlkit:pose-detection-accurate:17.0.0")

    implementation("com.google.guava:guava:33.5.0-android")

    // Retrofit
    implementation(libs.retrofit)
    implementation(libs.converter.gson)

    // CameraX
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

