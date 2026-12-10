plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:engine"))
        api(project(":core:content"))
    }
}
