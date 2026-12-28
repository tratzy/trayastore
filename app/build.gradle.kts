plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val keystorePath: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "com.zxtraa.store"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zxtraa.store"
        minSdk = 24
        targetSdk = 35
        // Naik otomatis di GitHub Actions supaya APK baru bisa menimpa yang lama.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "1.0.$versionCode"
        buildConfigField("String", "APP_URL", "\"${project.property("appUrl")}\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${project.property("googleWebClientId")}\"")
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "app"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("androidx.webkit:webkit:1.12.1")
    // Dibutuhkan layar login Google dari play-services; tidak ikut terpasang otomatis.
    implementation("androidx.fragment:fragment:1.8.5")
}
