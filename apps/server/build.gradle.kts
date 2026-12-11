plugins { id("partygames.server") }

application {
    mainClass.set("hu.partygames.server.MainKt")
}

dependencies {
    implementation(project(":games:online"))
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.websockets)
    implementation(libs.ktor.server.compression)
    implementation(libs.slf4j.simple)
    testImplementation(libs.ktor.client.cio)
}
