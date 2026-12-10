plugins { id("partygames.compose-library") }

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":games:never-have-i-ever"))
        implementation(project(":ui:designsystem"))
        implementation(project(":core:text"))
    }
}
