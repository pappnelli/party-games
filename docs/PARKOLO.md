# Ötletparkoló

> Ide kerül minden, amit **jegeltünk** vagy **későbbre hagytunk**, hogy ne vesszen el. Folyamatosan frissül.
> A fő terv: [TERV.md](TERV.md)
> Utolsó frissítés: 2026-12-11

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
| Fordítás gomb a játékosok által írt szövegekhez | 5 | Androidon ML Kit (offline), weben szerveroldali |
| Google Cast (Chromecast) receiver | 5 | Addig: böngésző a TV-n + képernyőtükrözés |
| Android TV app | 5+ | Opcionális |
| iOS változat | 5+ | Ugyanabból a kódbázisból |
| LAN mód (szerver a host telefonján) | 5 | |
| Firebase App Distribution béta a barátoknak | 1a (halasztva) | Firebase-fiók kell hozzá; addig a GitHub-ról letölthető APK |
| 1b játékok végigjátszása valódi társasággal | 1b (ellenőrizendő) | Különösen: Gyilkosos, Busz, Alibi, Királykupa mini-játék, díjkép elküldése valódi appba |
| Még nagyobb paklik (most játékonként 16–60 lap) | folyamatos | YAML-fájlok bővítése; a magyar és angol szöveg átolvasása |
| Külön, privát tartalom-repó a teljes paklikhoz | 2 | Most minden lap a nyilvános repóban van |
| Dúdold el!: évtized szerinti szűrő | 2 | Most műfaj/nyelv szerinti csomagok vannak |
| Kétnyelvű gombok az egytelefonos játékok közös képernyőin | 2c | A több telefonos közös képernyő és TV magyarázatai már kétnyelvűek; a gombok a fő nyelven maradnak |
| QR-kód beolvasása az appból | 2c | Most a telefon saját kamerája nyitja meg a böngészőt; az appban a kódot kell beírni |
| QR-kódos csatlakozás kipróbálása valódi telefonnal és TV-vel | 2b (ellenőrizendő) | Android + iPhone böngésző, okos-TV böngésző (régi TV-n a WebAssembly hiányozhat) |
| Kisebb webes letöltés, gyorsítótárazás | 2d | Most tömörítve kb. 4,5 MB; felhőben fog számítani |
| Egytelefonos játékok a böngészőben | 5 | A webes kliens most csak a több telefonos játékot tudja (iPhone-on is ez megy) |
| Buli-mix az eszközök (TV, több telefon) figyelembevételével | 2 | Most játékosszám és este-profil alapján válogat |
| Több telefonos mód kipróbálása valódi telefonokkal, wifin | 2a (ellenőrizendő) | Windows tűzfal: a Java engedélyezése magánhálózaton |
| Több telefonos játékok pontjai a díjátadóban és a buli-mixben | 2c | Most csak a szobán belül látszanak |
| Házi szabályok és buli-profil beállítása a váróban | 2c | Most a körök száma állítható; a profil a telefon mentett profilja |
| Titkosított kapcsolat (wss) | 2d | Otthoni hálózaton titkosítatlan; ezért engedi az app a „cleartext” forgalmat |
| Homlokra!: a döntés irányának ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Előre = talált, hátra = passz |
| Bomba: hang és rezgés ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Emulátoron nem volt ellenőrizhető |
| Párbaj (Bang!-szerű) digitális változat | 5 | Addig kísérő mód |
| Távoli tartalomfrissítés app-kiadás nélkül | 2+ | Supabase / CDN |
| Nyilvánosan megosztható közösségi paklik | 4+ | Moderálás és jelentés kell hozzá |
| „Támogasd a fejlesztést" link | később | Az app ingyenes marad |

---

## 💡 4. Új ötletek (még nem döntöttünk róluk)

*(Ide kerül minden új ötlet, ami beszélgetés közben felmerül, amíg nem kerül be a tervbe.)*

- –
