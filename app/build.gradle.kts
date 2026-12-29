plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.sky.agent"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.sky.agent"; minSdk = 26; targetSdk = 34
        versionCode = 1; versionName = "1.0"
    }
    // Same key on every build, so updates install over the old app
    signingConfigs.getByName("debug") {
        storeFile = file("sky.p12"); storeType = "pkcs12"
        storePassword = "android"; keyAlias = "sky"; keyPassword = "android"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
}
