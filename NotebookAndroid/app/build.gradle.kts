plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Reads app/google-services.json so Firebase knows which project to use.
    alias(libs.plugins.google.services)
}

android {
    namespace = "edu.fhnw.notebookandroid"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "edu.fhnw.notebookandroid"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Moves between the notes list and the editor (routes notes, notes/new, notes/{id}).
    implementation(libs.androidx.navigation.compose)
    // Firebase: the BoM picks matching versions, so firebase-auth has no version of its own.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    // Lets us `await()` Firebase Tasks inside Kotlin coroutines.
    implementation(libs.kotlinx.coroutines.play.services)
    debugImplementation(libs.androidx.compose.ui.tooling)
}