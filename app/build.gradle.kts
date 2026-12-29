plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// CI setzt Version und Signatur über Umgebungsvariablen (siehe .github/workflows/release.yml).
val ciVersionCode = providers.environmentVariable("NEXTPRICE_VERSION_CODE").orNull?.toInt()
val updateRepo = providers.environmentVariable("GITHUB_REPOSITORY").getOrElse("BenediktNau/NextPrice")
val keystorePath = providers.environmentVariable("NEXTPRICE_KEYSTORE_FILE").orNull

android {
    namespace = "com.nextprice.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nextprice.app"
        minSdk = 26
        targetSdk = 35
        versionCode = ciVersionCode ?: 1
        versionName = "0.1." + (ciVersionCode ?: "dev")
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }

    signingConfigs {
        if (keystorePath != null) create("release") {
            storeFile = file(keystorePath)
            storePassword = System.getenv("NEXTPRICE_KEYSTORE_PASSWORD")
            keyAlias = "nextprice"
            keyPassword = System.getenv("NEXTPRICE_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.findByName("release") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.haze)
    testImplementation(libs.junit)
    testImplementation(libs.json)
}
