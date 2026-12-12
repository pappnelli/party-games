# Felhős telepítés és v1.0 kiadás

A kód és az automatika kész. Ami hátravan, ahhoz fiók, kulcs vagy jelszó kell, ezért ezeket te csinálod meg.
A webes felületek feliratai kicsit eltérhetnek az itt leírtaktól.

## A. Szerver a felhőben (Render, ingyenes csomag)

1. A szerver-image-et a CI építi és tölti fel (`ghcr.io/pappnelli/party-games-server`), már nyilvánosan letölthető.
2. **Render-fiók:** [render.com](https://render.com), belépés GitHubbal.
3. *New* → *Blueprint* → válaszd a `party-games` repót. A [render.yaml](../render.yaml) alapján létrejön a szolgáltatás
   (frankfurti régió, ingyenes csomag). Ha bankkártyát kér, állj meg, és szólj.
4. Ellenőrzés: a kapott cím végén `/health` → `ok`. A cím maga a böngészős kliens, `/tv` a TV-nézet.
5. **Automatikus frissítés:** a Renderen a szolgáltatás *Settings* → *Deploy Hook* értékét tedd be a GitHubon:
   repo *Settings* → *Secrets and variables* → *Actions* → `RENDER_DEPLOY_HOOK`.
6. **Kézi jóváhagyás élesítés előtt:** repo *Settings* → *Environments* → `production` → *Required reviewers* → te.
7. A cím `https://party-games-by-nelli.onrender.com`, már be van írva az appba.

Amit tudni kell az ingyenes csomagról (nem hivatalos források alapján, érdemes a Render oldalán ellenőrizni):

- 15 perc tétlenség után elalszik, az ébredés kb. 1 perc. Az app ilyenkor kiírja, hogy ébred, és vár.
- A havi adatforgalom korlátozott (kb. 5 GB). Egy első böngészős betöltés kb. 3,6 MB, utána gyorsítótárból jön.
- A szobák a memóriában élnek: újraindításkor (pl. frissítéskor) elvesznek. Játék közben ne élesíts.

Más szolgáltatóra is átvihető: a [Dockerfile](../Dockerfile) sima konténert ad, `PORT` a figyelt port,
`TRUST_PROXY=1` akkor kell, ha proxy áll előtte. **Egy példány** fusson, mert a szobák nincsenek megosztva.

## B. v1.0: aláírt APK a GitHubon

1. A repó mappájában futtasd: `.\release-key.cmd`. Jelszót kér, létrehozza a kulcsot a felhasználói mappádban
   (`party-games-release.keystore`), a tartalmát pedig a vágólapra teszi.
2. GitHub → repo *Settings* → *Secrets and variables* → *Actions* → két új titok:
   `SIGNING_KEYSTORE` (vágólap) és `SIGNING_PASSWORD` (a jelszavad).
3. **Mentsd el a kulcsfájlt és a jelszót** (jelszókezelő). Ha elvész, a meglévő telepítéseket nem lehet frissíteni.
4. A `v1.0.0` címke feltöltése indítja a kiadást (szólj, és megcsinálom):

```powershell
git tag v1.0.0; git push origin v1.0.0
```

Az APK a repó *Releases* oldalán jelenik meg. A telefonon [Obtainium](https://github.com/ImranR98/Obtainium)
app is figyelheti, így szól az új verzióról.

A most telefonon lévő tesztverziót egyszer **le kell törölni** a v1.0 előtt (más az aláírás), a beállítások elvesznek.

## C. Privát paklik (ha lesznek saját, nem nyilvános lapjaid)

Hozz létre egy privát repót, benne **az összes** pakli YAML-fájlját (induláskor a `content/sample` másolata).
A fő repóban: `CONTENT_REPO` változó (`felhasználó/repó`) és `CONTENT_TOKEN` titok (csak olvasási jogú
hozzáférési kulcs arra a repóra). A CI ekkor a privát paklikkal épít. Helyben a `content/private` mappa hat ugyanígy.

Figyelem: a kiadott APK-ból és a szerver-image-ből a lapok így is kiolvashatók, csak a forrásrepóban nincsenek benne.

## Kérdések frissítése app-kiadás nélkül

1. Módosítsd a pakli YAML-fájlját (`content/sample/`, vagy a privát tartalom-repó), akár a GitHub weboldalán.
2. Töltsd fel a `main` ágra. A CI ellenőrzi a paklit, és ha jó, kiteszi a szerverre. Ha a privát repóban módosítottál, itt az **Actions → CI → Run workflow** gombbal indítsd el.
3. Az app indításkor a háttérben letölti a megváltozott paklikat, és **a következő indítástól** azokkal játszik. Internet nélkül a meglévőkkel megy tovább.

Tudnivalók: a paklik a `https://<szerver>/decks/v1/` címen bárki számára olvashatók (ahogy az APK-ból is kiolvashatók). Új paklit vagy új játékot így nem lehet bevezetni, ahhoz app-kiadás kell. Ha a kártyák formátuma változna, a `v1` helyett új verziójú cím kell.
