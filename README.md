# Party Games

Android-first collection of drinking and ice-breaker party games, in Hungarian and English.
Built with Kotlin Multiplatform and Compose Multiplatform. The plan (in Hungarian) is in [docs/TERV.md](docs/TERV.md).

**Status:** phase 2c. Thirty-six single-phone games, plus twenty-seven games over several phones through a small server-authoritative Ktor server (`server.cmd`): rooms with a code and a QR code, joining from the app or any modern browser (Compose for Web), a TV view at `/tv`, shared phones, reconnection and a synchronised clock for the buzzer.

## Modules

| Module | Contents |
|---|---|
| `core:model` | Players, party profile, consequences, seating plan |
| `core:engine` | Pure game state machine, house-rule schema, local session |
| `core:content` | Bilingual card decks |
| `core:text` | Hungarian name suffixes and templates |
| `games:*` | One module per game |
| `ui:*` | Shared Compose UI |
| `apps:android` | Android application |
| `build-logic` | Gradle convention plugins and the content pipeline |

## Build

Requires JDK 21 and the Android SDK (platform 37.1, downloaded by Gradle if missing). No IDE needed.

```powershell
.\phone.cmd                              # build and run on a connected phone (see scripts/phone.ps1)
.\gradlew.bat jvmTest                    # unit tests
.\gradlew.bat spotlessApply              # format
.\gradlew.bat spotlessCheck detekt       # style and static analysis
.\gradlew.bat :apps:android:assembleDebug
```

Every push builds a debug APK on GitHub Actions (Actions tab, artifact `party-games-debug-apk`).

If Gradle fails on Windows with `Unable to establish loopback connection`, set the user environment variable
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\tmp` (any short, existing folder without spaces).

## Content

Decks are YAML files with both languages per card. The build validates them (unique ids, both languages,
length, levels) and bundles them as JSON. `content/sample` holds a small public sample.
