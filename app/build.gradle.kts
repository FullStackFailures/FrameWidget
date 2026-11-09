plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "app.framewidget"
    compileSdk = 34
    defaultConfig { applicationId = "app.framewidget"; minSdk = 26; targetSdk = 34; versionCode = 1; versionName = "1.0" }
    signingConfigs { getByName("debug") { storeFile = file("frame.keystore"); storePassword = "android"; keyAlias = "frame"; keyPassword = "android" } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("com.google.android.gms:play-services-auth:21.2.0") }
