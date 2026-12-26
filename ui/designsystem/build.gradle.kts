plugins { id("partygames.compose-library") }

kotlin {
    // Without this the fonts do not get into the Android package.
    android { androidResources { enable = true } }
    sourceSets.commonMain.dependencies {
        implementation(libs.compose.resources)
    }
}

compose.resources {
    packageOfResClass = "hu.partygames.ui.designsystem.res"
}
