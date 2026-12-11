plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:engine"))
            api(libs.serialization.json)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.websockets)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
    }
}
