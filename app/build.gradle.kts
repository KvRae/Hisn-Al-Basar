import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val version = Properties().apply { rootProject.file("version.properties").inputStream().use(::load) }

// Only the machine that makes a release has the key. Without it, release builds stay unsigned.
val keystore = providers.environmentVariable("HISN_KEYSTORE_FILE").orNull?.takeIf { it.isNotBlank() }

android {
    namespace = "com.kvrae.hisn"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.kvrae.hisn"
        minSdk = 24
        targetSdk = 37
        versionCode = version.getProperty("VERSION_CODE").toInt()
        versionName = version.getProperty("VERSION_NAME")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Google Play would otherwise install only the phone's language, and the choice needs both.
    bundle { language { enableSplit = false } }

    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = rootProject.file(keystore)
            storePassword = providers.environmentVariable("HISN_KEYSTORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("HISN_KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("HISN_KEY_PASSWORD").orNull
        }
    }

    flavorDimensions += "channel"
    productFlavors {
        // For Huawei AppGallery and Google Play. Google forbids getting in the way of uninstalling.
        create("store") {
            dimension = "channel"
            isDefault = true
            buildConfigField("boolean", "STRONG_LOCK", "false")
            buildConfigField("boolean", "SELF_UPDATE", "false")
        }
        // For the release on GitHub: the user may choose the strong lock. All of it is in src/direct.
        create("direct") {
            dimension = "channel"
            buildConfigField("boolean", "STRONG_LOCK", "true")
            // New versions from GitHub. "false" leaves the button and the question out.
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            // All of it: with only some packages optimised, the app crashed at the start.
            optimization { enable = true }
            proguardFiles("proguard-rules.pro")
        }
        // As fast as the release, but installs over a debug build. For judging speed on a phone.
        create("fast") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            isProfileable = true
        }
        // Only the store version: the fast one is for measuring, and that needs the log.
        getByName("release") { proguardFiles("no-log.pro") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

// Nothing of Google may run in Hisn, also not because a library brings it along: LiteRT does, to download
// models. A library that really needs them doesn't build.
configurations.configureEach {
    exclude(group = "com.google.android.gms")
    exclude(group = "com.google.android.play")
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":sites"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.litert)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}