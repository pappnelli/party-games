import hu.partygames.build.GenerateContentTask

// AGP 9 has built-in Kotlin support, so no kotlin-android plugin here.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
fun version(name: String) = libs.findVersion(name).get().requiredVersion.toInt()

android {
    compileSdk {
        version = release(version("compileSdk")) { minorApiLevel = version("compileSdkMinor") }
    }
    defaultConfig {
        minSdk = version("minSdk")
        targetSdk = version("targetSdk")
    }
}

val generateContent = tasks.register<GenerateContentTask>("generateContent") {
    sourceDir.set(rootProject.layout.projectDirectory.dir("content/sample"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(generateContent, GenerateContentTask::outputDir)
    }
}
