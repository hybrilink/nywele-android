plugins {
    id("com.android.application")
}

android {
    namespace = "com.hybrilink.fikisha.natif"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hybrilink.fikisha.chauffeur"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        buildConfig = true
    }

    // Clé de signature fournie par la construction automatique GitHub (secrets du dépôt)
    val cle = System.getenv("NYWELE_KEYSTORE")
    signingConfigs {
        if (cle != null) {
            create("envoi") {
                storeFile = file(cle)
                storePassword = System.getenv("NYWELE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NYWELE_KEY_ALIAS")
                keyPassword = System.getenv("NYWELE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (cle != null) signingConfig = signingConfigs.getByName("envoi")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.activity:activity:1.10.1")
    implementation("androidx.core:core:1.16.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.webkit:webkit:1.14.0")
}
