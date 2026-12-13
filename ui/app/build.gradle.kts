plugins { id("partygames.compose-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":games:never-have-i-ever"))
        api(project(":games:question-deck"))
        api(project(":games:quick"))
        api(project(":games:roles"))
        api(project(":games:cards"))
        api(project(":games:writing"))
        api(project(":games:drawing"))
        api(project(":games:online"))
        implementation(project(":ui:designsystem"))
        implementation(project(":core:text"))
        implementation(libs.qrose)
        implementation(libs.compose.resources)
    }
}
