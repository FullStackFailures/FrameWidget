import org.gradle.api.GradleException

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseKeystorePath = providers.gradleProperty("FRAMES_WIDGET_KEYSTORE").orNull
    ?: System.getenv("FRAMES_WIDGET_KEYSTORE")
val releaseKeystorePassword = System.getenv("FRAMES_WIDGET_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("FRAMES_WIDGET_KEY_ALIAS")
val releaseKeyPassword = System.getenv("FRAMES_WIDGET_KEY_PASSWORD")

val releaseSigningValues = listOf(
    releaseKeystorePath,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword
)
val hasAnyReleaseSigningValue = releaseSigningValues.any { !it.isNullOrBlank() }
val hasCompleteReleaseSigningValues = releaseSigningValues.all { !it.isNullOrBlank() }

if (hasAnyReleaseSigningValue && !hasCompleteReleaseSigningValues) {
    throw GradleException(
        "Release signing requires FRAMES_WIDGET_KEYSTORE, FRAMES_WIDGET_STORE_PASSWORD, " +
            "FRAMES_WIDGET_KEY_ALIAS and FRAMES_WIDGET_KEY_PASSWORD."
    )
}

android {
    namespace = "app.framewidget"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.framewidget"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    signingConfigs {
        if (hasCompleteReleaseSigningValues) {
            create("release") {
                storeFile = file(requireNotNull(releaseKeystorePath))
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasCompleteReleaseSigningValues) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-auth:22.0.0")
    testImplementation("junit:junit:4.13.2")
}
