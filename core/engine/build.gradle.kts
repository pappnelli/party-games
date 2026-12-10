plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:model"))
        api(libs.coroutines.core)
    }
}
