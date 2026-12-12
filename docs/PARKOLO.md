# Ötletparkoló

> Ide kerül minden, amit **jegeltünk** vagy **későbbre hagytunk**, hogy ne vesszen el. Folyamatosan frissül.
> A fő terv: [TERV.md](TERV.md)
> Utolsó frissítés: 2026-12-12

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
| Rajzos játékok (Firkapárbaj, Rajztelefon, Gyorsfirka, Hamis művész) kipróbálása valódi telefonokkal és TV-n | 3a (ellenőrizendő) | Emulátoron, böngészőben és robotjátékosokkal ment; külön: a rajzolás érzete ujjal, a TV elrendezése, GIF küldése csevegőbe |
| Rajztelefon: az egész lánc mentése egy GIF-be, mondatokkal együtt | 3c | Most a GIF csak egy-egy rajzot tartalmaz |
| Új app-kiadás a rajzos játékokhoz | 3 | A v1.0.0 APK nem ismeri őket: aki azzal lép be, rajzos játéknál nem tud játszani |
| Egy éjszaka és Árulók (küldetés + törvény) kipróbálása valódi társasággal | 3b (ellenőrizendő) | Böngészőben és robotjátékosokkal ment (törvény módban csak az első kör); külön: az egytelefonos Egy éjszaka Androidon, a TV elrendezése 8–10 játékossal |
| Egy éjszaka egy telefonon narrálással (hunyd be a szemed, ébredj) | 3c | Most egytelefonon a készüléket körbeadva, titokban lép mindenki |
| Egy éjszaka és Árulók: további szerepek és változatok (Vadász, Szabadkőműves; küldetés módban látó és orgyilkos) | 4+ | Az alapszabályok megvannak |
| Új app-kiadás a rejtett szerepes játékokhoz | 3 | A rajzos játékok kiadásával együtt |
| Még nagyobb paklik (most játékonként 16–60 lap) | folyamatos | YAML-fájlok bővítése; a magyar és angol szöveg átolvasása |
| Külön, privát tartalom-repó a teljes paklikhoz | 2d (rád vár) | A build és a CI már támogatja; a privát repót és a hozzáférési kulcsot neked kell létrehozni (docs/FELHO.md, C rész) |
| Felhős szerver kipróbálása több telefonnal, mobilneten is | 2d (ellenőrizendő) | Különösen: ébredés alvásból, újracsatlakozás frissítés után |
| Képernyőfotó-tesztek (Roborazzi) és Maestro végigjátszás a CI-ban | 3 | A terv tesztelési táblájából; most egység- és szervertesztek futnak |
| QR-kódos csatlakozás kipróbálása valódi telefonnal és TV-vel | 2b (ellenőrizendő) | Android + iPhone böngésző, okos-TV böngésző (régi TV-n a WebAssembly hiányozhat) |
| Egytelefonos játékok a böngészőben | 5 | A webes kliens most csak a több telefonos játékot tudja (iPhone-on is ez megy) |
| Több telefonos mód kipróbálása valódi telefonokkal, wifin | 2a (ellenőrizendő) | Windows tűzfal: a Java engedélyezése magánhálózaton |
| Több telefonos / TV-s változat: Pörgő, Királykupa, Busz | 3 | A terv TV-t is jelöl hozzájuk; most csak egy telefonon mennek |
| Emojirejtvény több telefonon (saját rejtvény összerakása) | 3 | A böngésző emoji-megjelenítése nem megbízható |
| Fekete humor, Vörös zászló, Ország-város stb. egy telefonon | 3 | Egy telefonon a négy új játék megy: Egyetlen szó, Árnyalat, Tízes de…, Ki ismer jobban? |
| Profilkártya a Két igaz egy kamuban, a Körforgó beszélgetésben és a díjátadóban | 3 | Most a Blöffölő, a bingó és a Ki ismer jobban? használja |
| „Tízes, de…" döntő (kieséses ágrajz) | 3–4 | A Bajnokság építőkockájával együtt |
| 2c játékok végigjátszása valódi társasággal | 2c (ellenőrizendő) | Robotjátékosokkal mind a 27 végigfut; élőben csak Árnyalat, Gyorsabb kéz, bingó, kvíz, Ki ismer jobban? volt kipróbálva, azok is csak egy-egy körig |
| QR-olvasás az appból valódi telefonon | 2c (ellenőrizendő) | Emulátoron a Google-szkenner nem töltődik le, ott csak a hibaüzenet látszott |
| Hosszú listák a TV-n (sok játékosnál) | 2c (ellenőrizendő) | A TV nem görgethető; 4–6 játékosra van méretezve |
| Homlokra!: a döntés irányának ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Előre = talált, hátra = passz |
| Bomba: hang és rezgés ellenőrzése valódi telefonon | 1a (ellenőrizendő) | Emulátoron nem volt ellenőrizhető |
| Párbaj (Bang!-szerű) digitális változat | 5 | Addig kísérő mód |
| Távoli tartalomfrissítés app-kiadás nélkül | 3+ | Supabase / CDN |
| Nyilvánosan megosztható közösségi paklik | 4+ | Moderálás és jelentés kell hozzá |
| „Támogasd a fejlesztést" link | később | Az app ingyenes marad |

---

## 💡 4. Új ötletek (még nem döntöttünk róluk)

*(Ide kerül minden új ötlet, ami beszélgetés közben felmerül, amíg nem kerül be a tervbe.)*

- –
