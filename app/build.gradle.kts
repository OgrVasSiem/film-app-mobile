import java.util.Properties

plugins {
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r") + "\""

val debugApiUrl = providers.gradleProperty("API_BASE_URL_DEBUG")
    .orElse("http://127.0.0.1:8081/api/")
val releaseApiUrl = providers.gradleProperty("API_BASE_URL_RELEASE")
    .orElse("https://705f36a753615a71.c11.vm.mydomain.zone/api/")

fun ruStoreProperty(name: String): String =
    providers.gradleProperty(name).orElse("").get().asBuildConfigString()

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.example.film_app_mobile"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt())
    }
    defaultConfig {
        applicationId = "com.kinozavr.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 6
        versionName = "1.1.4"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "PREMIUM_ENABLED", "true")
        buildConfigField("String", "RUSTORE_CONSOLE_APP_ID", ruStoreProperty("RUSTORE_CONSOLE_APP_ID"))
        buildConfigField("String", "RUSTORE_PRODUCT_MONTH", ruStoreProperty("RUSTORE_PRODUCT_MONTH"))
        buildConfigField("String", "RUSTORE_PRODUCT_QUARTER", ruStoreProperty("RUSTORE_PRODUCT_QUARTER"))
        buildConfigField("String", "RUSTORE_PRODUCT_YEAR", ruStoreProperty("RUSTORE_PRODUCT_YEAR"))
    }
    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        debug {
            buildConfigField("String", "REWARDED_ID", "demo-rewarded-yandex".asBuildConfigString())
            buildConfigField("String", "BANNER_ID", "demo-banner-yandex".asBuildConfigString())
            buildConfigField("String", "NATIVE_ID", "demo-native-content-yandex".asBuildConfigString())
            buildConfigField("String", "INTERSTITIAL_ID", "demo-interstitial-adfox-image".asBuildConfigString())
            buildConfigField("String", "API_BASE_URL", debugApiUrl.get().asBuildConfigString())
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            buildConfigField("String", "REWARDED_ID", "R-M-20569243-3".asBuildConfigString())
            buildConfigField("String", "BANNER_ID", "R-M-20569243-1".asBuildConfigString())
            buildConfigField("String", "NATIVE_ID", "R-M-20569243-4".asBuildConfigString())
            buildConfigField("String", "INTERSTITIAL_ID", "R-M-20569243-2".asBuildConfigString())
            buildConfigField("String", "API_BASE_URL", releaseApiUrl.get().asBuildConfigString())
            if (keystorePropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = false
                keepRules {
                    includeDefault = true
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

androidComponents {
    onVariants { variant ->
        val version = requireNotNull(android.defaultConfig.versionName)
        variant.outputs.forEach { output ->
            output.outputFileName.set("Kinozavr-$version-${variant.name}.apk")
        }
    }
}

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

tasks.matching { it.name == "processDebugGoogleServices" }.configureEach { enabled = false }

dependencies {
    releaseImplementation(platform(libs.firebase.bom))
    releaseImplementation(libs.firebase.analytics)
    releaseImplementation(libs.firebase.crashlytics)

    implementation(project(":core:designsystem"))
    implementation(project(":core:network"))
    implementation(project(":core:storage"))

    implementation(libs.retrofit.core)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.androidx.exif)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.yandex.ads)
    implementation(platform(libs.rustore.bom))
    implementation(libs.rustore.pay)

    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.okhttp.bom))
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
