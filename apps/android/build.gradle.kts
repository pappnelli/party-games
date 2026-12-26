import javax.inject.Inject

plugins { id("partygames.android-app") }

// The release key is not in the repository: CI gets it from a secret (scripts/release-key.ps1 makes it).
val keystorePath: String? = System.getenv("SIGNING_KEYSTORE_FILE")

/** Puts the built browser client under "web/" among the assets. */
abstract class CopyWebClient : DefaultTask() {
    @get:InputDirectory
    abstract val source: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun copy() {
        files.sync {
            from(source) { exclude("**/*.map") }
            into(outputDir.dir("web"))
        }
    }
}

android {
    namespace = "hu.partygames.app"
    defaultConfig {
        applicationId = "hu.partygames.app"
        versionCode = 180
        versionName = "1.8.0"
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
    // With -PphonesOnly even the debug APK leaves the emulators' libraries out, to be smaller to hand around.
    if (providers.gradleProperty("phonesOnly").isPresent) {
        defaultConfig.ndk.abiFilters += listOf("arm64-v8a", "armeabi-v7a")
    }
    // Compressed in the file that is handed around; the hand tracking library alone is 14 MB.
    packaging { jniLibs { useLegacyPackaging = true } }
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
            // Phones only: the hand tracking libraries are large, and nobody parties on an x86 emulator.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            signingConfig = signingConfigs.findByName("release")
            // With -PemulatorTest the shrunk build can be put on an emulator and tried out there.
            if (providers.gradleProperty("emulatorTest").isPresent) {
                ndk { abiFilters += "x86_64" }
                signingConfig = signingConfig ?: signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

// With -PwithWeb the app carries the browser client, so a hosting phone can seat people without the app.
if (providers.gradleProperty("withWeb").isPresent) {
    val webAssets = tasks.register<CopyWebClient>("copyWebClient") {
        dependsOn(":apps:web:wasmJsBrowserDistribution")
        source.set(rootProject.layout.projectDirectory.dir("apps/web/build/dist/wasmJs/productionExecutable"))
    }
    androidComponents {
        onVariants { variant ->
            variant.sources.assets?.addGeneratedSourceDirectory(webAssets, CopyWebClient::outputDir)
        }
    }
}

dependencies {
    implementation(project(":ui:app"))
    implementation(project(":server"))
    implementation(libs.ktor.server.cio)
    implementation(libs.androidx.activity.compose)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.play.code.scanner)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.mediapipe.tasks.vision)
    implementation(libs.mlkit.translate)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.uiTest)
    // The empty activity the screen tests draw in; debug builds only.
    debugImplementation(libs.compose.uiTestManifest)
    testImplementation(libs.compose.foundation)
    testImplementation(project(":ui:designsystem"))
}
