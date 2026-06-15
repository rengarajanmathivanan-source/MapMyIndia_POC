plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // Add the Mappls services Gradle plugin
    id("com.mappls.services.android")
}

android {
    namespace = "com.swaas.mapmyindia_poc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.swaas.mapmyindia_poc"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        dataBinding = true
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    // Import the Mappls BoM
    implementation(platform("com.mappls.sdk:mappls-bom:2.0.0"))
//    // Add the Mappls services dependency
//    implementation("com.mappls.sdk:mappls-android-sdk:8.2.6")
    implementation("com.mappls.sdk:mappls-android-sdk:9.0.2")
    implementation("com.mappls.sdk:place-widget:3.0.0")
    implementation("com.mappls.sdk:direction-ui")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}