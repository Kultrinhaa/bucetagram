import java.io.File
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val telegramApiId: String = providers.environmentVariable("BUCETAGRAM_API_ID").orNull.orEmpty()
val telegramApiHash: String = providers.environmentVariable("BUCETAGRAM_API_HASH").orNull.orEmpty()

val releaseKeystore = providers.environmentVariable("BUCETAGRAM_KEYSTORE_FILE")
    .orNull
    ?.takeIf { it.isNotBlank() }
    ?.let(::File)
val releaseKeystorePassword =
    providers.environmentVariable("BUCETAGRAM_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("BUCETAGRAM_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("BUCETAGRAM_KEY_PASSWORD").orNull
val hasReleaseSigning = releaseKeystore?.isFile == true &&
    !releaseKeystorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.kultri.bucetagram"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kultri.bucetagram"
        minSdk = 26
        targetSdk = 35
        versionCode = providers.environmentVariable("BUCETAGRAM_VERSION_CODE")
            .orNull
            ?.toIntOrNull()
            ?: 1
        versionName = "0.1.0"

        buildConfigField("int", "TELEGRAM_API_ID", telegramApiId.ifBlank { "0" })
        buildConfigField("String", "TELEGRAM_API_HASH", "\"$telegramApiHash\"")

        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.zxing.core)
    implementation(files("libs/tdlib-api.jar"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
}
