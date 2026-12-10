plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.serialization.json)
    }
}
