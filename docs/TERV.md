# Party Games app – részletes terv (v0.3)

> Állapot: **v0.3 – a terv lezárva, indulhat a 0. fázis**. A ❓ jelölésű pontoknál a te döntésed kell.
> Az app neve egyelőre: **Party Games** (a végleges nevet később választod).
> A jegelt ötletek és a későbbre hagyott témák külön fájlban vannak: [PARKOLO.md](PARKOLO.md). Ezt folyamatosan frissítem.

### Változások a v0.2-höz képest
- **8. fejezet eldöntve:** a 21 kísérő módban, a Gyilkosos szerepkiosztóként marad, a Römi/Kanaszta csak pontozó + szabálytár lesz. A Römi/Kanaszta digitális változata és a Roxanne a [PARKOLO.md](PARKOLO.md)-ba került.
- **Időbecslés nem kell**, haladunk, ahogy alakul. **GitHub-fiók van.**

### Változások a v0.1-hez képest
- **A játékmódok kombinálhatók** (pl. TV + mindenki a saját telefonjáról, vagy TV + akinek nincs telefonja, az a hostén játszik). A 2. fejezetet újraírtam: minden mód annak a kérdése, hogy melyik játékos melyik eszközön van, és van-e közös képernyő.
- **Házi szabályok**: játékonként saját szabályok (pl. Királykupában mit jelent a Q), mentve és megoszthatóan. Új fejezet: 3.4.
- **Játékosonkénti nyelv (magyar/angol)**: mindenki a saját nyelvén látja a dolgokat, vegyes társaságban is. Új fejezet: 3.5.
- **Csatlakozás appból is** működik, nem csak böngészőből (2.3).
- **A nem egyértelmű játékok tisztázva**, és mindegyik bekerült a megfelelő családba (7. fejezet).
- **A Szabotőrök** valójában a küldetéses rejtett csapatos mechanika, ezért az **Árulók** családba olvadt (a külön „Tárna" törölve).
- **Új építőkocka:** *Előadás + szavazás* (Mentsd meg a bőröd!, Provokátor, Alibi).
- **Minden plusz ötletet elfogadtál** (15 új játék + app-szintű funkciók), ezek bekerültek a játéklistába és az ütemtervbe.
- **A zenelejátszást igénylő játékok jegelve** → [PARKOLO.md](PARKOLO.md).
- **Ingyenes app**, nyilvános GitHub-repó, minSdk 26.
- **Helyi build és tesztelés Play-fiók nélkül**: új alfejezet, 10.14.
- Az 1. fázist kettébontottam (1a / 1b), mert sokkal több játék fér bele.

---

### Állapot: a 2. fázis kész, v1.0.0 kiadva (2026-12-12)
Kód: `%USERPROFILE%\party-games` (GitHub: github.com/pappnelli/party-games).
- ✅ 0., 1a. és 1b. fázis: 32 egytelefonos játék. Nyitott részletek a PARKOLO.md-ben.
- ✅ 2a: Ktor szerver, szobák, csatlakozás kóddal az appból, több játékos egy telefonon, kijelző (TV) mód, újracsatlakozás; Poénpárbaj, Blöffölő, Csordaszellem. A szerver a laptopon fut (`server.cmd`).
- ✅ 2b: webes kliens (Compose for Web): böngészős csatlakozás, TV-nézet (`/tv`), QR-kód a váróban, azonos névvel visszaülés. A szerver adja ki az oldalt. A PoC alapján maradunk a Compose for Webnél (tömörítve kb. 4,5 MB; régi TV-böngésző még nincs kipróbálva).
- ✅ 2c: kilenc új játék (Fekete humor, Egyetlen szó, Vörös zászló, Tízes de…, Árnyalat, Ismerkedős bingó, Ki ismer jobban?, Ország-város, Bulikvíz), személyes Blöffölő, 15 korábbi játék több telefonos változata (összesen 27 több telefonos játék), órajel-szinkron, profilkártya, házi szabályok és buli-profil a váróban, pontok a díjátadóban, QR-olvasás az appból. Négy játék egy telefonon is megy (összesen 36). Ami kimaradt: PARKOLO.md.
- ✅ 2d: internetre felkészített szerver (protokollverzió, korlátozások, tömörített és gyorsítótárazott webes kliens, 2 órás szoba-lejárat), Docker image a CI-ból, kiadási workflow aláírt APK-hoz, több telefonos buli-mix, évtizedes dalcsomagok, kétnyelvű közös gombok. A szerver él: `https://party-games-by-nelli.onrender.com`. A [v1.0.0](https://github.com/pappnelli/party-games/releases) aláírt APK-ja a Releases oldalon van ([FELHO.md](FELHO.md)).

---

## Tartalom

0. [Összefoglaló](#0-összefoglaló)
1. [Célok és alapelvek](#1-célok-és-alapelvek)
2. [Felállások: hogyan használjuk az eszközöket](#2-felállások-hogyan-használjuk-az-eszközöket)
3. [Buli-profil, következmények, házi szabályok, nyelvek](#3-buli-profil-következmények-házi-szabályok-nyelvek)
4. [Építőkockák (újrahasznosítható modulok)](#4-építőkockák-újrahasznosítható-modulok)
5. [Játékcsaládok – játékonként](#5-játékcsaládok--játékonként)
6. [Összesítő táblázat](#6-összesítő-táblázat)
7. [A tisztázott játékok](#7-a-tisztázott-játékok)
8. [Ahol a telefon szinte felesleges (eldöntve)](#8-ahol-a-telefon-szinte-felesleges-eldöntve)
9. [App-szintű funkciók (a plusz ötletekből)](#9-app-szintű-funkciók-a-plusz-ötletekből)
10. [Technológia és architektúra](#10-technológia-és-architektúra)
11. [UX és design](#11-ux-és-design)
12. [Felelős ivás, jog, adatvédelem, Play Store](#12-felelős-ivás-jog-adatvédelem-play-store)
13. [Ütemterv (fázisok)](#13-ütemterv-fázisok)
14. [Mitől lesz ez erős az önéletrajzban](#14-mitől-lesz-ez-erős-az-önéletrajzban)
15. [Kockázatok](#15-kockázatok)
16. [Döntések és nyitott kérdések](#16-döntések-és-nyitott-kérdések)
17. [Következő lépés](#17-következő-lépés)

---

## 0. Összefoglaló

- **Mit építünk:** Android-first, **ingyenes** parti-játék gyűjteményt (ivós + ismerkedős). A 48 eredeti játékötletet és 15 új játékot **12 játékcsaládba** vontam össze. Mindegyik saját nevet és saját tartalmat kap, **magyarul és angolul**.
- **Rugalmas felállások:** egy telefon körbeadva · telefon + TV · mindenki a saját eszközéről · TV + saját eszközök · **vegyesen** (akinek nincs telefonja, a hostén játszik) · kísérő mód fizikai játékokhoz. Ugyanaz a játék több felállásban is mehet, és ezeket nem kell külön lefejleszteni.
- **„Mi a lényeg ma este?"**: az elején csúszkákkal állítható az *ivás*, az *ismerkedés*, a *vadság* és a *verseny*. Minden játék ehhez igazítja a tartalmat és a büntetéseket (korty ↔ pont ↔ feladat ↔ semmi). **Házi szabályokkal** bármelyik játék testre szabható.
- **Játékosonkénti nyelv:** mindenki magyarul vagy angolul látja a saját képernyőjét, a közös képernyő pedig vegyes társaságban kétnyelvű.
- **Technológia:** **Kotlin Multiplatform + Compose Multiplatform** (Android app + webes kliens) és **Ktor** szerver. A játékszabályokat egyetlen, közös Kotlin motor írja le, amely a telefonon offline, a szerveren és a böngészőben is fut. Később jön a **LAN mód**, ahol a host telefonja a szerver.
- **Play-fiók nélkül is tesztelhető:** közvetlen APK-telepítés a saját telefonra, a barátoknak Firebase App Distributionnel vagy GitHub Release-szel.
- **Fázisok:** 0 – alapok → 1a/1b – egytelefonos offline változat (~35 játék, mert a legtöbb közös motort használ) → 2 – többeszközös + TV → 3 – valós idejű rajz és rejtett szerepek → 4 – kártyaasztal + tábla → 5 – kamera/AR, fotó, LAN, Chromecast.

---

## 1. Célok és alapelvek

### Célok
1. **Egy app minden bulira**: ne kelljen 6 különböző appot, kártyapaklit és jegyzetet előszedni.
2. **Kétféle cél egyszerre**: *ivós* (pörgés, nevetés) és *ismerkedős* (idegenek közti jég megtörése, haverok jobb megismerése). A kettő aránya állítható.
3. **Android-first, megbízható, hosszú életű** technológia.
4. **Portfólióértékű projekt**: tiszta architektúra, tesztek, CI/CD, publikált app, nyilvános GitHub-repó.

### Alapelvek
| Elv | Mit jelent a gyakorlatban |
|---|---|
| **A telefon a bulit szolgálja, nem fordítva** | Rövid képernyőidő, nagy gombok, a figyelem a társaságon marad. Ha egy játékban a telefonnak kevés szerepe van, akkor is segítünk: szabály, időzítő, pontozás, ötletek. |
| **Mindig lehet passzolni** | Minden kérdésnél és feladatnál ott a „Passz" gomb. Hogy ennek mi az ára (korty, pont, semmi), azt a profil dönti el. |
| **Saját identitás, saját szabályok** | A mechanikák ismert játékokból jönnek, de saját nevet, grafikát és tartalmat kapnak. Emellett **a társaság maga is átírhatja a szabályokat** (3.4). |
| **Offline először** | Az egytelefonos játékok internet nélkül is menjenek. |
| **Bárki beszállhat, ahogy tud** | Appból vagy böngészőből, saját telefonnal vagy a hostén. Senki ne maradjon ki azért, mert nincs nála telefon. |
| **Mindenki a saját nyelvén** | Magyar és angol játékos ugyanabban a játékban. |
| **Kevesebb, de jobb** | Inkább kevesebb kiforrott játék közös motoron, mint sok félkész. |

---

## 2. Felállások: hogyan használjuk az eszközöket

### 2.1 Az alapgondolat: játékosok ↔ eszközök ↔ képernyők
A „módok" nem külön programok, hanem **egyetlen modell különböző beállításai**:

- **Közös képernyő** (0, 1 vagy több): mindenki látja (TV, laptop, a host telefonja asztalra téve). Ez mutatja a *nyilvános nézetet*.
- **Játékos-eszköz** (1 vagy több): olyan telefon (appban vagy böngészőben), amelyhez **egy vagy több játékos** tartozik. Ez mutatja a játékos *privát nézetét*.
- Ha egy eszközhöz több játékos tartozik, a privát részeknél automatikusan bekapcsol a **körbeadós minta**: „Add át Annának → koppints, ha csak te látod".
- Ha nincs közös képernyő, akkor a host telefonja felváltva közös és privát képernyő.

A motor minden játéknál ugyanazt adja: egy nyilvános nézetet és játékosonként egy privát nézetet. **Hogy ezek melyik kijelzőn jelennek meg, az a felállás dolga**, ezért egy játékot nem kell felállásonként újraírni.

### 2.2 Tipikus felállások (bármelyik kombinálható)
| Felállás | Közös képernyő | Játékos-eszközök | Mikor jó |
|---|---|---|---|
| 📱 **Egy telefon** | a telefon maga | 1 eszköz, mindenki rajta (körbeadva) | Gyors kezdés, offline, kevés ember |
| 📱+📺 **Telefon + TV** | TV/laptop | 1 eszköz (a host telefonja, privát részekhez körbeadva) | Nagyobb társaság, látványos játékok (Lóverseny, Frekvencia) |
| 📱📱 **Mindenki a sajátjáról** | a host telefonja | mindenkinek saját | Nincs TV, de mindenkinél van telefon |
| 📺+📱📱 **TV + mindenki a sajátjáról** | TV | mindenkinek saját | A „teljes élmény": írós, rajzos, szavazós, szerepes játékok |
| 🔀 **Vegyes** | TV vagy host telefon | akinek van, a sajátjáról; akinek nincs, a hostén | Lemerült telefon, nagyi, aki nem akar telepíteni semmit |
| 🃏 **Kísérő** | opcionális | opcionális | Fizikai játék mellé, bármelyik felállással kombinálva |

**Korlát:** néhány játékban mindenkinek **egyszerre** kell titokban cselekednie (pl. Összhang, ahol bármikor letehetsz egy lapot). Ezeknél egy eszközön nem lehet két játékos. A játék adatlapja ezt jelzi, a lobby pedig figyelmeztet.

### 2.3 Csatlakozás: appból is, böngészőből is
- A host létrehoz egy **szobát** → 4 betűs kód + QR-kód.
- **Akinek megvan az app:** „Csatlakozás" → kód vagy QR. Plusz lehetőségek: rezgés, mentett név/avatar/nyelv, stabilabb újracsatlakozás, később LAN mód és hostolás.
- **Akinek nincs:** a QR-kód egy webcímre visz, és **böngészőben, telepítés nélkül** bent van. Ugyanazokat a képernyőket látja.
- **Akinek nincs telefonja:** a host a lobbyban hozzáadja „helyi játékosként" a saját telefonjára (vagy bármelyik másik csatlakozott telefonra).
- **Újracsatlakozás:** ha lemerül vagy bezárul a böngésző, ugyanazzal a névvel visszaül a helyére.
- **Szerver-autoritatív:** a játékállapotot a szerver tartja, így ha a host kilép, a játék nem omlik össze (a „VIP" szerep átadható).

### 2.4 📺 TV / kivetítés
- A TV-n vagy laptopon egy böngésző megnyitja a `/tv` oldalt → QR-kód → a host párosítja.
- A TV a közös asztal: kérdések, szavazás eredménye, animált lóverseny, rajzok, pontszámok.
- **Képernyőtükrözés** (Android „Cast" / Smart View) az egytelefonos felállásban fejlesztés nélkül is működik, ehhez a UI fekvő módban is jól fog kinézni.
- Később: **Google Cast (Chromecast)**, opcionálisan Android TV app.
- A TV-nézet „10 lábas UI": 3 méterről is olvasható.

### 2.5 🃏 Kísérő mód
Amikor a játék lényege offline történik (valódi kártya, beszélgetés), az app ezekkel segít: **szabálytár** (házi szabályokkal), **időzítő**, **körszámláló**, **pontozó / kortynapló**, **aktív szabályok és szerepek kijelzése** („Peti a kérdésmester"), **ötletgenerátor**.

### 2.6 🛜 LAN mód (5. fázis)
Internet nélkül a host telefonja **maga futtatja a szervert** a helyi wifin vagy a saját hotspotján. A többiek QR-kóddal csatlakoznak, és a host telefonja kiszolgálja nekik a webes klienst is. Ugyanaz a szerverkód fut a felhőben és a telefonon.

---

## 3. Buli-profil, következmények, házi szabályok, nyelvek

### 3.1 Buli-profil (a buli elején, 10 másodperc)
| Csúszka | Szintek | Mire hat |
|---|---|---|
| 🍺 **Ivás** | 0 – alkoholmentes · 1 – kortyolgatós · 2 – rendes · 3 – kemény | Büntetések átváltása, ivós kártyák aránya, hidratálás-emlékeztető |
| 🤝 **Ismerkedés** | 0 – csak poén · 1 – könnyed · 2 – személyes · 3 – mély | Kérdések személyessége, „tudj meg valamit a másikról" körök aránya |
| 🌶️ **Vadság** | 0 – családbarát · 1 – csípős · 2 – felnőtt · 3 – elvadult (lásd 3.6) | Mennyire felnőttes, elvadult, ciki vagy szexi egy lap |
| 🏆 **Verseny** | 0 – csak lazulás · 1 – vegyes · 2 – pontozott | Pontok, ranglista, győztes vs. „senki nem veszít" |

Előbeállítások egy koppintással: **Első találkozás**, **Haveri pia**, **Páros este**, **Céges/családi**, **Teljes káosz**. Ehhez jön a társaság típusa (*idegenek / ismerősök / jó barátok / párok*). Idegenek között például a „Ki a legvalószínűbb…" helyett bemutatkozós kérdések jönnek.

### 3.2 Következmény-motor
A játékok nem azt mondják, hogy „igyál 2 kortyot", hanem absztrakt következményt adnak: `Consequence(target = Anna, weight = 2, reason = "kisebbségben maradtál")`. A profil váltja át:

| Ivás szint | weight = 2 jelentése |
|---|---|
| 0 | −2 pont vagy mini-feladat |
| 1 | 1 korty |
| 2 | 2 korty |
| 3 | 3 korty / ritkán „fenékig" |

Kiegészítők: **kortynapló** játékosonként finom figyelmeztetéssel, **hidratálás-kör**, **joker/passz-kártyák**, és **jutalmak** is („oszd ki a 2 kortyot", „mentesülsz egy körből").

### 3.3 Játékos-profilkártya (ismerkedéshez)
A lobbyban mindenki opcionálisan kitölt 3–5 gyors kérdést magáról. Ezt több játék is felhasználja: Blöffölő (személyes változat), Ismerkedős bingó, Ki ismer jobban?, Két igaz egy kamu, Körforgó beszélgetés, este végi díjátadó.

### 3.4 Házi szabályok 🆕
Minden játék **adatként** írja le a szabályait, így ezek az appban szerkeszthetők:

1. **Beállítások** (minden játéknál): kapcsolók, számok, választók. Pl. Bomba: min/max idő, szótag vagy kategória; Kakukktojás: egy vagy két kakukktojás; Frekvencia: pontozási zónák.
2. **Kártya → szabály hozzárendelés** (pakli-alapú játékoknál). Pl. **Királykupa**: minden laphoz választható egy szabálytípus és egy saját szöveg:
   - *Q* → „Kérdésmester" (alapértelmezés) → átírható pl. „**Q: a balodon ülővel csak rímben beszélhetsz a következő Q-ig**".
   - A szabálytípus mondja meg az appnak, mit kell követnie: *egyszeri esemény* (pl. mindenki iszik), *tartós szerep* (mester, amíg a következő ugyanilyen lap ki nem jön), *új szabály hozása* (bekerül az aktív szabályok közé), *korty kiosztása*, *mini-játék indítása* (pl. Kategóriák vagy Bomba az appból), vagy *csak szöveg*.
   - Az app így a saját szabályaidat is **nyilvántartja és kijelzi**, nem csak felolvassa.
3. **Mentett szabálykészletek**: „Peti-féle Királykupa", „Céges Busz" – társasághoz köthető.
4. **Megosztás QR-kóddal / linkkel**, hogy egy másik társaság is betölthesse.
5. **Szabálykártyák (káosz réteg)**: bármelyik játék fölé kapcsolható globális szabályok („10 percig tilos a „nem" szó"). Saját szabálykártyák is írhatók.

Technikailag: minden játéknak van egy `RuleSchema`-ja (milyen beállítások vannak, milyen értékekkel), a házi szabálykészlet ennek egy kitöltött példánya, és a játék indításakor a motor ezt kapja meg. Így a szerkesztő UI **automatikusan generálható** a sémából, nem kell játékonként kézzel megírni.

### 3.5 Játékosonkénti nyelv (magyar / angol) 🆕
- **Minden játékosnak saját nyelve van** (az eszköz nyelvéből, vagy kézzel választva a lobbyban).
- **Privát képernyő:** mindenki a saját nyelvén látja a saját kártyáját, szerepét, feladatát.
- **Közös képernyő (TV / host telefon):** a szoba fő nyelvén, és ha a társaság vegyes, **automatikusan kétnyelvű** (fő nyelv nagyban, a másik alatta kisebben). Ez kikapcsolható.
- **Egytelefonos körbeadásnál:** az app tudja, ki következik, ezért a privát kártyát az ő nyelvén mutatja.
- **Tartalom:** minden kártya **egyetlen entitás, két nyelvi szöveggel** (azonos azonosítóval), nem két külön pakli. Így bármelyik kártya bármelyik játékosnak megjeleníthető a saját nyelvén. A CI ellenőrzi, hogy mindkét nyelv megvan-e; ami csak egy nyelven létezik, az vegyes társaságban nem kerül elő.
- **A játékosok által írt szöveg** (pl. Poénpárbaj válaszai) eredetiben jelenik meg. Opcionális **fordítás gomb**: az Android appban a Google **ML Kit eszközön futó fordítója** (offline, ingyenes, tud magyarul), a webes klienseknél szerveroldali fordítás (5. fázis, opcionális).
- **Nyelvérzékeny játékok:** ahol a játék szavak egyezésén vagy nyelvi formán múlik (Egyetlen szó, Csordaszellem, Ország-város, Bomba szótagos módja, Emojirejtvény közmondásai), ott a játék jelzi, hogy egy nyelven érdemes játszani, vagy átvált egy nyelvfüggetlen változatra (pl. Bombánál szótag helyett kategória).
- **Nyelvtan:** a névbe illesztett mondatok nyelvenként külön sablont kapnak; magyarul a toldalék a névhez igazodik (*Annának / Péternek*, *Annával / Péterrel*, *Zsolttal*).

### 3.6 A lapok szintje és témái 🆕 (2026-12-14)

**A 🌶️ szint azt mutatja, mennyire felnőttes, elvadult, ciki vagy szexi egy lap.** Nem csak a szexről szól: minden témának van mind a négy fokozata.

| Szint | Mit jelent | Próba |
|---|---|---|
| 0 | családbarát | gyerek és nagymama előtt is felolvasható |
| 1 | csípős | kicsit ciki vagy flörtös, de bárki vállalja |
| 2 | felnőtt | gyerek előtt már nem: másnaposság, exek, hazugságok, pénzgondok, utalás a szexre |
| 3 | elvadult | nagyon ciki, nagyon felnőttes vagy nyíltan szexi; **családbarát lap soha nem lehet 3-as** |

Ha egy 3-as lapot pirulás nélkül fel lehet olvasni a szülők előtt, akkor nem 3-as.

#### Határok, a 3-as szinten is

- Nem céloz csoportot (származás, vallás, szexuális irányultság, fogyatékosság, testalkat).
- Nem biztat veszélyes ivásra vagy törvénysértésre.
- Aki nem akar válaszolni, passzolhat.
- Gyerekkorról és kamaszkorról szóló lap egyik szinten sem lehet szexuális.

#### Témák

| Téma | 0 | 1 | 2 | 3 |
|---|---|---|---|---|
| Hétköznapok | elaludtam filmen | napokig kerülgettem a mosogatót | három napig ugyanabban a ruhában mászkáltam | meztelenül futottam össze valakivel, akivel nagyon nem kellett volna |
| Buli és ivás | elsőként mentem haza | táncoltam az asztalon | nem emlékeztem, hogyan jutottam haza | fél cipőben, idegen lakásban ébredtem |
| Rossz szokások | rágom a körmöm | a vécén órákig telefonozom | rendszeresen hazudom, hogy úton vagyok | a zuhany alatt pisilek, és nem is bánom |
| Ciki helyzetek | rossz embernek integettem | anyának hívtam a tanárt | rossz csoportba küldtem a kibeszélést | rám nyitottak a lehető legrosszabb pillanatban |
| Felnőtt teendők | halogattam a porszívózást | lejárt az igazolványom | felszólítást kaptam egy elfelejtett csekk miatt | egy éjszaka alatt elment a fél fizetésem, és nem tudom, mire |
| Munka és kötelességek | elkéstem egy megbeszélésről | kamu betegséggel maradtam otthon | másnaposan tartottam előadást | a céges bulin olyat mondtam a főnökömnek, hogy hétfőn bujkáltam |
| Múlt | volt egy szörnyű frizurám | hazudtam a jegyeimről | eltitkoltam egy komoly kárt | van egy éjszakám, amiről máig csak a cenzúrázott változatot mesélem |
| Jövő | szeretnék kutyát | félek, hogy 40 évesen is albérletben leszek | nem tudom, jó szakmát választottam-e | pontosan tudom, kinek mit vágnék a fejéhez, ha nyernék a lottón |
| Barátság és család | elfelejtettem egy szülinapot | kamu indokkal mondtam le egy programot | kibeszéltem egy közeli barátot | a családi ebéden derült ki, mit műveltem szilveszterkor |
| Randi és szex | tetszett valaki | csókolóztam egy buliban | exnek írtam éjjel | szex közben rossz nevet mondtam |
| Pénz és vásárlás | vettem valamit, mert akciós volt | a fizetés előtt tésztán éltem | titkoltam, mennyit költöttem | olyat rendeltem, amit a szomszéd bontott ki, és elsüllyedtem |
| Telefon és netes élet | lefekvés előtt „csak öt percet” görgettem | rákerestem saját magamra | álprofilról nézegettem valakit | majdnem meztelen képet küldtem a családi csoportba |
| Lakótárs és együttélés | megettem más joghurtját | úgy tettem, mintha nem látnám a szemetet | más törölközőjét használtam | a lakótársam ágyát olyasmire használtam, amiről nem tud |
| Utazás és nyaralás | otthon hagytam a töltőt | lekéstem a járatot | elvesztettem az irataimat külföldön | nyaraláson olyat műveltem, hogy kitiltottak a helyről |
| Test és higiénia | horkolok | fürdés helyett dezodort használtam | évekig halogattam a fogorvost | az első randin jött rám a hasmenés |
| Konyha és evés | odaégettem a rizst | a leejtett falatot megettem | lejárt ételt szolgáltam fel vendégnek | meztelenül sütöttem valamit, és azonnal megbántam |
| Közlekedés | rossz buszra szálltam | a végállomásig aludtam | jegy nélkül kaptak el | a taxiban elaludva idegen címre vitettem magam |
| Gyerekkor és kamaszkor | féltem a sötétben | aláírást hamisítottam az ellenőrzőbe | kiszöktem éjjel | a titkos házibulim után a szüleim új kanapét vettek |
| Titkok és hazugságok | azt mondtam, ízlik, pedig nem | úgy tettem, mintha ismernék egy zenekart | évekig fenntartottam egy füllentést | lefeküdtem valakivel, és a barátaimnak máig letagadom |
| Vélemények és viták | az ananász jó a pizzán | a társaság kedvenc filmje unalmas | nem minden barátságot éri meg fenntartani | megmondom, kivel nem mennék soha nyaralni a jelenlévők közül |
| Önismeret | nehezen döntök | irigy voltam egy barátomra | félek, mit gondolnak rólam | van egy fantáziám, amit magamnak is nehéz bevallanom |
| Mi lenne, ha | egy napig láthatatlan lennék | belenéznék valaki telefonjába | egyik napról a másikra felmondanék | kivetítenék a tévére a keresési előzményeimet |

**Arány:** minden szinten a randi és szex a lapok legfeljebb 15–25%-a, a többi a többi témán oszlik el.

#### Kéréssablon új ötletekhez

```text
Írj lapokat a(z) [PAKLI NEVE] paklihoz, magyarul, soronként egyet.
A szint (0-3) azt mutatja, mennyire felnőttes, elvadult, ciki vagy szexi a lap.
0 = családbarát. 3 = elvadult: nagyon ciki, nagyon felnőttes vagy nyíltan szexi;
családbarát lap nem lehet 3-as.
Témák, vegyesen minden szinten: hétköznapok, buli és ivás, rossz szokások,
ciki helyzetek, felnőtt teendők, munka és kötelességek, múlt, jövő,
barátság és család, randi és szex, pénz és vásárlás, telefon és netes élet,
lakótárs és együttélés, utazás, test és higiénia, konyha és evés, közlekedés,
gyerekkor és kamaszkor, titkok és hazugságok, vélemények és viták,
önismeret, "mi lenne, ha".
A randi és szex szintenként legfeljebb a lapok 15-25%-a.
Ne célozzon csoportot, ne biztasson veszélyes ivásra vagy törvénysértésre.
Gyerekkorról szóló lap ne legyen szexuális.
Minden sor végére írd oda: | pikáns 0, 1, 2 vagy 3
```

---

## 4. Építőkockák (újrahasznosítható modulok)

| # | Építőkocka | Mit tud | Hol használjuk |
|---|---|---|---|
| A | **Pakli + Időzítő** | Címkézett, kétnyelvű kártyák húzása szűréssel, keverés ismétlés nélkül, időzítő, hang, rezgés, **névbe illesztés** | Én még soha, Pörgő, 5 mp, Emoji, Felelsz vagy mersz… |
| B | **Szerepkiosztó** | Titkos szerepek/szavak kiosztása, éjszakai fázisok narrálása, csapatok, párosítás | Kakukktojás, Kém, Vérfarkas, Árulók, Alibi, Körforgó beszélgetés |
| C | **Kérdés → Válasz → Szavazás** | Privát beírás, anonimizálás, párosítás, szavazás, pontozás, kontextusból kiragadás | Poénpárbaj, Blöffölő, Fekete humor, Ki mondta?, Ország-város |
| D | **Vászon / Lánc** | Rajzfelület (vektoros vonalak), **vonal- és időkorlát**, valós idejű szinkron, visszajátszás, lánc | Gyorsfirka, Firkapárbaj, Hamis művész, Rajztelefon, Activity, Légrajz |
| E | **Skála & Asszociáció** | Csúszka/tárcsa, színrács, szóegyezés-felismerés (szótövezés) | Frekvencia, Árnyalat, Egyetlen szó, Csordaszellem, Tízes, de… |
| F | **Buli-triggerek** | Véletlen események, globális szabálykártyák | Bármelyik játék fölött (káosz réteg) |
| G | **Buzzer / Reflex** | Ki nyomta előbb (órajel-szinkronnal), osztott képernyő | Gyorsabb kéz, Bulikvíz, Bomba |
| H | **Virtuális pakli (közös)** | Francia és **magyar kártya**, piramis, lóverseny-animáció, **kártya → szabály hozzárendelés** | Királykupa, Busz, Lóverseny |
| I | **Kártyaasztal (titkos kezek)** | Mindenkinek saját kéz, közös asztal, körök, szabálymotor | Makaó, Elnök, 31, Összhang, Fekete humor |
| J | **Tábla** | Kocka, mezők, bábuk, mezőkhöz kötött akciók, **mini-játék indítása** | Bulitábla |
| K | **Média** | Kamera, kézkövetés, fotóválasztó, hangok | Légrajz, Kié ez a kép?, Fotókihívás |
| L | **Bajnokság / Bracket** | Kieséses ágrajz, tippelés | Bajnokság, Sörpong-kísérő, Tízes, de… döntő |
| M | **Pontozó + Kortynapló** | Pontok, korty, ranglista, statisztika, díjak | Minden játék |
| N 🆕 | **Előadás + Szavazás** | Véletlen szerep/tárgy/állítás kiosztása, **beszédidőzítő** (pl. 30 mp), a következő előadó jelzése, szavazás (egytelefonon rámutatással vagy gombokkal, többeszközön anonim) | Mentsd meg a bőröd!, Provokátor, Alibi, Két igaz egy kamu |

---

## 5. Játékcsaládok – játékonként

Jelölés: 📱 egy telefon · 📺 TV-vel · 📱📱 saját eszközökről · 🃏 kísérő mód. A **félkövér** a javasolt elsődleges felállás. A felállások a 2. fejezet szerint kombinálhatók (pl. 📺+📱📱 vagy vegyes).
A végleges nevek saját nevek lesznek; az itteniek munkacímek.

---

### 5.1 Család: **Kérdés-pakli** (A + F + M)
| Játék (inspiráció) | Munkacím | Felállás | Hogyan alakítjuk át |
|---|---|---|---|
| Never Have I Ever | **Én még soha** | **📱** 📺 📱📱 | Ivós: aki csinálta, iszik. Ismerkedős: aki csinálta, **elmeséli 30 mp-ben**. Többeszközön anonim igen/nem gomb, a TV kiírja: „5-ből 3-an már…" (anonim vagy bátor mód). |
| Most Likely To | **Ki a legvalószínűbb?** | **📱** 📱📱 | Egytelefonon „3-2-1, mutass rá!", többeszközön anonim szavazás + statisztika. Idegenek közt bemutatkozós kérdésekre vált. |
| Paranoia | **Paranoia** | **📱** | Privát kérdés a súgónak → a megnevezett kérhet animált pénzfeldobást; ha fej, kiderül a kérdés (ivós szinten ihat is érte). |
| Drink it 🆕 | **Pörgő** | **📱** 📺 | A kijelző diktálja a tempót: „Igyál, ha… / Csináld meg, ha… / Mindenki, aki…", **játékosnevekkel** („Anna és Peti, cseréljetek helyet"). Több körön át tartó szabályok („A következő 3 körben Peti a pincér"), mini-szavazások, **villámkörök**. Ez a család „alapjárata", sok kártyatípussal; nem ivós módban pont vagy feladat jár. |
| Ragebait 🆕 | **Provokátor** | **📱** 📺 📱📱 | Sorsolással valaki megkapja a *provokátor* szerepet és egy szándékosan megosztó állítást (vagy maga talál ki egyet). Időzített vita, majd szavazás: kit húzott fel legjobban, ki védte meg legjobban, egyetért-e a többség. Csipkelődős, de a tartalom **nem sértő csoportokra** (lásd 12.), inkább „ananász a pizzán" típusú. *Építőkocka: N.* |
| *(plusz)* Truth or Dare | **Felelsz vagy mersz** | **📱** | Klasszikus, vadság-szintekkel, „a szobában maradva" szűrővel. |
| *(plusz)* Would You Rather | **Ezt vagy azt?** | 📱 **📱📱** | Többeszközön a szavazás után a kisebbség iszik, vagy megvédi a döntését. |

---

### 5.2 Család: **Gyors & passzold** (A + G)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Pass the Bomb | **Bomba** | **📱** | Szótag vagy kategória, mondasz egy szót és passzolod, rejtett véletlen idő, gyorsuló ketyegés + rezgés. Vegyes nyelvű társaságnál kategória-mód. |
| 5 sec | **5 másodperc** | **📱** 📺 | „Mondj 3 …-t 5 mp alatt!", a többiek ítélnek. |
| Categories | **Kategóriák** | **📱** | Téma („Fagyiízek"), körben egymás után kell mondani egy-egy elemet; aki elakad, túl lassú vagy ismétel, kiesik / iszik / büntetőpontot kap. A telefon: téma, **körönkénti gondolkodási idő** (opcionális metronóm, gyorsuló), „ismételt!" és „elakadt!" gomb, kiesési sorrend, a végén győztes. |
| Ki nyomja meg előbb? | **Gyorsabb kéz** | **📱** (osztott képernyő) **📱📱** | Egytelefonon 2–4 sarokzóna, többeszközön buzzer **órajel-szinkronnal**. |
| *(plusz)* Heads Up-szerű | **Homlokra!** | **📱** | Telefon a homlokon, döntéssel (előre = talált, hátra = passz), gyorsulásmérővel. |

---

### 5.3 Család: **Írj és szavazz** (C + L + M)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Quiplash | **Poénpárbaj** | **📺+📱📱** | Két játékos ugyanarra a kérdésre ír vicces választ, a többiek szavaznak. Ismerkedős: a kérdések a jelenlévőkről szólnak. |
| Cards Against Humanity | **Fekete humor** | **📺+📱📱** | Ugyanaz a motor, de **kézből** választasz kártyát. Saját magyar és angol tartalom. |
| Fibbage | **Blöffölő** | **📺+📱📱** | Igaz tény hiányos mondattal, mindenki ír egy hihető hazugságot, a valódit kell megtalálni. **Személyes változat:** a tény az egyik játékosról szól. |
| Survive the Internet | **Kontextus nélkül** | **📺+📱📱** | A válaszodat a gép egy másik játékos elé teszi egy egészen más kontextusba. |
| Bracketeering | **Bajnokság** | **📺+📱📱** | A válaszok kieséses ágrajzban versenyeznek, tippelni lehet a győztesre. |
| Red Flags | **Vörös zászló** | **📺+📱📱** | Randipartner összerakása 2 pozitív tulajdonságból, a szomszéd rátesz egy vörös zászlót. |
| She/He is a 10, but… | **Tízes, de…** | **📺+📱📱** 📱 | Valaki ír egy „de…"-t, mindenki pontoz 1–10-ig. A Vörös zászló testvérjátéka. |
| Herd Mentality | **Csordaszellem** | **📺+📱📱** 📱 | A többséggel kell egyezni; a kisebbségnél marad a „rózsaszín tehén". Magyar szóegyezés-felismerés kell. |
| Ki mondaná ezt? 🆕 | **Ki mondta?** | **📱📱** 📱 | Mindenki **anonim módon beír** egy furcsa véleményt, aranyköpést vagy tipikus mondatot. A közös képernyő egyenként felolvassa, a többiek tippelnek, kitől származik. Pontot kap, aki eltalálja, és az is, akit senki nem talált el. Egytelefonon is megy: körbeadva, takart beírással. |
| *(plusz)* Two Truths and a Lie | **Két igaz, egy kamu** | **📺+📱📱** 📱 | Mindenki beír 3 állítást magáról, a többiek szavaznak a hazugságra. |
| *(plusz)* | **Ország-város** | **📱📱** 📺 | Magyar klasszikus (angolul „Scattergories"-szerű): betű + kategóriák, időre, mindenki a saját telefonján ír. Automatikus ellenőrzés (egyezés, üres mező), vitás szavaknál szavazás. Nyelvérzékeny. |

---

### 5.4 Család: **Előadós** 🆕 (N + M)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Mentsd meg a bőröd! 🆕 | **Mentsd meg a bőröd!** | **📱** 📺 📱📱 | Az app sorsol egy **vészhelyzetet** (süllyedő hajó, zuhanó hőlégballon, zombiapokalipszis, …) és mindenkinek egy **véletlen szerepet vagy tárgyat** (pl. „nyugdíjas bűvész", „egy doboz zsírkréta"). Mindenkinek 30 mp jut, hogy megvédje, miért ő érdemli meg az utolsó helyet. A végén szavazás: egytelefonon rámutatással vagy a telefon körbeadásával, többeszközön anonim. Az idő és a szerepkártyák a profilhoz igazodnak (ismerkedős szinten pl. „mondj egy valódi képességedet is"). Változat: kieséses körök, amíg egy túlélő marad. |
| Ragebait | → **Provokátor** | | Lásd 5.1 (ugyanezt az építőkockát használja). |
| Alibi | → **Alibi** | | Lásd 5.6. |

---

### 5.5 Család: **Rajzos** (D, és B a szerepekhez)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Monochrome 🆕 | **Gyorsfirka** | **📱** 📺 📱📱 | Összetett feladvány (pl. „egy pingvin, aki adóbevallást tölt ki"), **10 mp és korlátozott számú vonal** (pl. 5), a vonalszámláló a képernyőn fogy. A többiek hangosan tippelnek (egytelefonon a rajzot körbemutatod, vagy tükrözöd a TV-re), többeszközön be is írhatják. **Az egytelefonos változat helyi vásznon már az 1. fázisban mehet.** A vonal- és időkorlát **módosítóként** más rajzos játékokban is bekapcsolható (Activity, Firkapárbaj). |
| Drawful | **Firkapárbaj** | **📺+📱📱** | Fura feladványt rajzolsz, a többiek hamis címeket adnak, szavazás a valódira. |
| A Fake Artist Goes to New York | **Hamis művész** | **📱** **📺+📱📱** | Egytelefonon körbeadva mindenki egy vonalat húz ugyanarra a rajzra, a hamis művész nem tudja a szót. |
| Pictionary Air | **Légrajz** | **📺** + 📱 | Levegőbe rajzolás ujjal, a kamera kézkövetéssel rajzolja ki, élőben a TV-re. |
| *(plusz)* Telestrations-szerű | **Rajztelefon** | **📺+📱📱** | Mondat → rajz → mondat → rajz lánc, a végén animált visszajátszás és GIF. |
| *(plusz)* Activity | **Activity-mód** | **📱** 📺 | Rajz / mutogatás / körülírás csapatokban, időre. A rajzolás a telefon vásznán is mehet. |

---

### 5.6 Család: **Rejtett szerep / Imposztor** (B + N)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| The Chameleon | **Kakukktojás** | **📱** 📱📱 | Mindenki látja a titkos szót, kivéve a kakukktojást; egy-egy szó körben, majd szavazás. |
| Insider | **Beépített ember** | **📱** 📱📱 | Igen/nem kérdésekkel kitalálni a szót, közben titokban egy beépített terel. |
| *(plusz)* Spyfall-szerű | **Kém** | **📱** 📱📱 | Közös helyszín, szerepek, a kém nem tudja a helyszínt. |
| *(plusz)* Mafia / kacsintós gyilkos | **Gyilkosos** | **📱** 🃏 | Szerepkiosztás + narráció, utána offline. |
| Alibi 🆕 | **Alibi** | **📱** **📺+📱📱** | Az app sorsol egy esetet („tegnap este 8 és 11 között ellopták a…"), és kijelöl **két bűntársat**. **Felkészülés:** pár perc időzítővel, amíg összerakják a közös sztorit (a többiek addig mást csinálnak, pl. egy kör Pörgő). **Kihallgatás:** az app **előre generált részletkérdéseket** ad (Mit ittatok? Ki fizetett? Milyen színű volt az ajtó?). Egytelefonon az egyik gyanúsított kimegy, a másikat kikérdezik, az app rögzíti a „válasz elhangzott" jelzéseket, a végén a társaság kérdésenként jelöli, egyezett-e. **Többeszközön** mindkét gyanúsított a saját telefonjába írja a választ, és a TV **egymás mellé teszi** a két választ → drámai leleplezés. Eredmény: X eltérés felett lebuktak. Ismerkedős szinten a kérdések a valódi életükről is szólhatnak. |
| One Night Ultimate Werewolf | **Egy éjszaka** | **📺+📱📱** 📱 | Többeszközön nem kell lehunyni a szemet: az éjszakai akciók a saját telefonon történnek. Egytelefonon a telefon narrál. |
| Titkos Hitler / Avalon / **Szabotőrök** 🆕 | **Árulók** | **📺+📱📱** | Egy közös rejtett csapat motor két móddal: **Küldetés-mód** (ez a *Szabotőrök* és az Avalon mechanikája: a csapat kiválaszt pár embert egy küldetésre, a résztvevők **titokban** Sikerre vagy Szabotázsra szavaznak, egyetlen szabotázs elbuktatja a küldetést, utána gyanúsítgatás) és **Törvény-mód** (titkos lapok, elnök/kancellár). Saját, nem politikai téma. Titkos szavazás miatt **saját eszköz kell** (vegyes felállásban a hostén ülők körbeadással szavaznak, ez lassabb, de működik). |

---

### 5.7 Család: **Skála & asszociáció** (E)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Wavelength | **Frekvencia** | **📱** 📺 📱📱 | Két véglet, a jós titokban látja a célpontot, kulcsszót ad, a csapat tekeri a tárcsát. Ismerkedős: személyes végletek, jelenlévőkről. |
| Hues and Cues-szerű | **Árnyalat** | **📱** **📺** 📱📱 | Színrács, 1–2 szavas leírás, mindenki bejelöl. Színtévesztő-barát mód. |
| Just One | **Egyetlen szó** | **📱📱** 📱 | Kooperatív, az egyező segítő szavak automatikusan kiesnek (magyar szótövezés). Nyelvérzékeny. |

---

### 5.8 Család: **Zenés (lejátszás nélkül)** (A)
A **zenelejátszást igénylő játékok jegelve** vannak (Zenés óra / Power Hour, Kulcsszó-dal / Roxanne, Folytasd! / dalszöveg-befejezős, a Dúdold el! tátogós része) → [PARKOLO.md](PARKOLO.md).
Ami lejátszás nélkül is megy, marad:

| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Song Association | **Dalra fel!** | **📱** 📺 | Megjelenik egy szó, 10 mp alatt el kell énekelni egy dalrészletet, amiben szerepel. |
| Dúdolós sláger | **Dúdold el!** | **📱** 📺 | Privátban kapsz egy dalcímet (évtized/műfaj/nyelv szűrő), el kell dúdolni. (A tátogós változat jegelve.) |
| Emojiból film / dal / közmondás | **Emojirejtvény** | **📱** 📺 📱📱 | Kész rejtvénypakli (filmek, slágerek, közmondások), illetve többeszközön mindenki maga rak össze rejtvényt egy titkos címből. |

---

### 5.9 Család: **Kártyás ivós (közös virtuális pakli)** (H + M)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Kings Cup | **Királykupa** | **📱** 📺 | Lap húzása, a lap szabályának kiírása, **teljesen átírható kártya → szabály hozzárendelés** (3.4), aktív szerepek és szabályok nyilvántartása, a 4. király animáció. |
| Busz | **Busz** | **📱** 📺 | Tippkörök, piramis, buszozás; a telefon számolja, ki mennyit oszt ki vagy kap. |
| Horse Race | **Lóverseny** | **📺** 📱 📱📱 | Fogadás kortyokra a négy színre, **animált verseny a TV-n**, kommentátorhanggal. |
| 21 | **Huszonegy** | 🃏 📱 | Körben számolás; aki a 21-et mondja, iszik vagy pontot kap, és új szabályt hoz egy számra vagy az irányra. Az app: aktív szabályok listája, szabályötletek, „ki rontott" számláló. Szándékosan kicsi marad (8. fejezet). |

---

### 5.10 Család: **Kártyaasztal (titkos kezek)** (I)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Uno / Mau-Mau | **Makaó** | **📺+📱📱** 🃏 | A magyar Makaó magyar kártyával; francia és saját „színes" pakli is választható. Ivós kiegészítő szabályok. |
| Asshole / President | **Elnök** | **📺+📱📱** 🃏 | Rangsor kör végén, a rang következményekkel jár. |
| 31 🆕 | **Harmincegy** | **📺+📱📱** 🃏 | 3 lap, ász = 11, figurák = 10, számok névértéken; egyetlen színben minél magasabb pontszám (max. 31). Körben húzol és dobsz, „kopogás" után még mindenki kap egy kört, a legkisebb pontszámú életet veszít. **Viszonylag egyszerű szabályok**, ezért ez lehet az első digitális kártyaasztal-játék a Makaó mellett. Ivós: életvesztésnél korty. |
| The Mind | **Összhang** | **📺+📱📱** | Kooperatív, szó nélkül növekvő sorrendben. Egy eszközön nem lehet két játékos. |
| Römi / Kanaszta-light | **Römi & társai** | 🃏 | Csak kísérő mód: pontozó + szabálytár (házi szabályokkal). Fizikai kártyával jól működik, a digitális változat a [parkolóban](PARKOLO.md) van. |
| Bang! | **Párbaj** | 📺+📱📱 🃏 | Rejtett szerepes kártyacsata saját témával; a legkésőbbi fázis. Addig kísérő mód (szerepek + életerő). |

---

### 5.11 Család: **Tábla** (J)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| Drinkopoly | **Bulitábla** | **📺** 📱 📱📱 | Saját tábla, kocka, feladatmezők. **Egyes mezők az app többi mini-játékát indítják** (Bomba, Frekvencia, Poénpárbaj…), így ez lesz az egész app összefogó meta-játéka. Táblaszerkesztő saját mezőkkel. |

---

### 5.12 Család: **Ismerkedős & társasági** (B + C + L + K)
| Játék | Munkacím | Felállás | Átalakítás |
|---|---|---|---|
| *(plusz)* | **Ismerkedős bingó** | **📱📱** | 4×4-es rács („Találj valakit, aki már járt Ázsiában"), a megtalált személy a **saját telefonján hagyja jóvá**. A rács a profilkártyákból is generálható. |
| *(plusz)* | **Körforgó beszélgetés** | **📱** 📱📱 | Az app párokba rendez, beszélgetésindító kérdést ad, 3 perc után új párok. |
| *(plusz)* | **Ki ismer jobban?** | **📺+📱📱** | „Mit válaszolna Anna arra, hogy…?" Mindenki tippel, Anna elárulja. |
| *(plusz)* | **Bulikvíz** | **📺+📱📱** | Kahoot-szerű kvíz buzzerrel, társasági kérdésekkel vagy a játékosok saját kérdéseivel. |
| Photo Roulette | **Kié ez a kép?** | **📺+📱📱** | Véletlen képek a játékosok telefonjáról, ki kell találni, kié. Tulajdonosi vétó, nincs tárolás. |
| *(plusz)* | **Fotókihívás** | **📱📱** 📺 | „60 mp alatt lőj egy képet valamiről, ami kék és kerek" → szavazás. |
| *(plusz)* | **Sörpong / flip cup kísérő** | 📺 📱 🃏 | Csapatok, bajnoki ágrajz, eredménytábla a TV-n. |

---

## 6. Összesítő táblázat

Fázis = melyikben készül (13. fejezet). Méret: S/M/L/XL relatív munka **a közös motorok után**. ● = elsődleges/jól működik · ◐ = működik, de kompromisszumos. A 📺 és a 📱📱 oszlop kombinálható (📺+📱📱, vegyes).

| # | Eredeti | Munkacím | Család | 📱 | 📺 | 📱📱 | 🃏 | Fázis | Méret |
|---|---|---|---|:-:|:-:|:-:|:-:|:-:|:-:|
| 1 | Quiplash | Poénpárbaj | Írj és szavazz | ◐ | ● | ● | | 2 | M |
| 2 | Fibbage | Blöffölő | Írj és szavazz | | ● | ● | | 2 | M |
| 3 | Drawful | Firkapárbaj | Rajzos | | ● | ● | | 3 | M |
| 4 | Survive the Internet | Kontextus nélkül | Írj és szavazz | | ● | ● | | 3 | M |
| 5 | Bracketeering | Bajnokság | Írj és szavazz | | ● | ● | | 3 | M |
| 6 | Herd Mentality | Csordaszellem | Írj és szavazz | ◐ | ● | ● | | 2 | S |
| 7 | Just One | Egyetlen szó | Skála & asszoc. | ◐ | ● | ● | | 2 | M |
| 8 | Wavelength | Frekvencia | Skála & asszoc. | ● | ● | ◐ | | 1a | M |
| 9 | Red Flags | Vörös zászló | Írj és szavazz | | ● | ● | | 2 | M |
| 10 | Ki mondaná ezt? | Ki mondta? | Írj és szavazz | ◐ | ● | ● | | 1b (📱) / 2 | S |
| 11 | Alibi | Alibi | Rejtett szerep | ● | ● | ● | | 1b (📱) / 2 | M |
| 12 | Mentsd meg a bőröd! | Mentsd meg a bőröd! | Előadós | ● | ● | ● | | 1a | S |
| 13 | The Chameleon | Kakukktojás | Rejtett szerep | ● | ◐ | ● | | 1a | S |
| 14 | Insider | Beépített ember | Rejtett szerep | ● | | ● | | 1b | S |
| 15 | A Fake Artist… | Hamis művész | Rajzos | ● | ● | ● | | 1b (📱) / 3 | M |
| 16 | One Night Ult. Werewolf | Egy éjszaka | Rejtett szerep | ◐ | ● | ● | | 3 | L |
| 17 | Titkos Hitler / Avalon / Szabotőrök | Árulók | Rejtett szerep | | ● | ● | | 3 | L |
| 18 | Pictionary Air | Légrajz | Rajzos | ● | ● | | | 5 | L |
| 19 | Emojiból film/dal/közmondás | Emojirejtvény | Zenés | ● | ● | ◐ | | 1b | S |
| 20 | Monochrome | Gyorsfirka | Rajzos | ● | ● | ● | | 1b (📱) / 3 | S |
| 21 | Song Association | Dalra fel! | Zenés | ● | ● | | | 1b | S |
| 22 | Befejezed a dalszöveget? | Folytasd! | Zenés | | | | | 🅿️ jegelve | – |
| 23 | Dúdolós / Tátogós | Dúdold el! | Zenés | ● | ● | | | 1b (dúdolós) / 🅿️ (tátogós) | S |
| 24 | Bang! | Párbaj | Kártyaasztal | | ● | ● | ◐ | 5 | XL |
| 25 | Paranoia | Paranoia | Kérdés-pakli | ● | | | | 1a | S |
| 26 | Pass the Bomb | Bomba | Gyors & passzold | ● | | | | 1a | S |
| 27 | Ki nyomja meg előbb? | Gyorsabb kéz | Gyors & passzold | ● | ● | ● | | 1b (📱) / 2 | M |
| 28 | The Mind | Összhang | Kártyaasztal | | ● | ● | | 3 | M |
| 29 | Never Have I Ever | Én még soha | Kérdés-pakli | ● | ● | ● | | 1a | S |
| 30 | Ragebait | Provokátor | Kérdés-pakli | ● | ● | ● | | 1a | S |
| 31 | Kings Cup | Királykupa | Kártyás ivós | ● | ● | | | 1a | M |
| 32 | Busz | Busz | Kártyás ivós | ● | ● | | | 1b | M |
| 33 | 21 | Huszonegy | Kártyás ivós | ◐ | | | ● | 1b | S |
| 34 | 10/10, but… | Tízes, de… | Írj és szavazz | ● | ● | ● | | 2 | S |
| 35 | Árnyalat-kitalálós | Árnyalat | Skála & asszoc. | ● | ● | ● | | 2 | M |
| 36 | Asshole / President | Elnök | Kártyaasztal | | ● | ● | ● | 4 | L |
| 37 | Uno / Mau-Mau | Makaó | Kártyaasztal | | ● | ● | ● | 4 | L |
| 38a | Römi / Kanaszta | Römi & társai | Kártyaasztal | | | | ● | 4 (🃏) / 🅿️ digitális | S |
| 38b | 31 | Harmincegy | Kártyaasztal | | ● | ● | ● | 4 | M |
| 39 | Cards Against Humanity | Fekete humor | Írj és szavazz | | ● | ● | | 2 | M |
| 40 | Roxanne | Kulcsszó-dal | Zenés | | | | | 🅿️ jegelve | – |
| 41 | Power Hour | Zenés óra | Zenés | | | | | 🅿️ jegelve | – |
| 42 | Horse Race | Lóverseny | Kártyás ivós | ● | ● | ● | | 1b | M |
| 43 | Most Likely To | Ki a legvalószínűbb? | Kérdés-pakli | ● | ● | ● | | 1a | S |
| 44 | Categories | Kategóriák | Gyors & passzold | ● | | | | 1a | S |
| 45 | Photo Roulette | Kié ez a kép? | Ismerkedős | | ● | ● | | 5 | M |
| 46 | 5 sec | 5 másodperc | Gyors & passzold | ● | ● | | | 1a | S |
| 47 | Drinkopoly | Bulitábla | Tábla | ● | ● | ◐ | | 4 | L |
| 48 | Drink it | Pörgő | Kérdés-pakli | ● | ● | | | 1a | M |
| **Plusz ötletek** | | | | | | | | | |
| 49 | Truth or Dare | Felelsz vagy mersz | Kérdés-pakli | ● | ● | | | 1a | S |
| 50 | Would You Rather | Ezt vagy azt? | Kérdés-pakli | ● | ● | ● | | 1b (📱) / 2 | S |
| 51 | Heads Up-szerű | Homlokra! | Gyors & passzold | ● | | | | 1a | M |
| 52 | – | Ismerkedős bingó | Ismerkedős | | ◐ | ● | | 2 | M |
| 53 | Speed-friending | Körforgó beszélgetés | Ismerkedős | ● | ● | ● | | 1b | S |
| 54 | Newlywed-szerű | Ki ismer jobban? | Ismerkedős | ◐ | ● | ● | | 2 | S |
| 55 | Two Truths and a Lie | Két igaz, egy kamu | Írj és szavazz | ● | ● | ● | | 1b (📱) / 2 | S |
| 56 | Scattergories / Ország-város | Ország-város | Írj és szavazz | | ● | ● | | 2 | M |
| 57 | Activity | Activity-mód | Rajzos | ● | ● | | | 1b | M |
| 58 | Telestrations-szerű | Rajztelefon | Rajzos | | ● | ● | | 3 | M |
| 59 | Spyfall-szerű | Kém | Rejtett szerep | ● | | ● | | 1b | S |
| 60 | Mafia / kacsintós gyilkos | Gyilkosos | Rejtett szerep | ● | | | ● | 1b | S |
| 61 | Kahoot-szerű | Bulikvíz | Ismerkedős | | ● | ● | | 2 | M |
| 62 | – | Fotókihívás | Ismerkedős | | ● | ● | | 5 | S |
| 63 | – | Sörpong / flip cup kísérő | Ismerkedős | ● | ● | | ● | 3 | S |

---

## 7. A tisztázott játékok

| Játék | Hova került | Megjegyzés |
|---|---|---|
| Mentsd meg a bőröd! | Új **Előadós** család (5.4), új N építőkocka | Egytelefonon is megy, ezért 1a fázis |
| Monochrome | **Gyorsfirka** a Rajzos családban (5.5) | A vonal- és időkorlát módosítóként más rajzos játékokban is használható |
| Drink it | **Pörgő** a Kérdés-pakli családban (5.1) | A család „alapjárata", névbe illesztéssel és több körön át tartó szabályokkal |
| Ragebait | **Provokátor** (5.1), N építőkocka | Megosztó, de nem sértő tartalom |
| Ki mondaná ezt? | **Ki mondta?** (5.3) | Anonim beírás + tippelés; egytelefonon takart beírással |
| Alibi | **Alibi** (5.6) | Egytelefonon kérdéslista + egyezésjelölés, többeszközön a válaszok egymás mellett a TV-n |
| 21 | **Huszonegy** (5.9) | A számolós játék, kísérő módban (8. fejezet) |
| 31 | **Harmincegy** (5.10) | Egyszerű szabályok, ezért korai kártyaasztal-jelölt |
| Categories | **Kategóriák** (5.2) | A szóbeli, körbe mondós változat; az írós változat az **Ország-város** |
| Szabotőrök | Az **Árulók** küldetés-módja (5.6) | Ugyanaz a mechanika, mint az Avalon küldetései |

---

## 8. Ahol a telefon szinte felesleges (eldöntve)

| Játék | Döntés | Ami kimaradt → [PARKOLO.md](PARKOLO.md) |
|---|---|---|
| **Roxanne** | Nem önálló játék. Ha a Zenés óra visszakerül a parkolóból, annak egyik eseménye lesz. | Az egész (zenelejátszás kell hozzá) |
| **21 (Huszonegy)** | Kis kísérő változat: aktív szabályok listája, szabályötletek, „ki rontott" számláló (1b fázis). | – |
| **Römi / Kanaszta** | Csak pontozó + szabálytár (4. fázis). | A digitális kártyajáték-változat |
| **Gyilkosos** | Marad szerepkiosztóként + narrációval (1b fázis); ugyanazt az építőkockát használja, mint a Kakukktojás. | – |

---

## 9. App-szintű funkciók (a plusz ötletekből)

Ezek nem önálló játékok, hanem az egész appot átfogó funkciók:

| Funkció | Leírás | Fázis |
|---|---|---|
| **Buli-mix** | „Nem tudjuk, mit játsszunk" gomb: a játékosszám, az eszközök és a profil alapján összerak egy 45 perces menetet, összesített pontozással | 1b (egyszerű) / 2 |
| **Este végi díjátadó** | Automatikus statisztikák és díjak („Az este legnagyobb blöffölője"), **megosztható kép** sztori formátumban | 1b (alap) / 2 |
| **Szabálykártyák (káosz réteg)** | Globális módosítók bármelyik játék fölé, sajátok is írhatók | 1b |
| **Házi szabályok** | 3.4 | 0 (motor) / 1a (Királykupa) / folyamatosan |
| **Saját pakli-szerkesztő** | Saját kérdések, belső poénok, QR-kóddal megosztható paklik | 4 |
| **Bulitábla meta-játék** | 5.11 | 4 |
| **Opcionális AI-tartalom** | A profilkártyákból személyre szabott kérdések (pl. Claude API, szerveren keresztül), opt-in | 5 |

---

## 10. Technológia és architektúra

### 10.1 Döntés: Kotlin Multiplatform ✅ (elfogadva)

| Szempont | **Kotlin Multiplatform + Compose MP** | Flutter | React Native / Expo | Csak natív Android |
|---|---|---|---|---|
| Android minőség | ⭐⭐⭐ natív Jetpack Compose | ⭐⭐ | ⭐⭐ | ⭐⭐⭐ |
| Ugyanaz a kód a szerveren | ⭐⭐⭐ Kotlin mindenhol (Ktor) | ⭐ | ⭐⭐⭐ | ⭐⭐ |
| Webes csatlakozó + TV | ⭐⭐ Compose for Web (Wasm) | ⭐⭐ | ⭐⭐⭐ | ⭐ |
| LAN mód (szerver a telefonon) | ⭐⭐⭐ | ⭐ | ⭐ | ⭐⭐ |
| Önéletrajz-érték Android pozícióra | ⭐⭐⭐ | ⭐⭐ | ⭐⭐ | ⭐⭐ |
| iOS később | ✅ | ✅ | ✅ | ❌ |

**Fő érv:** a játékszabályokat egyszer írjuk meg, és ugyanaz a kód fut a telefonon offline, a szerveren, a host telefonján LAN módban és a böngészőben.

**Tartalék a webre:** ha a Compose for Web a 2. fázis elején készülő PoC-ban nem elég jó (sebesség, régi TV-böngészők, letöltési méret), a webes kliens Kotlin/JS-ben vagy egy könnyű TypeScript kliensben készül, a protokolltípusok a Kotlin kódból generálódnak. A motor ettől nem változik.

### 10.2 Stack
| Terület | Választás | Megjegyzés |
|---|---|---|
| Nyelv | **Kotlin 2.x** (K2) | |
| UI | **Compose Multiplatform** + Jetpack Compose, **Material 3 Expressive** egyedi témával | |
| Architektúra | Egyirányú adatfolyam (UDF/MVI), **tiszta játékmotor (reducer)** | Determinisztikus, visszajátszható |
| Aszinkronitás | kotlinx.coroutines + Flow | |
| Szerializáció | kotlinx.serialization | Sealed class üzenetek |
| DI | Koin | |
| Navigáció | Compose Navigation (KMP) | |
| Helyi adat | **Room (KMP)** társaságok, házi szabályok, statisztikák; **DataStore** beállítások | |
| Többnyelvűség | Compose Multiplatform resources (UI), kétnyelvű tartalommodell, **ML Kit on-device fordítás** (opcionális) | 3.5 |
| Hálózat | **Ktor client** (WebSocket) | |
| Szerver | **Ktor server** (JVM), WebSocket | Memóriában tartott szobák |
| Hosting | **Render** (frankfurti régió, ingyenes csomag), Dockerből; a konténer máshova is vihető | 0 Ft, de tétlenség után elalszik |
| Opcionális backend | **Supabase**: tartalomfrissítés app-kiadás nélkül, megosztott paklik/szabálykészletek | Az MVP-hez nem kell |
| Kamera / AR | CameraX + **MediaPipe Hand Landmarker** | Légrajz |
| Hang | SoundPool (effektek), később Media3 | |
| Animáció | Compose animációk + **Rive** | Lóverseny, tárcsa, bomba |
| Hibakövetés | Firebase Crashlytics (vagy Sentry) | |
| Analitika | Csak opt-in, EU-s, adatvédelem-barát | GDPR |
| Build | Gradle version catalog, convention pluginek, Kotlin DSL | |
| Minőség | detekt, ktlint, Android Lint | |
| Teljesítmény | Baseline Profiles, R8, Macrobenchmark | |
| Android | **minSdk 26** ✅, targetSdk a legfrissebb, edge-to-edge, prediktív vissza-gesztus | |

### 10.3 Architektúra áttekintés

```
                      ┌───────────────────────────────┐
                      │        :core:engine           │  ← tiszta Kotlin, platformfüggetlen
                      │  játékszabályok (reducerek),  │     (játékonként egy modul a
                      │  nézetek szerepenként, RNG,   │      :games:* alatt)
                      │  RuleSchema (házi szabályok)  │
                      └──────────────┬────────────────┘
          ┌──────────────────────────┼──────────────────────────┐
          │                          │                          │
┌─────────▼─────────┐     ┌──────────▼──────────┐    ┌──────────▼──────────┐
│  LocalGameHost    │     │   Ktor szerver      │    │  Ktor szerver a     │
│  (egy telefon,    │     │   (felhő, szobák,   │    │  host telefonján    │
│   offline)        │     │   WebSocket)        │    │  (LAN mód)          │
└─────────┬─────────┘     └──────────┬──────────┘    └──────────┬──────────┘
          │                          │  WebSocket protokoll     │
          │              ┌───────────┼──────────────┬───────────┘
          │              │           │              │
   ┌──────▼──────┐ ┌─────▼─────┐ ┌───▼────────┐ ┌───▼──────────┐
   │ Android app │ │ Android   │ │ Webes      │ │ TV-nézet     │
   │ (host UI)   │ │ app       │ │ csatlakozó │ │ (böngésző /  │
   │             │ │ (vendég)  │ │ (böngésző) │ │  Cast)       │
   └─────────────┘ └───────────┘ └────────────┘ └──────────────┘
          ↑ mind ugyanazokat a Compose képernyőket használja (:ui:*)
```

**Kulcsgondolatok:**
- A UI nem tudja, hogy a játék helyben fut vagy szerveren: egy `GameSession` interfészt lát (állapot-Flow + `send(action)`), amelynek van `LocalGameSession` és `RemoteGameSession` implementációja.
- A **felállás** (2.1) egy külön réteg, a `SeatingPlan`: mely játékosok melyik eszközön ülnek, és melyik kijelző közös. Ebből számolódik, hogy egy adott eszköz mikor mutat közös nézetet, mikor privátot, és mikor kell körbeadós képernyő. **A játékoknak erről nem kell tudniuk.**

### 10.4 Modulstruktúra (monorepo)

```
party-games/
├── build-logic/                 # Gradle convention pluginek
├── core/
│   ├── engine/                  # GameDefinition, reducer-futtató, RNG, időzítők, RuleSchema
│   ├── model/                   # Player, Device, SeatingPlan, Room, Consequence, PartyProfile, Locale…
│   ├── protocol/                # hálózati üzenetek, verziózás
│   ├── content/                 # kétnyelvű tartalommodell, pakli-betöltés, címkeszűrés
│   ├── text/                    # nyelvi segédek: hu toldalékolás, szótövezés, ékezet-normalizálás; en sablonok
│   └── testing/                 # bot-játékosok, visszajátszás, property-tesztelés
├── blocks/                      # építőkockák A–N
├── games/                       # minden játék egy kis modul
├── ui/
│   ├── designsystem/
│   ├── common/                  # körbeadós képernyő, lobby, szavazás, időzítő, házi szabály szerkesztő
│   └── tv/
├── apps/
│   ├── android/
│   ├── web/
│   └── server/
├── content/                     # kártyák YAML-ben (hu + en)
├── docs/
│   ├── adr/
│   └── games/
└── .github/workflows/
```

### 10.5 A játékmotor (vázlat)

```kotlin
interface GameDefinition<S : Any, A : Any, R : Any> {
    val meta: GameMeta                       // id, nevek (hu/en), játékosszám, felállások, címkék,
                                             // nyelvérzékeny-e, kell-e egyidejű titkos akció
    val rules: RuleSchema<R>                 // házi szabályok sémája + alapértelmezett értékek
    fun setup(ctx: SetupContext, rules: R): S
    fun reduce(state: S, action: A, ctx: ReduceContext): Transition<S>
    fun publicView(state: S): PublicView                       // közös képernyő
    fun playerView(state: S, player: PlayerId): PlayerView     // egy játékos privát nézete
}

data class Transition<S>(
    val state: S,
    val effects: List<Effect> = emptyList()  // Consequence, StartTimer, PlaySound, Haptic, Narrate…
)
```

- A nézetek **nyelvfüggetlen kulcsokat és tartalomazonosítókat** adnak vissza, a szöveget a UI rendereli a nézőjátékos nyelvén. Ezért működik a vegyes nyelvű játék.
- **Tiszta függvények**, seedelt véletlen → egységtesztelhető, visszajátszható.
- **Titkok nem szivárognak:** automatikus teszt minden játékra.
- **Bot-játékosok** minden játékhoz: tesztelés, terhelés, egyedüli kipróbálás.

### 10.6 Hálózat és protokoll
- WebSocket, JSON, sealed class üzenetek, `protocolVersion`.
- Szoba: 4 betűs kód (csúnya szavak kiszűrve), QR-link. Memóriában él, 2 óra inaktivitás után törlődik.
- Minden változás után a szoba teljes állapota megy ki (a megvalósításban egyszerűbb az eredeti inkrementális tervnél: a visszatérő eszköznek nem kell pótolnia semmit).
- **Eszköz és játékos szétválasztva:** egy kapcsolat (eszköz) több helyi játékost is képviselhet (vegyes felállás).
- Újracsatlakozás session tokennel; idempotens akciók; órajel-szinkron; rate limiting és szerveroldali validálás.

### 10.7 TV / kivetítés
1. **MVP:** böngésző a `/tv` oldalon, QR-párosítás.
2. Képernyőtükrözés egytelefonos módban.
3. Később Google Cast Web Receiver, opcionálisan Android TV app.

⚠️ A régi okos-TV böngészők nem biztos, hogy futtatják a WebAssembly GC-t → ezt a 2. fázis PoC-ja dönti el (JS-tartalék).

### 10.8 LAN mód (5. fázis)
Beágyazott Ktor szerver Androidon (foreground service), a webes kliens az APK-ban, QR-kód a helyi IP-vel, hotspoton is működik.

### 10.9 Tartalom-pipeline
- Kártyák **kétnyelvű YAML-ben**:
  ```yaml
  - id: nhie-0042
    text:
      hu: "Én még soha nem aludtam el moziban."
      en: "Never have I ever fallen asleep in a cinema."
    tags: [kínos, könnyed]
    spice: 0
    intimacy: 1
  ```
- Névbe illesztett kártyák sablonnal: `"{player1:dat} és {player2} cseréljetek helyet"` → a `:core:text` a magyar toldalékot (`dat` = részeshatározó: *Annának*) a névhez igazítja.
- **CI validáció:** séma, duplikátumok, mindkét nyelv megléte, hossz (TV-n kiférjen), helyesírás.
- Build közben JSON-ná alakítva bekerül az appba (offline).
- Később: távoli tartalomfrissítés app-kiadás nélkül.
- **Tartalom = annyi munka, mint a kód**, most ráadásul két nyelven: AI-vázlat + kézi átnézés. Az angol nem szó szerinti fordítás, hanem lokalizáció (a poénoknak angolul is működniük kell).
- **Repó:** a kód és a tartalom is nyilvános GitHubon ✅ (2026-12-14: nem lesz privát tartalom-repó). A társaság saját, nem nyilvános lapjai az app „Saját paklik” részébe kerülnek. Ötletgyűjtés: [PAKLIK.md](PAKLIK.md).

### 10.10 Adatok és adatvédelem
Nincs kötelező fiók. Társaságok, házi szabályok, statisztikák helyben (Room). A szerveren a szobaadatok csak memóriában vannak. Fotók és rajzok csak a játék idejére.

### 10.11 Tesztelés és minőség
| Szint | Eszköz | Mit fed le |
|---|---|---|
| Motor egységtesztek | kotlin.test, **Kotest property testing** | Szabályok, szélsőséges esetek, titok-szivárgás, visszajátszás, **házi szabályok minden kombinációja** |
| Flow-tesztek | Turbine | Állapotfolyamok |
| UI tesztek | Compose UI test | Interakciók |
| Screenshot tesztek | Roborazzi | Világos/sötét téma, nagy betű, **magyar és angol** (a hosszabb magyar szavak kilógását is elkapja) |
| E2E | Maestro | Teljes játékmenet emulátoron |
| Szerver | Ktor testApplication + botok | Szobák, újracsatlakozás, vegyes felállás, terhelés |
| Teljesítmény | Macrobenchmark + Baseline Profiles | Indulási idő, animációk |

### 10.12 CI/CD és kiadás
- **GitHub Actions:** minden PR-nél build, lint, tesztek, tartalomvalidáció, screenshot-diff.
- Minden `main`-re merge-nél **aláírt teszt-APK** készül, ami automatikusan kimegy a tesztelőknek (10.14).
- Szerver: Docker image → staging automatikusan, éles kézi jóváhagyással.
- Ha lesz Play-fiók: belső teszt sáv → zárt béta → éles, automatikus feltöltéssel (Gradle Play Publisher).

### 10.13 Fejlesztői környezet ⚠️
A jelenlegi mappa **OneDrive-ban** van, és az útvonalban **emoji (🔒)** és ékezet is szerepel. Ez az Android/Gradle buildnek rossz: az Android Gradle Plugin Windows-on gondot okoz nem ASCII karakteres útvonallal, a OneDrive pedig a több ezer build-fájlt próbálja szinkronizálni.
**Döntés:** a kód git-repóban, `%USERPROFILE%\party-games` alatt lesz (a GitHub a mentés). A tervdokumentumok maradnak itt, és a repó `docs/` mappájába is bekerülnek.

Szükséges eszközök: JDK 21, Android SDK, Git, GitHub-fiók; a szerverhez később Docker. **Android Studio nem kell** (döntés, 2026-12-10).

### 10.14 Helyi build és tesztelés Play-fiók nélkül 🆕
Az **Expo** a React Native világ eszköze; natív Kotlin appnál nincs rá szükség, mert az Android eleve engedi a közvetlen telepítést. A lehetőségek:

| Mire | Hogyan | Megjegyzés |
|---|---|---|
| **Saját telefon, fejlesztés közben** | `phone.cmd` → **USB- vagy wifis hibakeresés**; lefordítja, feltelepíti és elindítja. Kódváltozásnál újrafuttatod. | Egyszer be kell kapcsolni a telefonon a Fejlesztői beállításokat. Ez a leggyorsabb kör. |
| **UI gyors iterálása** | Később: asztali/webes előnézet (Compose Multiplatform) | A képernyő telefon nélkül is látszik |
| **Barátok telefonja (béta)** | **Firebase App Distribution**: ingyenes, e-mailes meghívó, a tesztelők appban kapják a frissítést | A Play-fiók előtti hivatalos „béta csatorna", nincs díja |
| **Alternatíva** | **GitHub Releases**: a CI minden kiadásnál feltölti az APK-t, a barátok letöltik (vagy az Obtainium app automatikusan frissíti) | A telefonon engedélyezni kell az „ismeretlen forrásból telepítést" |
| **Többeszközös próba** | A szerver a laptopodon fut, a telefonok ugyanazon a wifin csatlakoznak, böngészőből is | Fejlesztéshez nem kell felhő |
| **Emulátor** | Android Studio emulátor, akár több példányban egyszerre (multiplayer teszt egyedül) | |

Amikor lesz Play-fiókod: egyszeri regisztrációs díj; magánszemélyként új fióknál a nyilvános kiadás előtt jelenleg **zárt teszt kötelező** (meghatározott ideig, meghatározott számú tesztelővel; a pontos feltételeket kiadás előtt megnézzük, mert időnként változnak). Erre a Firebase-es bétatesztelők később jól jönnek.

---

## 11. UX és design

### Fő képernyők
1. **Kezdőlap: „Mit játsszunk?"** – szűrők: játékosszám, felállás (csak egy telefon / van TV / mindenkinek van telefonja), hangulat, idő, nyelv.
2. **Buli indítása** – társaság, buli-profil, nyelv(ek), opcionális profilkártyák.
3. **Játék részletei** – 3 mondatos szabály + animált bemutató, **házi szabályok** (mentett készletek), változatok.
4. **Lobby** – QR-kód, szobakód, csatlakozott játékosok eszközönként (ki van saját telefonon, ki a hostén), nyelvjelzővel.
5. **Játék közben** – egységes felső sáv: szünet, szabályok, aktív házi szabályok, passz, kortynapló.
6. **Összefoglaló** – pontok, díjak, megosztható kártya.
7. **Pakli- és szabályszerkesztő**, **Beállítások**.

### Vizuális irány
Sötét alap + neon akcentusok, családonként saját akcentusszín, játékos tipográfia, animáció + hang + rezgés minden fontos eseménynél. A design system a 0. fázisban készül el.

### Használhatóság bulin
A képernyő nem alszik el, egykezes használat, a körbeadós felfedés **nyomva tartással** (véletlen koppintás ellen), TalkBack, betűméret-skálázás, színtévesztő mód, a hangos játékoknál vizuális jelzés is, fekvő/álló mód és tablet-elrendezés. **A magyar szövegek hosszabbak**, ezért minden elrendezést mindkét nyelven tesztelünk.

---

## 12. Felelős ivás, jog, adatvédelem, Play Store

### Felelős ivás
18+ megerősítés az ivós tartalomhoz; teljes értékű alkoholmentes mód; kortynapló finom figyelmeztetésekkel; vizes körök; „Ma estére elég" gomb; nincs kényszer.

### Tartalom
A Provokátor és a Fekete humor csipkelődős, de **nem célozhat csoportokat** (származás, vallás, szexuális irányultság stb.). Ez etikai és Play-szabályzati kérdés is, a tartalomírási irányelvekbe bekerül.

### Szellemi tulajdon
- A mechanikák általában nem védettek, **a nevek, a grafika és a szövegek viszont igen**. Saját nevek, nem használjuk a Quiplash, Fibbage, Wavelength, Uno, Pictionary, Bang!, Secret Hitler, The Mind, Drink it stb. neveket.
- A Cards Against Humanity és a Secret Hitler anyagai CC BY-NC-SA licencűek → saját tartalom.
- Dalszöveget és hangfelvételt nem építünk be (a zenelejátszós játékok jegelve, lásd [PARKOLO.md](PARKOLO.md)).
- A végleges app- és játékneveket kiadás előtt érdemes megnézni az EUIPO védjegyadatbázisában.

### Adatvédelem (GDPR)
Fiók nélkül használható, minimális adatgyűjtés, opt-in analitika, adatvédelmi nyilatkozat, a Play adatbiztonsági űrlapja. A fotós játékban tulajdonosi vétó, nincs tárolás.

### Üzleti modell: ingyenes ✅
Nincs hirdetés és nincs alkalmazáson belüli vásárlás. A várható költségek kicsik: Play-regisztráció (egyszeri), domain (évente), szerver (havi pár dollár). Később esetleg egy „Támogasd a fejlesztést" link.

### Google Play (ha lesz fiók)
IARC-besorolás (várhatóan felnőtt/18+), a tartalmi szabályzat átnézése kiadás előtt. Fotóengedélyhez a rendszer fotóválasztója az alapértelmezés. Nyilvánosan megosztható saját paklikhoz jelentés/moderálás kell.

---

## 13. Ütemterv (fázisok)

A sorrend és a „kész" definíciója a fontos; minden fázis végén kipróbálható app van. A nyelvi támogatás (hu + en) **a 0. fázistól** be van építve, így később nem kell átírni semmit.

### 0. fázis – Alapok
- Fejlesztői környezet (Android Studio, Git, GitHub), repó `%USERPROFILE%\party-games` alatt.
- Gradle-szerkezet, convention pluginek, CI (build + lint + teszt), automatikus teszt-APK.
- Design system v1.
- `:core:engine` (+ `RuleSchema`, `SeatingPlan`), `LocalGameSession`, egy próbajáték végig tesztelve.
- Kétnyelvű tartalom-pipeline, `:core:text` (magyar toldalékolás).
- Játékoskezelés (nyelvvel), buli-profil, következmény-motor, kortynapló.
- ADR-ek.
**Kész, ha:** egy pakli-játék végigjátszható a saját telefonodon magyarul és angolul, és a CI zöld.

### 1a. fázis – Egytelefonos alapcsomag (ezzel már lehet bulizni)
- **Kérdés-pakli:** Pörgő, Én még soha, Ki a legvalószínűbb?, Paranoia, Felelsz vagy mersz, Provokátor
- **Gyors:** Bomba, 5 másodperc, Kategóriák, Homlokra!
- **Szerep:** Kakukktojás
- **Előadós:** Mentsd meg a bőröd!
- **Skála:** Frekvencia
- **Kártyás:** Királykupa (**házi szabályokkal**)
- Szerkeszthető házi szabályok UI (sémából generálva)
- **Béta a barátoknak** Firebase App Distributionnel
**Kész, ha:** egy valódi bulin 2 órán át csak ezt használjátok, és működik. 🙂

### 1b. fázis – Egytelefonos bővítés
- **Szerep:** Beépített ember, Kém, Gyilkosos, Alibi (egytelefonos)
- **Rajz (helyi vászon):** Gyorsfirka, Activity-mód, Hamis művész (körbeadós)
- **Írós (körbeadós, takart beírással):** Ki mondta?, Két igaz egy kamu, Ezt vagy azt?
- **Zenés (lejátszás nélkül):** Dalra fel!, Dúdold el!, Emojirejtvény
- **Kártyás:** Busz, Lóverseny, Huszonegy (kísérő)
- **Gyors:** Gyorsabb kéz (osztott képernyő)
- **Ismerkedős:** Körforgó beszélgetés
- **App-szint:** Szabálykártyák, Buli-mix (egyszerű), Díjátadó (alap), kétnyelvű közös képernyő

### 2. fázis – Többeszközös + TV + vegyes felállás
- Ktor szerver, szobák, eszköz–játékos leképezés, újracsatlakozás, órajel-szinkron, felhős telepítés.
- **Webes kliens PoC** → döntés → csatlakozó + TV-nézet. Csatlakozás appból is.
- **Játékosonkénti nyelv** élesben, több eszközön.
- Játékok: Poénpárbaj, Fekete humor, Blöffölő (+ személyes), Csordaszellem, Egyetlen szó, Vörös zászló, Tízes de…, Árnyalat, Ismerkedős bingó, Ki ismer jobban?, Ország-város, Bulikvíz.
- Az 1. fázis játékainak többeszközös/TV változatai (anonim szavazás, Alibi egymás melletti válaszokkal, Lóverseny-fogadás saját telefonon, Gyorsabb kéz hálózati buzzerrel).
- **v1.0** (ha addigra van Play-fiók, nyilvános kiadás; ha nincs, nyilvános APK GitHubon).

### 3. fázis – Valós idejű rajz és rejtett szerepek
Három részben: **3a** ✅ rajzos játékok (vászon-szinkron, visszajátszás, GIF) · **3b** ✅ rejtett szerepek (Egy éjszaka, Árulók) · **3c** ✅ Összhang, Kontextus nélkül, Bajnokság, Sörpong/flip cup és a parkoló 3-as tételei, köztük a távoli paklifrissítés (Supabase/CDN helyett a saját szerverről).
- Valós idejű vászon-szinkron, visszajátszás, GIF-export.
- Firkapárbaj, Hamis művész és Gyorsfirka többeszközös változata, Rajztelefon.
- Egy éjszaka, Árulók (küldetés-mód = Szabotőrök/Avalon, törvény-mód), Összhang, Kontextus nélkül, Bajnokság, Sörpong/flip cup kísérő.

### 4. fázis – Kártyaasztal és tábla
Három részben: **4a** ✅ kártyaasztal titkos kezekkel (Harmincegy, Makaó, Elnök) · **4b** ✅ kísérő mód fizikai lapokhoz (pontozó + szabálytár, Römi/Kanaszta) és Bulitábla táblaszerkesztővel · **4c** ✅ saját paklik szerkesztője és mentett házi szabálykészletek (Bulitáblán: mentett táblák), QR-kóddal vagy szöveges kóddal átadva; a saját lapok online szobában is előjönnek.
- Kártyaasztal-motor (titkos kezek, magyar + francia kártya).
- Harmincegy, Makaó, Elnök, Römi kísérő mód.
- Bulitábla (meta-játék, táblaszerkesztő).
- Pakli-szerkesztő + QR-os megosztás (paklik és házi szabálykészletek).

### 5. fázis – Szenzorok, média, extrák
Négy részben: **5a** ✅ LAN mód (a host telefonja a szerver) · **5b** ✅ Kié ez a kép?, Fotókihívás · **5c** ✅ Légrajz · **5d** ✅ fordítás gomb (Androidon, ML Kit; a telepítő kb. 33 MB lett). A Chromecast, az iOS és az AI-tartalom külső fiókot, Macet vagy API-kulcsot kér (PARKOLO).
- Légrajz (CameraX + MediaPipe), Kié ez a kép?, Fotókihívás.
- LAN mód, Chromecast receiver.
- Fordítás gomb a játékosok által írt szövegekhez.
- ✅ Párbaj digitális változat és kísérő mód ([szabályok](PARBAJ.md)). iOS, opcionális AI-tartalom: parkolóban.
- Visszatérés a [PARKOLO.md](PARKOLO.md) tételeire.
  - ✅ Egytelefonos játékok a böngészőben (iPhone-on is): a webes kliens a teljes appot futtatja, telepíthető, és az első betöltés után internet nélkül is indul.
  - ✅ Makaó és Elnök: választható házi szabályok (azonos lapok egyszerre, hetes elhárítása, Makaó elkapása, forradalom, nyolcas-stop).
- **6. fázis** (a parkolólista tételeiből):
  - ✅ 6a, látvány: a Bulitábla rajzolt, kígyózó pályája lépkedő bábukkal és dobókocka-animációval; bedobott lapok, rajzolt figurák a bubin, dámán, királyon.
  - ✅ 6b, kényelem: saját lapok külön magyar és angol szöveggel, pakli és szabálykészlet megosztása linkkel.
  - ✅ 6c, hálózat: a fotók eszközönként egyszer mennek át a szerverről.
- **7. fázis** (a parkolólista tételeiből):
  - ✅ 7a, böngésző felzárkóztatása: Homlokra! döntéssel, emoji-betűkészlet mentése (a felolvasás már ment).
  - ✅ 7b, kényelem: minden játék paklija szerkeszthető.
  - ✅ 7c, tartalom: nagyobb paklik (kb. 1900 lap).

**8. fázis** (a parkolóból összeállítva)
  - ✅ 8a: Vadász és Szabadkőművesek az Egy éjszakában, Látó és orgyilkos az Árulók küldetés módjában.
  - ✅ 8b: a Bulitábla öt új mini-játéka (Poénpárbaj, Bomba, Firkapárbaj, Gyorsfirka, Hamis művész); a Bomba több telefonon is játszható.

**9. fázis, csiszolások** (a parkolóból)
  - ✅ 9a: ketyegés és rezgés a többtelefonos Bombában.
  - ✅ 9b: a megosztó link közvetlenül az Android-appban nyíljon meg.
  - ✅ 9c: az emojik a böngészőben az első látogatáskor se legyenek üres négyzetek.

**10. fázis, kipróbálás**
  - ✅ 10a: az új funkciók egy része böngészőben végigjátszva; javítva, hogy a Bulitáblán mini-játék közben nem működött a „Játék vége”.
  - ✅ 10b: TV-nézet kipróbálva; javítva, hogy a TV várójában nem látszottak a játékosok nevei (a QR-kód kitöltötte a képernyőt).
  - ✅ 10c: „Vissza a szobába” gomb: a készülék megjegyzi a helyét, újratöltés vagy bezárás után egy érintéssel visszalép.

**12. fázis, TV nagy társasággal**
  - ✅ Ami a TV-n nem fér ki, az összemegy ahelyett, hogy levágódna; az állás kisebb betűs, a beküldött válaszok egymás mellett állnak.

**13. fázis, a még nem látott képernyők**
  - ✅ A Vadász lövése, az orgyilkos célzása, valamint a Poénpárbaj, a Firkapárbaj és a Hamis művész a Bulitábláról böngészőben végignézve. Javítva: az eredmény külön mondja, kit vitt magával a Vadász; az Árulókban a győztes oldal van kiemelve; a játék alatti gombok egy sorba kerültek, hogy a rajzlap elférjen a telefonon.

**14. fázis, nagy betűméret**
  - ✅ Kis telefonon, kétszeres betűmérettel minden egytelefonos játék kezdő és következő képernyője képként ellenőrizve (teszt készíti, a CI-ben is fut). A nem látszó rész görgethető. Javítva: a Frekvencia skálájának feliratai nem törnek szó közben; a Gyorsabb kéz gombján a hosszú név egy sorban marad.

**15. fázis, nagy betűméret a több telefonos módban**

- ✅ Mind az 52 online játék képernyője lefényképezve 2× betűvel, 360×740-es kijelzőn: a tesztben valódi szerver fut, egy telefon tartja mind az öt játékost (`OnlineLargeFontScreenshotTest`, minden játék elindulását ellenőrzi)
- ✅ Hosszú szó nem törik ketté a kártyán és a gombon: inkább kisebb lesz a betű (`WholeWords`)
- ✅ A többsoros válaszgombok kevésbé kerekek, a sarkuk nem vágja le a betűket
- ✅ A rögzített méretű rajzelemekben (kártyalap, bingómező, színtábla) a betű nem nő meg, így nem csúszik egymásra

**16. fázis, végponttól végpontig tesztek a kiadási változaton**

- ✅ A Maestro a kicsinyített (R8) APK-t próbálja ki emulátoron, azt a fajtát, amit a felhasználó letölt (`-PemulatorTest`)
- ✅ Egy teljes egytelefonos játék az eredménytábláig (`.maestro/full-game.yaml`)
- ✅ A telefon mint szerver: szoba, két játékos, egy lejátszott kör a saját hálózatán, és a böngészős kliens kiszolgálása (`.maestro/host.yaml`, `.maestro/run.sh`)

**17. fázis, két új házi szabály az Elnökben**

- ✅ Azonos értékre kimaradás: azonos érték is rátehető, és ekkor a következő játékos kimarad (kapcsolható, alapból ki)
- ✅ Dupla pakli nagy társaságnak (kapcsolható, alapból ki); két egyforma lapból egyszerre csak a kijátszott fogy
- ✅ Mindkét szabály a kísérő mód szabálytárában is benne van

**18. fázis, mentett társaságok**

- ✅ A Játékosok képernyőn a névsor (nyelvekkel) és az este hangulata névvel elmenthető, egy koppintással visszatölthető, és törölhető
- ✅ Csak a készüléken marad, a többi beállítással együtt

**19. fázis, a társaság mindent hoz magával**

- ✅ A mentett társaság a házi szabályokat is megőrzi (a v1.8.0-ban mentettek változatlanul működnek, szabályok nélkül)
- ✅ A több telefonos mód csatlakozó képernyőjén egy koppintással a telefonra ültethető
- ✅ Nagy betűnél a házigazda három alsó gombja egy sorban fér el (itt a betű legfeljebb 1,2-szeresére nő)

**20. fázis, a társaság saját paklijai**

- ✅ A mentett társaság azt is megjegyzi, melyik saját pakli volt kikapcsolva; a később készült paklik bekapcsolva maradnak

**21. fázis, sok saját lap AI nélkül**

Irány: az app alapból AI nélkül működik; ami beépített logikával megoldható, azt az oldja meg. Valódi AI később, kikapcsolható kiegészítőként jöhet ugyanebbe az appba.

- ✅ Beépített ötletgyártó: cselekvés és helyszín párosításából új lapok az „Én még soha” és a „Ki a legvalószínűbb?” paklihoz, internet nélkül
- ✅ Kérés másolása: kész szöveg a saját AI-appba, az app nem küld semmit sehova
- ✅ Több lap beillesztése egyben, soronként egy (számozás, idézőjel, címsor lekerül)
- ✅ Az emulátoros teszt mind az 51 több telefonos játékot elindítja a kiadási változaton

---

## 14. Mitől lesz ez erős az önéletrajzban

1. **Kotlin Multiplatform „full-stack"**: egy közös motor Androidon, szerveren és böngészőben.
2. **Valós idejű többjátékos rendszer**: szerver-autoritatív állapot, újracsatlakozás, órajel-szinkron, titkos információ kezelése, **rugalmas eszköz–játékos leképezés** (vegyes felállás).
3. **Adatvezérelt szabályrendszer**: a házi szabályok sémából generált szerkesztővel.
4. **Valódi többnyelvűség**: játékosonkénti nyelv egy közös játékban, kétnyelvű tartalommodell, magyar morfológia (toldalékolás, szótövezés), eszközön futó gépi fordítás.
5. **Tiszta architektúra és tesztkultúra**: reducer-alapú motor, determinisztikus visszajátszás, property-alapú tesztek, bot-játékosok, screenshot-tesztek két nyelven.
6. **Modern Android**: Compose, Material 3 Expressive, Baseline Profiles, edge-to-edge, foreground service (LAN).
7. **Gépi látás**: valós idejű kézkövetés a levegőbe rajzoláshoz.
8. **DevOps**: CI/CD, automatikus béta-terjesztés, Docker, felhős telepítés.
9. **Termék**: valódi felhasználók, megosztható díjkártyák, publikus GitHub, README GIF-ekkel, ADR-ek.

---

## 15. Kockázatok

| Kockázat | Hatás | Kezelés |
|---|---|---|
| Túl nagy a kör (60+ játék) | Sosem lesz kész | Közös motorok, fázisok, 1a után már használható app |
| Tartalom két nyelven | Dupla munka, gyenge angol poénok | AI-vázlat + kézi lokalizáció; a vegyes társaság csak a kétnyelvű kártyákat kapja |
| Compose for Web / régi TV-böngészők | Gyenge webes kliens | PoC a 2. fázis elején, JS/TS tartalék |
| Vegyes felállás bonyolultsága | Hibás nézet a rossz eszközön | `SeatingPlan` réteg külön tesztelve, botokkal szimulált felállások |
| Play Store besorolás / szabályzat | Elutasítás | Korai teszt, óvatos tartalom, alkoholmentes mód |
| Szerzői jog / védjegy | Eltávolítás | Saját nevek és tartalom, nincs dalszöveg és zene |
| Wifi-problémák | Többeszközös mód akad | Újracsatlakozás, egytelefonos tartalék, LAN mód |
| OneDrive + emoji az útvonalban | Build-hibák | Repó a OneDrive-on kívül (`%USERPROFILE%\party-games`) |
| Pontatlan magyar szóegyezés | Rossz pontozás | Bizonytalan esetben szavazás, tesztelt szabályok |

---

## 16. Döntések és nyitott kérdések

### Eldöntve ✅
| Téma | Döntés |
|---|---|
| Felállások | Kombinálhatók, vegyes felállás is (2. fejezet) |
| Csatlakozás | Appból és böngészőből is |
| Házi szabályok | Igen, minden játékban, megosztható készletekkel |
| Nem egyértelmű játékok | Tisztázva (7. fejezet) |
| Plusz ötletek | Mind bekerült |
| Technológia | Kotlin Multiplatform + Compose MP + Ktor |
| App neve | Egyelőre „Party Games", a végleges később |
| Zenelejátszós játékok | Jegelve → PARKOLO.md |
| Nyelvek | Magyar + angol, játékosonként választható, a fejlesztési sorrend marad |
| GitHub | A kód és a tartalom is nyilvános (2026-12-14-től) |
| Pénz | Ingyenes, hirdetés és vásárlás nélkül |
| minSdk | 26 |
| Tesztelés | Play-fiók nélkül: közvetlen telepítés + Firebase App Distribution / GitHub Releases |
| Telefon szinte felesleges | 8. fejezet szerint; a kihagyott részek a parkolóban |
| Ütemezés | Nincs határidő, haladunk, ahogy alakul |
| GitHub-fiók | Van |

### Még nyitott ❓
1. **Végleges app név**: később.

---

## 17. Következő lépés

1. Indul a **0. fázis**: fejlesztői környezet → repó `%USERPROFILE%\party-games` alatt → Gradle-váz, CI → motor + első pakli-játék (Pörgő vagy Én még soha) → első APK a telefonodon.
2. Közben elindul a design irány (színek, kabalafigura) és az első kétnyelvű tartalomcsomag.
