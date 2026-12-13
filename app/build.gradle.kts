plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.countrylink.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.countrylink.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    val releaseStoreFile = providers.gradleProperty("COUNTRYLINK_RELEASE_STORE_FILE")
        .orElse(providers.environmentVariable("COUNTRYLINK_RELEASE_STORE_FILE")).orNull
    val releaseStorePassword = providers.gradleProperty("COUNTRYLINK_RELEASE_STORE_PASSWORD")
        .orElse(providers.environmentVariable("COUNTRYLINK_RELEASE_STORE_PASSWORD")).orNull
    val releaseKeyAlias = providers.gradleProperty("COUNTRYLINK_RELEASE_KEY_ALIAS")
        .orElse(providers.environmentVariable("COUNTRYLINK_RELEASE_KEY_ALIAS")).orNull
    val releaseKeyPassword = providers.gradleProperty("COUNTRYLINK_RELEASE_KEY_PASSWORD")
        .orElse(providers.environmentVariable("COUNTRYLINK_RELEASE_KEY_PASSWORD")).orNull
    val hasReleaseSigning = listOf(
        releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
    ).all { !it.isNullOrBlank() }

    signingConfigs {
        if (hasReleaseSigning) {
            create("countryLinkRelease") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("countryLinkRelease")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    flavorDimensions += "environment"
    productFlavors {
        create("development") {
            dimension = "environment"
            buildConfigField("String", "BASE_URL", "\"https://countrylinks.in/api/v1/\"")
            buildConfigField("String", "SOCKET_URL", "\"https://countrylinks.in\"")
            buildConfigField("String", "ENVIRONMENT_NAME", "\"development\"")
        }
        create("production") {
            dimension = "environment"
            buildConfigField("String", "BASE_URL", "\"https://countrylinks.in/api/v1/\"")
            buildConfigField("String", "SOCKET_URL", "\"https://countrylinks.in\"")
            buildConfigField("String", "ENVIRONMENT_NAME", "\"production\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime.ktx)
    implementation(libs.socketio.client)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.coil.compose)
    implementation(libs.timber)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
