import hu.partygames.build.GenerateContentTask

// The game server: plain JVM, with the same decks the app bundles.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

kotlin {
    jvmToolchain(21)
}

val generateContent = tasks.register<GenerateContentTask>("generateContent") {
    // The full decks live in a private repository; when they are checked out here they replace the samples.
    val content = rootProject.layout.projectDirectory.dir("content")
    sourceDir.set(content.dir("private").takeIf { it.asFile.isDirectory } ?: content.dir("sample"))
    outputDir.set(layout.buildDirectory.dir("generated/content"))
}

sourceSets.main {
    resources.srcDir(generateContent.flatMap { it.outputDir })
}

dependencies {
    testImplementation(libs.findLibrary("kotlin-test").get())
}

// So that one "jvmTest" runs every test of the project.
tasks.register("jvmTest") { dependsOn("test") }
