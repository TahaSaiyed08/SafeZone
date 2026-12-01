plugins {
    id("com.android.application") version "8.7.0" apply false
    // Firebase config generator for Cloud Sync (see app/build.gradle.kts and FIREBASE_SETUP.md).
    // Declared here so the plugin is on the classpath; it is only *applied* in the app
    // module, and only once a real google-services.json exists there.
    id("com.google.gms.google-services") version "4.4.2" apply false
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
