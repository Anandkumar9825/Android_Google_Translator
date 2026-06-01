
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.google_translator"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.google_translator"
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
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
//    implementation(libs.firebase.ml.vision)       We are Not Using This Firebase.

    // Add Dependencies.
    implementation ("com.google.firebase:firebase-core:21.1.1")
    implementation ("com.google.firebase:firebase-ml-natural-language:22.0.1")
    implementation ("com.google.firebase:firebase-ml-natural-language-language-id-model:20.0.8")
    implementation ("com.google.firebase:firebase-ml-natural-language-translate-model:20.0.9")

    // For Image Translate.
//    implementation("com.google.mlkit:text-recognition:16.0.0")
//    implementation("com.google.mlkit:translate:17.0.1")
//    implementation("com.google.mlkit:language-id:17.0.0")
    implementation(libs.androidx.foundation.layout.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}