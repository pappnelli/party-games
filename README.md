# Party Games

Android-first collection of drinking and ice-breaker party games, in Hungarian and English.
Built with Kotlin Multiplatform and Compose Multiplatform. The plan (in Hungarian) is in [docs/TERV.md](docs/TERV.md).

**Status:** version 1.5 ([download the APK](https://github.com/pappnelli/party-games/releases); server setup in [docs/FELHO.md](docs/FELHO.md)). Thirty-six single-phone games, plus twenty-seven games over several phones through a small server-authoritative Ktor server (`server.cmd`): rooms with a code and a QR code, joining from the app or any modern browser (Compose for Web), a TV view at `/tv`, the single-phone games in the browser too (installable for offline use), own cards in two languages shared by QR code or link, shared phones, reconnection, a synchronised clock for the buzzer and a party mix across phones. The server is ready for the internet (protocol version, rate limiting, precompressed web client) and ships as a Docker image built by CI.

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
| `apps:server` | Ktor game server, packaged by the [Dockerfile](Dockerfile) |
| `apps:web` | Browser client (Compose for Web) |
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

Every push builds a debug APK on GitHub Actions (Actions tab, artifact `party-games-debug-apk`) and publishes the server image to GitHub Packages; pushing a `v*` tag publishes a signed APK under Releases.

If Gradle fails on Windows with `Unable to establish loopback connection`, set the user environment variable
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\tmp` (any short, existing folder without spaces).

## Content

Decks are YAML files with both languages per card. The build validates them (unique ids, both languages,
length, levels) and bundles them as JSON. `content/sample` holds a small public sample.
