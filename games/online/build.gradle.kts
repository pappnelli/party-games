plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:net"))
        api(project(":core:content"))
    }
}
