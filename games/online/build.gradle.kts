plugins { id("partygames.kmp-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:net"))
        api(project(":core:content"))
        implementation(project(":core:text"))
        implementation(project(":games:cards"))
        implementation(project(":games:question-deck"))
        implementation(project(":games:quick"))
    }
}
