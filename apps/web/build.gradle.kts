plugins { id("partygames.web-app") }

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":ui:app"))
    }
}
