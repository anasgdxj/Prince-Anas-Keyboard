plugins {
    id("com.android.application")
}

android {
    namespace = "com.anasgdxj.princekeyboard"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.anasgdxj.princekeyboard"
        minSdk = 24
        targetSdk = 36
        versionCode = 52
        versionName = "2.45"
    }

    // The legacy source still uses the platform Apache HTTP compatibility API.
    // This declaration is temporary and will be removed in the networking phase.
    useLibrary("org.apache.http.legacy")

    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java")
            res.srcDirs("src/main/res")
            assets.srcDirs("src/main/assets")
            jniLibs.srcDirs("src/main/jniLibs")
            manifest.srcFile("src/main/AndroidManifest.xml")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        buildConfig = true
    }

    androidResources {
        noCompress += listOf("ogg", "dat", "bin", "ttf", "otf", "html", "db", "sqlite")
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.version"
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    // Compile against maintained AndroidX APIs without packaging them yet.
    // The legacy resources.arsc owns runtime R IDs; replacing legacy AndroidX
    // DEX before migrating that table would break resource lookups.
    compileOnly("androidx.appcompat:appcompat:1.8.0")
    compileOnly("androidx.core:core:1.18.0")
    compileOnly("androidx.activity:activity:1.13.0")
    compileOnly("androidx.fragment:fragment:1.9.2")
    compileOnly("androidx.exifinterface:exifinterface:1.4.2")
    compileOnly("androidx.loader:loader:1.2.0")
    compileOnly("androidx.viewpager:viewpager:1.1.0")
    compileOnly("androidx.tracing:tracing:2.0.5")

    // The legacy OkHttp source imports javax.annotation.Nullable.
    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
}
