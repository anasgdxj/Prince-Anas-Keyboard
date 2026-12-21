import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseKeystoreBase64 = providers.environmentVariable("ANDROID_KEYSTORE_BASE64")
    .orNull
    ?.filterNot { it.isWhitespace() }
val releaseKeystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
val releaseSigningConfigured = listOf(
    releaseKeystoreBase64,
    releaseKeystorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

val releaseKeystoreFile = layout.buildDirectory.file("signing/release-keystore.jks").get().asFile

val prepareReleaseSigningKey = tasks.register("prepareReleaseSigningKey") {
    group = "verification"
    description = "Decodes the original signing keystore after clean and immediately before release signing."
    onlyIf { releaseSigningConfigured }

    doLast {
        val encoded = releaseKeystoreBase64
            ?: throw GradleException("The original release keystore secret is missing.")
        val decoded = try {
            Base64.getDecoder().decode(encoded)
        } catch (_: IllegalArgumentException) {
            throw GradleException("ANDROID_KEYSTORE_BASE64 is not valid Base64.")
        }
        check(decoded.isNotEmpty()) {
            "The configured original release keystore is empty."
        }

        releaseKeystoreFile.parentFile.mkdirs()
        releaseKeystoreFile.writeBytes(decoded)
        releaseKeystoreFile.setReadable(false, false)
        releaseKeystoreFile.setWritable(false, false)
        releaseKeystoreFile.setReadable(true, true)
        releaseKeystoreFile.setWritable(true, true)
    }
}

// The CI release command runs clean before assembling. Keep key decoding after clean,
// because Gradle configures the whole build before it executes any task.
prepareReleaseSigningKey.configure {
    mustRunAfter(tasks.named("clean"))
}

val verifyReleaseSigningInputs = tasks.register("verifyReleaseSigningInputs") {
    group = "verification"
    description = "Requires the original release keystore before an installable release APK can be built."
    dependsOn(prepareReleaseSigningKey)

    doLast {
        check(releaseSigningConfigured) {
            "Release signing is unavailable. Configure ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS and ANDROID_KEY_PASSWORD with the original signing identity."
        }
        check(releaseKeystoreFile.isFile && releaseKeystoreFile.length() > 0L) {
            "The configured release keystore could not be decoded."
        }
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild") {
        dependsOn(verifyReleaseSigningInputs)
    }
}

android {
    namespace = "com.anasgdxj.princekeyboard"
    compileSdk = 36
    ndkVersion = "26.3.11579264"

    defaultConfig {
        applicationId = "com.anasgdxj.princekeyboard"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++11"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/latinime_legacy/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
        }

        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
