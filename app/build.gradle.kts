plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

android {
    namespace = "app.framewidget"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.framewidget"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "6.0.0"
    }

    signingConfigs {
        // Debug and release share one key so every build installs over the previous one.
        // For Google Play, replace this with your own private upload key.
        getByName("debug") { storeFile = file("frame.keystore"); storePassword = "android"; keyAlias = "frame"; keyPassword = "android" }
        create("release") { storeFile = file("frame.keystore"); storePassword = "android"; keyAlias = "frame"; keyPassword = "android" }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    lint { abortOnError = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
