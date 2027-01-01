plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ir.mahvpn.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.mahvpn.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 25
        versionName = "2.3.0"
    }

    // Prefer CI secrets; fall back to local mahvpn-release.jks if present.
    // Generate once:
    //   keytool -genkey -v -keystore mahvpn-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mahvpn
    val releaseStorePassword = System.getenv("RELEASE_STORE_PASSWORD")
        ?: System.getenv("MAHVPN_STORE_PASSWORD")
    val localJks = file("mahvpn-release.jks")
    val ciJks = file("release.keystore")
    if (releaseStorePassword != null && (localJks.exists() || ciJks.exists())) {
        signingConfigs {
            create("release") {
                storeFile = if (localJks.exists()) localJks else ciJks
                storePassword = releaseStorePassword
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                    ?: System.getenv("MAHVPN_KEY_ALIAS")
                    ?: "mahvpn"
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                    ?: System.getenv("MAHVPN_KEY_PASSWORD")
                    ?: releaseStorePassword
            }
        }
    }

    // One APK per CPU architecture, so each download stays small:
    // app-arm64-v8a-debug.apk, app-armeabi-v7a-debug.apk, app-x86_64-debug.apk
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseStorePassword != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }

    // The Aether/Psiphon cores ship as .so files and run as programs;
    // they must be extracted to disk with execute permission.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Xray-core, via the AndroidLibXrayLite AAR (GPL-3.0). It is not on Maven
    // Central: download libXray.aar from
    // https://github.com/2dust/AndroidLibXrayLite/releases and drop it in
    // app/libs/ — see app/libs/PUT_LIBXRAY_HERE.md.
    implementation(files("libs/libXray.aar"))
}
