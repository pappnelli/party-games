plugins { id("partygames.android-app") }

// The release key is not in the repository: CI gets it from a secret (scripts/release-key.ps1 makes it).
val keystorePath: String? = System.getenv("SIGNING_KEYSTORE_FILE")

android {
    namespace = "hu.partygames.app"
    defaultConfig {
        applicationId = "hu.partygames.app"
        versionCode = 120
        versionName = "1.2.0"
    }
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SIGNING_PASSWORD")
                keyAlias = System.getenv("SIGNING_ALIAS") ?: "partygames"
                keyPassword = System.getenv("SIGNING_PASSWORD")
            }
        }
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Screenshots are written, not compared: they are for looking through after a change.
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(project(":ui:app"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.compose.runtime)
    implementation(libs.play.code.scanner)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.foundation)
}
