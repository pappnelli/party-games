plugins { id("partygames.compose-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":games:never-have-i-ever"))
        api(project(":games:question-deck"))
        api(project(":games:quick"))
        api(project(":games:roles"))
        api(project(":games:cards"))
        implementation(project(":ui:designsystem"))
        implementation(project(":core:text"))
    }
}
