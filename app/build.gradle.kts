plugins {
    id("com.android.application")
}

// Cloud Sync (Firebase) needs your own google-services.json — see FIREBASE_SETUP.md.
// Until that file exists here, this plugin stays unapplied so the project still
// builds and runs fully offline on local Room/SQLite, exactly as before.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.safe_zone"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.safe_zone"
        minSdk = 24
        targetSdk = 34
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.viewpager2:viewpager2:1.0.0")

    // Location & Activity Recognition
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Osmdroid for OpenStreetMap rendering & polygon geofence drawing
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // Room Database for SQLite Persistence
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    // Gson for JSON serialization of boundary vertices
    implementation("com.google.code.gson:gson:2.10.1")

    // Cloud Sync bridge between Parent and Child devices (Firebase Realtime Database).
    // Safe to keep even before google-services.json is added: CloudSyncManager checks
    // FirebaseApp availability at runtime and no-ops if it isn't configured yet.
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-database")

    testImplementation("junit:junit:4.13.2")
}
