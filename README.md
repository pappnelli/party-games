# Party Games

Ivós és ismerkedős társasjátékok gyűjteménye magyarul és angolul: egy telefonon, több telefonon, TV-n és böngészőben.
*A bilingual (HU/EN) party game collection built with Kotlin Multiplatform, Compose Multiplatform and Ktor.*

**Letöltés:** [legfrissebb kiadás](https://github.com/pappnelli/party-games/releases/latest) ·
**Böngészőben:** [party-games-by-nelli.onrender.com](https://party-games-by-nelli.onrender.com)

> Az alkoholos szabályok felnőtteknek szólnak (18+). Senkit ne kényszeríts ivásra, ivás után ne vezess.
> Alkohol nélkül is játszható: a társaság beállításánál az ivás kikapcsolható.

## Tartalom

- [Telepítés](#telepítés) · [Engedélyek](#engedélyek) · [Adatkezelés](#adatkezelés) · [Hibaelhárítás](#hibaelhárítás)
- [Fejlesztőknek](#fejlesztőknek) · [Saját szerver](#saját-szerver) · [Kiadás](#kiadás) · [Biztonság](#biztonság)
- [Visszajelzés](#visszajelzés) · [Licenc](#licenc)

## Telepítés

**Android (8.0 vagy újabb)**

1. Nyisd meg a telefonon a [legfrissebb kiadást](https://github.com/pappnelli/party-games/releases/latest), és töltsd le az `.apk` fájlt (kb. 35 MB).
2. Nyisd meg a letöltött fájlt. Az Android ekkor engedélyt kér az „ismeretlen forrásból” telepítéshez: ezt a böngészőnek add meg.
3. Az app nincs fent a Play Áruházban, ezért a Play Protect rákérdezhet. Csak a fenti oldalról letöltött fájlt telepítsd.

**Frissítés:** az új APK-t telepítsd a régire, a beállítások és a saját paklik megmaradnak. Az
[Obtainium](https://github.com/ImranR98/Obtainium) app figyelni tudja az új kiadásokat.

**Ha a telepítés „az alkalmazás nincs telepítve” hibát ad:** a telefonon más aláírású (fejlesztői) változat van.
Előbb a saját paklikat add át QR-kóddal vagy linkkel, mert **az eltávolítás mindent töröl**, majd telepítsd újra.

**iPhone és számítógép:** telepíteni nem kell, a [webes változat](https://party-games-by-nelli.onrender.com) fut a
böngészőben. iPhone-on a *Megosztás → Főképernyőhöz adás* után appként indul, az első betöltés után internet nélkül is.

**TV vagy számítógép közös képernyőnek:** a böngészőben a `/tv` cím. Beírhatod egy meglévő szoba kódját, vagy nyithatsz
ott egyet; ilyenkor a telefonok a képernyőn látható QR-kóddal lépnek be, és az első vezeti a játékot.

## Engedélyek

| Engedély | Mire kell |
|---|---|
| Internet, hálózat | több telefonos mód, paklifrissítés |
| Kamera | csak a Légrajz játék, az első indításkor kéri; megtagadva a többi működik |
| Értesítés, előtérben futás, ébren tartás | amikor a te telefonod a szerver, hogy a szoba ne szakadjon meg |
| Rezgés | jelzések a játékokban |

## Adatkezelés

- **Nincs fiók, reklám, saját analitika vagy követés.**
- **A telefonon marad:** a játékosnevek, mentett társaságok, házi szabályok és saját paklik. A telefon biztonsági
  mentése (pl. Google-fiók) ezeket is mentheti.
- **Több telefonos mód:** a nevek, profilkártyák, válaszok, rajzok és fotók a szoba szerverén mennek át. A szerver
  csak a memóriában tartja őket, lemezre nem írja; az üres szoba legfeljebb 2 óra után törlődik, újraindításkor azonnal.
  A felhős szerver a [Render](https://render.com) szolgáltatásán fut, amelynek saját naplói lehetnek.
- **„Ezen a telefonon (internet nélkül)” mód:** a forgalom a helyi hálózaton marad.
- **Kamera:** a Légrajz a képet a telefonon dolgozza fel, nem küldi el.
- **Google-összetevők:** a QR-olvasó és a fordítás gomb a Google könyvtárait használja. A fordítás a telefonon fut, a
  nyelvi modellt egyszer letölti. Ezek a könyvtárak a Google saját feltételei szerint küldhetnek diagnosztikai adatot.
- **„Kérés másolása egy AI-nak”** (a következő kiadástól): az app csak a vágólapra tesz szöveget. Amit egy AI-appba
  illesztesz be, arra annak a szolgáltatónak a szabályai érvényesek.

**Törlés:** az app adatainak törlése vagy eltávolítása mindent eltávolít a telefonról.

## Hibaelhárítás

| Jelenség | Teendő |
|---|---|
| „A szerver ébred” hosszan látszik | Az ingyenes felhős szerver tétlenség után elalszik; várj kb. 1 percet. |
| A többiek nem érik el a telefonos szervert | Legyetek ugyanazon a wifin vagy hotspoton; a vendéghálózat sokszor tiltja az eszközök közti kapcsolatot. |
| Kiesett valaki a szobából | Az appot újra megnyitva a „Vissza a szobába” gombbal visszaléphet. |
| Elveszett a szoba | A szerver újraindult; nyiss új szobát. |

## Fejlesztőknek

**Felépítés:** a játéklogika tiszta, platformfüggetlen állapotgép; a több telefonos módban a szerver dönt
(a kliens csak a saját nézetét kapja meg). A döntések a [docs/adr](docs/adr) mappában, a terv a
[docs/TERV.md](docs/TERV.md) fájlban, az elhalasztott dolgok a [docs/PARKOLO.md](docs/PARKOLO.md) fájlban vannak.

| Modul | Tartalom |
|---|---|
| `core:model` | játékosok, buliprofil, következmények, ülésrend |
| `core:engine` | játékállapot-gép, házi szabályok sémája, helyi játékmenet |
| `core:content` | kétnyelvű paklik, saját lapok |
| `core:text` | magyar névtoldalékolás, sablonok |
| `core:net` | a szerver és a kliens közös protokollja |
| `games:*` | a játékok |
| `ui:*` | közös Compose felület |
| `server` | a Ktor játékszerver (a telefon is ezt futtatja) |
| `apps:android`, `apps:web`, `apps:server` | a három futtatható alkalmazás |
| `build-logic` | Gradle konvenciós pluginek és a tartalomfeldolgozás |

**Technológia:** Kotlin 2.4, Compose Multiplatform 1.13, Ktor 3.6, minSdk 26, targetSdk 37.

**Kell hozzá:** JDK 21 és Android SDK (37.1). IDE nem szükséges.

```powershell
git clone https://github.com/pappnelli/party-games.git; cd party-games
.\phone.cmd                                       # fordítás és telepítés telefonra (scripts/phone.ps1)
.\server.cmd                                      # helyi szerver a webes klienssel
.\gradlew.bat jvmTest :apps:server:test           # tesztek
.\gradlew.bat spotlessApply spotlessCheck detekt  # formázás és statikus elemzés
```

Ha Windowson `Unable to establish loopback connection` hibát kapsz, állítsd be a
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\tmp` környezeti változót (rövid, szóköz nélküli, létező mappa).

**Tartalom:** a paklik a `content/sample` mappa YAML fájljai, laponként mindkét nyelvvel. A build ellenőrzi őket
(egyedi azonosító, hossz, szintek). A repó nyilvános, ezért személyes vagy bizalmas lap ne kerüljön bele.

**Közreműködés:** külön ágon dolgozz, a fenti ellenőrzések legyenek zöldek, és nyiss pull requestet.

## Saját szerver

A [Dockerfile](Dockerfile) a szervert és a webes klienst egy konténerbe csomagolja.

| Változó | Jelentés |
|---|---|
| `PORT` | figyelt port (alapból 8080) |
| `HOST` | figyelt cím (alapból `0.0.0.0`) |
| `WEB_DIR` | a webes kliens fájljai |
| `TRUST_PROXY` | `1`, ha proxy áll előtte |

Állapotellenőrzés: `/health`. **Egy példány** fusson, mert a szobák a memóriában vannak. Internetre csak HTTPS mögött tedd.
A felhős telepítés lépései: [docs/FELHO.md](docs/FELHO.md).

## Kiadás

1. `versionCode` és `versionName` emelése az `apps/android/build.gradle.kts` fájlban.
2. `v1.2.3` alakú címke feltöltése: a GitHub Actions aláírt APK-t tesz a kiadások közé.
3. Az aláíráshoz a `SIGNING_KEYSTORE` és `SIGNING_PASSWORD` titkok kellenek. A kulcsfájl és a jelszó **soha** ne kerüljön
   a repóba; ha elvész, a telepített appok nem frissíthetők.

Feltöltés után a CI teszteket futtat, emulátoron kipróbálja a kiadási változatot, és frissíti a szerver
image-ét. A verziók változásai a [kiadások oldalán](https://github.com/pappnelli/party-games/releases) vannak.

## Biztonság

- A szoba a 4 betűs kóddal elérhető: csak azzal oszd meg, akivel játszani akarsz.
- A telefonos szerver titkosítatlan helyi kapcsolatot használ: csak megbízható hálózaton indítsd.
- A nyilvános szerver korlátozza a szobanyitást, a kódpróbálgatást és az üzenetek gyakoriságát.
- Biztonsági hibát ne írj le részletesen nyilvános hibajegyben, előbb jelezd privátban a repó tulajdonosának.

## Visszajelzés

Hibát vagy ötletet a [hibajegyek](https://github.com/pappnelli/party-games/issues) között jelezhetsz. Írd meg az app
verzióját, a telefon típusát, az Android verzióját, a játékot és a lépéseket. Neveket és személyes adatot ne írj bele.

## Licenc

A repóhoz még nincs licencfájl, ezért minden jog fenntartva: a kód és a lapok nem használhatók fel engedély nélkül.
A felhasznált könyvtárak a saját licenceik szerint érhetők el.
