# Ötletparkoló

> Ide kerül minden, amit **jegeltünk** vagy **későbbre hagytunk**, hogy ne vesszen el. Folyamatosan frissül.
> A fő terv: [TERV.md](TERV.md)
> Utolsó frissítés: 2026-12-29

---

## 🅿️ 1. Jegelt: zenelejátszást igénylő játékok

**Miért jegeltük:** ezekhez zenét kell lejátszani (vagy dalszöveget mutatni), ami szerzői jogi és technikai kérdés. Az alapjáték enélkül is teljes.

| Játék | Munkacím | Mi kellene hozzá | Ötletek a feloldáshoz |
|---|---|---|---|
| Power Hour | **Zenés óra** | Lejátszási lista, percenkénti váltás és „KORTY!" jelzés | (a) A zene a felhasználó saját zenei appjából szól, a mi appunk csak időzít és jelez (ez lejátszás nélkül is megoldható, ha szeretnéd, előbb is visszahozhatjuk). (b) Hivatalos zenei SDK-integráció (pl. Spotify), ha a feltételei engedik. Felelős változatok: „Fél óra", kortyonként, alkoholmentes „feladatóra". |
| Roxanne | **Kulcsszó-dal** | Egy dal lejátszása + kulcsszavak kiosztása (ki melyik szónál iszik) | Döntés: nem önálló játék, hanem a Zenés óra egyik eseménytípusa lesz. Dallista-javaslatok („ezek a dalok jók erre"). |
| Befejezed a dalszöveget? | **Folytasd!** | Dalszövegek (licencköteles!) és/vagy zenerészletek | (a) „Te kérdezel" mód: az app csak a dal címét és előadóját adja, a kérdező a saját fejéből énekli az elejét. (b) A játékosok maguk írnak feladványt. (c) Licencelt dalszöveg-API. |
| Tátogós sláger | **Dúdold el!** – tátogós változat | Fülhallgatóban szóló zene a tátogónak | A dúdolós változat lejátszás nélkül megy (1b fázis). A tátogóshoz a saját zenei appból is szólhat a zene; az app csak a címet és az időt adja. |

**Kapcsolódó technikai jegyzetek**
- Hangfelvételt és dalszöveget **nem** teszünk az appba.
- Ha integrálunk zenei szolgáltatást: a felhasználó saját fiókjával, a szolgáltató hivatalos SDK-jával, a feltételeinek megfelelően. Ezt az integráció előtt újra át kell nézni, mert ezek a feltételek gyakran változnak.

---

## 🅿️ 2. Kihagyva: ahol a telefon szinte felesleges

**Döntés (2026-12-10, TERV 8. fejezet):** a 21 kísérő módban, a Gyilkosos szerepkiosztóként, a Römi/Kanaszta pontozóként bekerült a tervbe. Ami kimaradt:

| Mi | Miért maradt ki | Ha visszahoznánk |
|---|---|---|
| **Römi / Kanaszta digitális kártyajáték-változat** | Ez a legnagyobb munka (XL), fizikai kártyával pedig jól megy; a pontozó és a szabálytár bekerült a 4. fázisba | A 4. fázis kártyaasztal-motorjára épülne (titkos kezek, közös asztal) |
| **Roxanne mint önálló játék** | Zenelejátszás kell hozzá, és önállóan alig van benne app-szerep | A Zenés óra egyik eseménytípusa lenne (lásd 1. pont) |

---

## 🕐 3. Későbbre hagyott funkciók

| Funkció | Fázis | Megjegyzés |
|---|---|---|
| Opcionális AI-tartalom (személyre szabott kérdések) | 5 | Szerveren keresztül, opt-in, költség és moderálás miatt |
| Fordítás gomb a böngészős kliensben | 5+ | Androidon kész (ML Kit, telefonon fut; a nyelvet az első használatkor tölti le, ehhez internet kell). Böngészőben (iPhone, TV) nincs gomb: ahhoz a szervernek kellene fordítania |
| Fordítás gomb kipróbálása valódi telefonon | 5d (ellenőrizendő) | Emulátoron magyar→angol ment a Poénpárbajban; a kiadási (R8) APK-t nem futtattuk. A Google ML Kit könyvtár diagnosztikai adatot küldhet a Google-nak, ezt egy nyilvános kiadás adatkezelési leírásában meg kell említeni |
| Google Cast (Chromecast) receiver | 5 | Addig: böngésző a TV-n + képernyőtükrözés |
| Android TV app | 5+ | Opcionális |
| iOS változat | 5+ | Ugyanabból a kódbázisból |
| LAN mód kipróbálása valódi telefonokkal: wifi és hotspot, böngészős csatlakozás, kikapcsolt képernyő | 5a (ellenőrizendő) | A telefon a szerver; emulátoron kipróbálva (szerver indítása, leállítása, böngészős csatlakozás a gépről); két valódi készülékkel még nem |
| LAN mód: a szobát a QR-kód a telefon IP-jével mutatja, HTTPS nélkül | 5a (ismert korlát) | Zárt, saját hálózatra való; idegen wifin mások is látják a forgalmat |
| Firebase App Distribution béta a barátoknak | 1a (halasztva) | Firebase-fiók kell hozzá; addig a GitHub-ról letölthető APK |
| 1b játékok végigjátszása valódi társasággal | 1b (ellenőrizendő) | Különösen: Gyilkosos, Busz, Alibi, Királykupa mini-játék, díjkép elküldése valódi appba |
| Rajzos játékok (Firkapárbaj, Rajztelefon, Gyorsfirka, Hamis művész) kipróbálása valódi telefonokkal és TV-n | 3a (ellenőrizendő) | Emulátoron, böngészőben és robotjátékosokkal ment; külön: a rajzolás érzete ujjal, a TV elrendezése, GIF küldése csevegőbe |
| Egy éjszaka és Árulók (küldetés + törvény) kipróbálása valódi társasággal | 3b (ellenőrizendő) | Böngészőben és robotjátékosokkal ment (törvény módban csak az első kör); külön: az egytelefonos Egy éjszaka Androidon, a TV elrendezése 8–10 játékossal |
| Vadász, Szabadkőművesek, Látó és orgyilkos: kipróbálás társasággal | 8a (ellenőrizendő) | Kész, a lobbiban kapcsolható, alapból ki. Automata teszt játssza végig; böngészőben mind a négy látszott (8a, 10, 13). Társasággal még nem játszottuk |
| Egy éjszaka és Árulók: még további szerepek (például Doppelgänger, Percival és Morgana) | 8+ | A kért négy bent van; ezek csak bővítési ötletek |
| Az új lapok nyelvi és tartalmi átolvasása | 7c (rád vár) | 655 új lap került be (összesen 1900 körül), az ismétlődéseket kiszűrtük. Magyarul és angolul is érdemes végigolvasni, mert házibuliban az hat jól, ami a társaságnak ismerős. Bővíteni a YAML-fájlokban lehet |
| Paklik bővítése gyűjtött ötletekkel | tartalom (rád vár) | Privát tartalom-repó nem kell (döntés: 2026-12-14). Mit és mennyit érdemes gyűjteni: [PAKLIK.md](PAKLIK.md); „Én még soha” (400 lap), „Felelsz vagy mersz” (400 lap), „Ki a legvalószínűbb?” (300 lap), „Pörgő” (300 lap), „Paranoia” (240 lap) és a Bulitábla (200 lap) kész (2026-12-14); a többi pakliból főleg a pikáns lapok hiányoznak |
| Felhős szerver kipróbálása több telefonnal, mobilneten is | 2d (ellenőrizendő) | Különösen: ébredés alvásból, újracsatlakozás frissítés után |
| 3c játékok és újdonságok kipróbálása valódi telefonokkal és TV-n | 3c (ellenőrizendő) | Különösen: a narrálás magyar hangja Androidon, az emojirejtvény emojijai a TV böngészőjében, a lánc-GIF elküldése |
| Képernyőfotók összehasonlítása korábbi állapottal, világos téma, nagy betű | 3+ | A Roborazzi most csak elkészíti a képeket (CI-melléklet); referencia-képeket Linuxon kellene rögzíteni |
| Nagy betűméret: kipróbálás valódi telefonon | 14–15 (ellenőrizendő) | Az egytelefonos és a több telefonos képernyők tesztképeken rendben (2× betű, 360×740). Valódi ujjas görgetést és rajzolást tesztkép nem mutat: rajzolásnál a lap alja csak a lap fölötti részt húzva görgethető elő |
| Maestro: több játék, két külön eszköz, fotós és rajzos játékok | 16+ | Most egy teljes egytelefonos játék és a telefon mint szerver egy köre fut, a kiadási változaton, emulátoron. Két külön készülék, kamera és rajzolás nincs benne |
| Narrálás a böngészőben (TV): kipróbálás valódi TV-n és iPhone-on | 7a (ellenőrizendő) | A böngésző is felolvas (a saját hangjaival). Érintés nélkül megnyitott oldalon egyes böngészők nem engedik a hangot |
| Paklifrissítés kipróbálása valódi telefonon | 3c (ellenőrizendő) | A v1.1.0 utáni kiadás tudja először: módosítás, feltöltés, majd az app kétszeri indítása |
| QR-kódos csatlakozás kipróbálása valódi telefonnal és TV-vel | 2b (ellenőrizendő) | Android + iPhone böngésző, okos-TV böngésző (régi TV-n a WebAssembly hiányozhat) |
| Egytelefonos játékok böngészőben: kipróbálás iPhone-on | 5 (ellenőrizendő) | Kész: a böngésző a teljes appot futtatja, a paklik a szerverről jönnek. Asztali böngészőben, telefonméretben kipróbálva; iPhone Safari, hang, felolvasás, ébren tartás és a vissza gesztus még nem |
| Böngészőben: Homlokra! döntéssel, kipróbálás valódi telefonon | 7a (ellenőrizendő) | Kész: a döntés böngészőben is „talált / passz”, iPhone-on előbb engedélyt kér. Asztali böngészőben szimulált mozdulatokkal ment (iPhone-ág is). A képernyőt a böngésző nem tudja elforgatni: forgatási zárral a szó állva marad |
| Emoji-betűkészlet a webappban: kipróbálás iPhone-on és TV-n | 9c (ellenőrizendő) | Kész: a webapp a saját, 2 MB-os Noto Color Emoji kivonatát tölti be az első képernyő előtt (asztali böngészőben kipróbálva). Új emoji a paklikban a kivonat újragenerálását igényli (apps/web/.../emoji-licence.txt), addig a Google szerveréről jön, ahogy a saját paklik egyéb emojijai és néhány jel is |
| Ikonrejtvények kipróbálása társasággal (kitalálhatók-e), és az „Emojirejtvény” név felülvizsgálata | új design, 3. csomag (ellenőrizendő) | 65 rejtvény Phosphor-ikonokból, `uj-design` ág, nincs commitolva |
| Telepíthető webapp: kipróbálás iPhone-on és Androidon | 5 (ellenőrizendő) | Kész: kezdőképernyőre tehető, és az első betöltés után szerver nélkül is indul (asztali Chrome-ban kipróbálva). Csak https címen működik, a telefon saját (LAN) szerverén nem; az iPhone-os telepítés és offline indulás még nincs kipróbálva |
| Több telefonos mód kipróbálása valódi telefonokkal, wifin | 2a (ellenőrizendő) | Windows tűzfal: a Java engedélyezése magánhálózaton |
| 2c játékok végigjátszása valódi társasággal | 2c (ellenőrizendő) | Robotjátékosokkal mind a 27 végigfut; élőben csak Árnyalat, Gyorsabb kéz, bingó, kvíz, Ki ismer jobban? volt kipróbálva, azok is csak egy-egy körig |
| QR-olvasás az appból valódi telefonon | 2c (ellenőrizendő) | Emulátoron a Google-szkenner nem töltődik le, ott csak a hibaüzenet látszott |
| Hosszú listák a TV-n: kipróbálás valódi TV-n, nagy társasággal | 12 (ellenőrizendő) | Kész: ami nem fér ki, az összemegy. Böngészőben 1280×720-on, 12 és 6 játékossal a játékok többsége rendben volt, nem mindegyik minden fázisa. Sok szövegnél a betű kicsi lehet: valódi TV-n, a kanapéról kell megnézni. A „Csak kijelzőnek” gombbal nagy képernyővé tett telefon továbbra is görgethető nézetet kap |
| Homlokra!: a döntés irányának ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Előre = talált, hátra = passz |
| Bomba: hang és rezgés ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Emulátoron nem volt ellenőrizhető |
| Párbaj kipróbálása valódi telefonokkal és TV-n, egyensúly | 5 (ellenőrizendő) | A szabályokat automata tesztek futtatják végig 4–8 játékossal; élő társasággal még senki nem játszotta, a lapok aránya és a hősök ereje finomításra szorulhat |
| Kártyaasztal (Harmincegy, Makaó, Elnök) kipróbálása valódi telefonokkal és TV-n | 4a (ellenőrizendő) | Böngészőben, robotjátékosokkal ment pár kör; az Elnök lapcseréje és a Makaó francia/színes paklija csak automata teszttel. Külön: elfér-e a 18 lapos kéz kis képernyőn |
| Házi szabályok a Makaóban és az Elnökben: kipróbálás valódi asztalnál | 5+ (ellenőrizendő) | Kész, kapcsolható, alapból ki: több azonos lap egyszerre, hetesre azonos színű nyolcas/király, a Makaó elkapása mások által; forradalom, a nyolcas viszi az asztalt. Az Elnök új szabályai csak automata teszttel. Ha egy telefonon többen ülnek, az „Elkaptam” gomb nekik nem jelenik meg |
| Elnök: az új házi szabályok (azonos értékre kimaradás, dupla pakli) kipróbálása társasággal | 17 (ellenőrizendő) | Automata teszt ment; élőben nem játszottuk. Dupla paklival 3 játékosnak 34–35 lap jut: nagy társaságra való |
| 6a: rajzolt pálya, dobókocka, bedobott lapok, figurás rajzok kipróbálása valódi telefonon és TV-n | 6a (ellenőrizendő) | Böngészőben ment; a TV elrendezése (11 oszlop), a sok játékos bábui és az Android app még nem. A lap alulról repül az asztalra, nem pontosan a kézből. Ha egy dobás mini-játékra vagy a célba visz, a bábu lépése előtt válthat a kép |
| Kártyajátékok egy telefonon, körbeadva | 4+ | A terv szerint TV vagy több telefon kell hozzájuk; fizikai lapokhoz a 4b kísérő módja jön |
| Kísérő pontozó (Römi, Kanaszta, Makaó, Elnök, Harmincegy) kipróbálása valódi asztalnál | 4b (ellenőrizendő) | Automata teszt és képernyőfotó készült róla; a szabályszövegeket érdemes átolvasni, mert házanként eltérnek |
| Bulitábla kipróbálása valódi társasággal, telefonon és TV-n | 4b (ellenőrizendő) | Böngészőben két robotjátékossal ment; az egytelefonos módot csak képernyőfotó ellenőrizte |
| Bulitábla új mini-játékai és a többtelefonos Bomba | 8b (ellenőrizendő) | Automata teszt mindegyiket végigjátssza; böngészőben a Bomba, a Gyorsfirka, a Poénpárbaj (végig), a Firkapárbaj és a Hamis művész rajzolása ment (10, 13). Valódi telefonokkal és társasággal még nem |
| „Vissza a szobába” gomb valódi telefonon | 10c (ellenőrizendő) | Böngészőben újratöltés után ment, eltűnt szobánál is (10c). Az app bezárása utáni visszatérés telefonon még nem. A gomb 12 óráig látszik; a szerver az üresen maradt szobát 2 óra után, újraindításkor azonnal elfelejti |
| Bulitábla: Rajztelefon mint mini-játék | 8+ | Kimaradt: nincs benne pontozás, így nem lenne, aki előrelép |
| Többtelefonos Bomba: ketyegés és rezgés kipróbálása valódi telefonon | 9a (ellenőrizendő) | Kész: a bombát tartó telefonja ketyeg, a vége felé gyorsul, robbanáskor riaszt. A TV nem ketyeg, mert nem tudhatja a kanócot |
| Saját paklik és QR-megosztás kipróbálása két valódi telefonon | 4c (ellenőrizendő) | A kódolás, a darabolás és a szerver oldal tesztelt; a kamerás beolvasás és a megosztás gombok még nem |
| Az új szerkeszthető paklik végigjátszása saját lapokkal | 7b (ellenőrizendő) | Kész: minden játék paklija szerkeszthető (Blöffölő, Kaméleon, Kém, Alibi, Mentőcsónak, Emoji, Dúdoló stb.). A lapok ellenőrzése és keverése automata teszttel ment, böngészőben a Kém egy lapja; saját lapokkal egyik játékot sem játszottuk végig. A v1.4.0 és régebbi appok az új fajta paklikat nem használják |
| 6b: kétnyelvű lapok és megosztó link kipróbálása valódi telefonokon | 6b (ellenőrizendő) | Böngészőben a link, a kétnyelvű lap és a megosztás ment, emulátoron az app átvette a `partygames://` linket. Még nem: link küldése csevegőn át, az „Megnyitás az Android-appban” gomb valódi telefon böngészőjéből, iPhone |
| Megosztó link közvetlen megnyitása: kipróbálás valódi telefonon | 9b (ellenőrizendő) | Kész: a link a /share címre mutat, a szerver közli az app aláírásának ujjlenyomatát. Csak a kiadott (aláírt) APK-val és az 1.7-es kiadástól működik; a tesztverziónál marad a gombos út. Telepítéskor az Android lekérdezi a szervert: ha az éppen alszik, lehet, hogy csak később erősíti meg (Beállítások → Alkalmazások → Party Games → Megnyitás alapértelmezetten) |
| Saját paklik a böngészős kliensben | 4+ | A böngészőben már szerkeszthetők és szöveges kóddal átadhatók (a böngésző tárolja); QR-kódot kamerával olvasni ott nem lehet |
| Nyilvánosan megosztható közösségi paklik | 4+ | Moderálás és jelentés kell hozzá |
| Fotós játékok kipróbálása valódi telefonokkal és TV-n | 5b (ellenőrizendő) | Emulátoron a kamera, a galéria és a szavazás ment (a telefon volt a szerver, két robotjátékossal); böngészőben a kép kicsinyítése próbaképpel. Valódi kamera, iPhone/Android böngésző fájlválasztója, TV-elrendezés és a kiadási (R8) APK még nem |
| Légrajz kipróbálása valódi telefonon (kézkövetés, csípés érzékenysége) | 5c (ellenőrizendő) | Emulátoron az engedélykérés, a kamerakép, a modell betöltése és az ujjas rajzolás ment; kezet az emulátor nem tud mutatni, a kiadási (R8) APK-t sem futtattuk |
| Kézkövetés böngészőben és 32 bites telefonon | 5+ | Ott ujjal lehet rajzolni. Böngészőben a MediaPipe webes változata kellene; a 32 bites telefonokhoz a használt MediaPipe verzióban nincs könyvtár |
| Kié ez a kép?: véletlen képek a telefon galériájából | 5+ | A terv eredeti ötlete. Most a játékos maga választ a rendszer képválasztójával, küldés előtt bármelyiket kidobhatja. A véletlen módhoz a teljes galériához kellene hozzáférés |
| Fotók egyszeri átküldése: kipróbálás valódi telefonokkal | 6c (ellenőrizendő) | Kész: egy eszköz minden képet egyszer kap meg, utána csak hivatkozást (a v1.3.0 és régebbi appok a régi módon). Automata teszt valódi szerverrel és klienssel ment; telefonokkal még nem. A képek feltöltése és a kapcsolat megszakadása utáni újraküldés változatlan |
| „Támogasd a fejlesztést" link | később | Az app ingyenes marad |

---

### Plusz szabályok a játékokhoz (és egy skill hozzá, később)

Terv: egy skill, ami **minden játék** szabályát átnézi, és javasol valamit, amitől különlegesebb lesz, a játék lényegének megváltoztatása nélkül. Minden plusz szabály kikapcsolható, és alapból ki van kapcsolva. A skillnek előbb meg kell néznie, mi van már meg a kódban.

Kezdőötletek a saját pakli nélküli játékokhoz (a kóddal még nincsenek összevetve):

| Játék | Plusz szabály ötlet |
|---|---|
| Királykupa | A negyedik király előtt, aki királyt húzott, egy vicces szabályt tehet hozzá a végső feladathoz. |
| Busz | „Jegyellenőr”: aki eltalálja a pontos értéket, egy büntetést átadhat másnak. |
| Lóverseny | Félúton egyszer át lehet tenni a tétet, fele nyereményért. |
| Gyorsabb kéz | Ritkán jön egy csapdajel, amire nem szabad koppintani. |
| Sörpong / flip cup kupa | Vigaszág: a kiesett csapatok visszajöhetnek. Vízzel is játszható. |
| Gyilkosos | Utolsó szó: a kiesett játékos egyetlen szót mondhat nyomnak. |
| Egy éjszaka | Reggeli pletyka: a telefon egy igaz, de homályos információt mond. |
| Árulók: küldetés | Egyszer a játékban a csapat nyílt szavazást kérhet. |
| Árulók: törvény | Sajtótájékoztató: a kormány egy mondatban indokol, mielőtt a törvény kiderül. |
| Árnyalat | Dupla vagy semmi: egyszer meg lehet duplázni a saját tippet. |
| Összhang | Néma kör: előtte nincs megbeszélés, dupla pontért. |
| Rajztelefon | Titkos stíluskör: egyetlen vonallal vagy csak formákkal kell rajzolni. |
| Kié ez a kép? | A kép gazdája blöffölhet: ha a legtöbben másra szavaznak, pontot kap. |
| Harmincegy | Játékonként egyszer csertilalom a következő játékosnak. |
| Makaó | A kör győztese egy lapértékhez új hatást rendelhet a következő körre. |
| Elnök | Az elnök a kör elején egy rövid, vicces törvényt hozhat. |
| Párbaj (és kísérő) | Meccs elején választott, egyszer használható képesség. |
| Römi, Kanaszta | Körönkénti bónuszcél a pontozóban, plusz pontért. |

### Csavarok (választható extra szabályok, 2026-12-22)

Kész: 64 játék, 320 csavar, az új stílusban. 2026-12-27: a mentett szabálykészlet megjegyzi őket, és szobában minden telefonon és a TV-n is látszanak (befűzve az `uj-design` ágba: 35b0b44, a `main` is ezen áll, feltöltve). Még hátravan:

- A felhős szerver frissítése, különben felhős szobában csak a házigazda látja a csavart.
- Kipróbálni élesben, és ami nem működik a társaságban, cserélni (`jatek-csavar` skill). Lista: TESZT_TODO.md.

### Átvett megoldások a NAPI5-ből és a MusicGame-ből (2026-12-22)

Kész és az `uj-design`/`main` ágon van: visszavonás törlés után, „Rossz lap?” jelzés, ujjas sorsoló, 272 ikonos képrejtvény.

2026-12-27, a `main` ágon (853e2e3): hangjelzés sikerre, hibára, győzelemre (a beállítások hangkapcsolója némítja); esti statisztika győzelmekkel és sorozatokkal a díjátadón; kétoszlopos beállítás és játék széles böngészőben; rövidebb szövegek. Még hátravan:

- Hangok, ujjas sorsoló, visszavonás és az új rejtvények kipróbálása valódi telefonon (TESZT_TODO.md).
- Csapatonkénti statisztika: az appban nincsenek tartós csapatok, ezért csak az együtt nyert játékok összesítése van.

### Új stílus (2026-12-27)

A 0–11. csomag kész, a `main` ágon; részletek a DESIGN-TERV.md-ben. Még hátravan:

- Átnézni a design nélkül készült képernyőket (9 egytelefonos játék, tábla-szerkesztő, mentett szabályok és társaságok, csavarok, statisztika).
- Kipróbálás valódi telefonon és tévén (felolvasó, TV-távirányító, animációk, hang, rezgés). Virtuális telefonon (emulátor) 2026-12-27-én megvolt.

**Eldöntve 2026-12-27-én** (bármelyik visszanyitható):

- TV-menü (N05–N06): **most nem készül.** A házigazda telefonja a távirányító, a TV közös kijelző. A terv megvan, ha később kell.
- Online beviteli felületek (bingó, rajzszín, TV-s szavazás): **kész**, a meglévő mintákból.
- „Népszerű ma este” a weben: **kimarad**, nincs mögötte valódi adat.
- Bomba a TV-n: **kész díszítésként**; a kanóc nem fogy, hogy ne árulja el a robbanás idejét.
- Királykupa piros lapjai: a betű sötétebb rózsaszín lett, hogy olvasható legyen.
- Széles képernyős beállítás (N02): **kész** (két hasáb).

### Új ikon és töltőképernyő (2026-12-30)

Kész: a K2e logó (neonszáj, koktél, kockák három lapon, homályos város előtt) Android- és webikonként, a töltőképernyő ugyanebből a képből. Rajzok: `scripts/icon`, újragenerálás: `node scripts/app-icon.js`. „Egyelőre” ez a választás, később még változhat.

### Este menete és Rólunk (2026-12-29)

Kész: két fül (Játékok, Buli), új töltőképernyő és ikon, az este állapotai, ajánló, kihagyás egy játékra, Rólunk-kérdések, új játéknevek, csapatok, játékonként egy vagy több telefon, új buli-mix (DESIGN-TERV 28.). Hátravan: az este csapatai a szobában játszott Sörpong-bajnokságban (ott még az app sorsol).

### Új külső (2026-12-29)

A közös elemek, a kezdőlap, a beállítások és a Bomba kész (DESIGN-TERV 27.). Hátravan: a többi játék saját képernyőinek finomítása, a Bulitábla pályája, a Busz és a TV-nézet elrendezése.

---

## 💡 4. Új ötletek (még nem döntöttünk róluk)

*(Ide kerül minden új ötlet, ami beszélgetés közben felmerül, amíg nem kerül be a tervbe.)*

- **Skill később: „játék-extra”.** Részletek és kezdőötletek a 3. szakasz végén.

---

## 🕐 Lapok teljes átnézése és nehézségi skála (2026-12-29, kész)

Hely: `C:\Users\PappNelli\party-games-lapok`, `wip-lapok` ág, commitolva, az `uj-design` 06635dc commitjával összefésülve. Nincs feltöltve.

- Kész: mind a 45 pakli átolvasva és javítva; új `level: 1–3` mező (könnyű, közepes, nehéz); „Nehézség” és „Merészség” beállítás a paklis játékokban; a csavarok hibás szövegei javítva; a Káosz mód egyre nehezebb lapokat ad; a Blöffölő új tényei a weben ellenőrizve; tesztek, detekt és formázás rendben.
- Hátravan: átvenni az `uj-design` ágba, ha a fő mappa folyamatban lévő munkája (ikonok, képernyők) commitolva van; utána kipróbálni telefonon, jók-e a szintek.
