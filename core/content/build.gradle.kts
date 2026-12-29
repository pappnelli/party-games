plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:model"))
        api(project(":core:engine"))
    }
}
