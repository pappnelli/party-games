import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Shared Compose UI module (Android now, web in phase 2).
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun version(name: String) = libs.findVersion(name).get().requiredVersion.toInt()

kotlin {
    jvmToolchain(21)
    android {
        namespace = "hu.partygames" + project.path.replace(":", ".").replace("-", "")
        compileSdk {
            version = release(version("compileSdk")) { minorApiLevel = version("compileSdkMinor") }
        }
        minSdk = version("minSdk")
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.findLibrary("compose-runtime").get())
            implementation(libs.findLibrary("compose-foundation").get())
            implementation(libs.findLibrary("compose-ui").get())
            implementation(libs.findLibrary("compose-material3").get())
        }
    }
}
