// All build configuration lives in build-logic (convention plugins).
plugins { id("partygames.quality") }

// The web client has no npm packages of its own, so there is no lock file to keep.
tasks.matching { it.name == "kotlinWasmStoreYarnLock" }.configureEach { enabled = false }
