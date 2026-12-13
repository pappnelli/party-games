// The room server itself: the cloud server runs it, and so does a phone hosting on its own network.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":games:online"))
    api(libs.ktor.server.websockets)
    implementation(libs.ktor.server.compression)
}
