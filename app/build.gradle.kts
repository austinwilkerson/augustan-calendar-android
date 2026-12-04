plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.austinwilkerson.augustan"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.austinwilkerson.augustan"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "1.1.2"
    }
    signingConfigs {
        create("release") {
            if (System.getenv("AUGUSTAN_KEYSTORE") != null) {
                storeFile = file(System.getenv("AUGUSTAN_KEYSTORE"))
                storePassword = System.getenv("AUGUSTAN_STORE_PASSWORD")
                keyAlias = System.getenv("AUGUSTAN_KEY_ALIAS")
                keyPassword = System.getenv("AUGUSTAN_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (System.getenv("AUGUSTAN_KEYSTORE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
