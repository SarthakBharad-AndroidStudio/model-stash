plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services) // turns app/google-services.json into resources (1.10)
}

android {
    namespace = "com.sarthak.modelstash"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.sarthak.modelstash"
        minSdk = 26
        targetSdk = 37
        versionCode = 11
        versionName = "1.10"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity:1.10.1")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")

    // Added for Model Stash
    implementation(libs.androidx.room.runtime)
    annotationProcessor(libs.androidx.room.compiler) // Java uses annotationProcessor, not kapt/ksp
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.fragment)
    implementation(libs.glide)
    implementation("androidx.core:core-splashscreen:1.0.1") // launch screen with the logo
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Accounts and online backup (1.10): Firebase sign-in + Firestore, Google sign-in through
    // Credential Manager, and WorkManager to run the backup in the background
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.androidx.work.runtime)

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}