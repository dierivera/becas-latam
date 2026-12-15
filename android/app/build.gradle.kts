import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Firebase config is per-project and not committed: drop app/google-services.json in and the
// plugin wires it up. Without it the app builds but Firestore calls fail.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Real AdMob ids come from gradle.properties (becas.admob.*). Debug always uses Google's test ids;
// a release build without real ids shows no ads.
val admobAppId = (findProperty("becas.admob.appId") as String?).orEmpty().trim()
val admobBannerId = (findProperty("becas.admob.bannerId") as String?).orEmpty().trim()
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdmobBannerId = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "com.clubstudio.becaslatam"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.clubstudio.becaslatam"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.2"
    }

    // Upload-key details live outside the repo; pass -Pbecas.keystore.properties=<file> to sign a release.
    val keystoreProps = (findProperty("becas.keystore.properties") as String?)
        ?.let(::file)?.takeIf { it.exists() }
        ?.let { f -> Properties().apply { f.inputStream().use(::load) } }
    signingConfigs {
        if (keystoreProps != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$testAdmobBannerId\"")
            buildConfigField("boolean", "ADS_CONFIGURED", "true")
        }
        release {
            manifestPlaceholders["admobAppId"] = admobAppId.ifBlank { testAdmobAppId }
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
            buildConfigField("boolean", "ADS_CONFIGURED", "${admobAppId.isNotBlank() && admobBannerId.isNotBlank()}")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("debug").assets.directories.add("../../data")
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.coroutines.play.services)
    implementation(libs.play.services.ads)
    implementation(libs.androidx.fragment)
}
