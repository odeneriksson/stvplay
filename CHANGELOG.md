# Changelog

## 0.1.10-alpha — 2026-12-02

- Censurverket (av som standard): lokal undertextbaserad ljudcensur med förhandslästa WebVTT-tidskoder för inspelade program och reaktiv reservmetod för andra textspår.
- Fem lägen: tystnad, pip, svordomsroulette, Ladugården och Fullständig urspårning. Medföljande syntetiska ljud; egna ord kan använda installerad lokal svensk talsyntes.
- Redigerbara ordlistor, tidsmarginal, TXT-import och begränsad import av uBlock Origins kosmetiska textfilter. Lokal dags- och totalräknare.
- Textning: permanent av/svenska/automatik, storlek, färg, bakgrund och placering (standardplacerade textremsor).
- Bild-knappen heter nu Meny och ger även åtkomst till textning och Censurverket under uppspelning.
- 34 nya Java-tester för ordmatchning, WebVTT och filterimport. Oförändrade Android-versionskrav och inga nya biblioteksberoenden.

## 0.1.9-alpha — 2026-12-02

- Bildkvalitet: automatiskt, högsta tillgängliga, 1080p, 720p, 576p, 480p eller 360p.
- Stödda videospår väljs efter upplösning och bithastighet; manuella val kan ändras under uppspelning.
- Valbar teknisk uppspelningsinformation med uppdatering varje sekund.
- Ny Bild-knapp i spelaren och snabbåtkomst med långt OK-tryck från dold kontrollpanel eller MENU/INFO där fjärrkontrollen stöder det.
- Kvalitetsläge och informationsruta sparas lokalt. Inga nya beroenden eller ändrade Android-versionskrav.

## 0.1.8-alpha — 2026-12-02

- Nya stvplay-startikoner och TV-banners i fem skärmdensiteter.
- Explicita ikon- och bannerdeklarationer för MainActivity; versionshöjning för att underlätta launcher-uppdatering.
- Oförändrat paketnamn och Android 9-stöd.

## 0.1.7-alpha — 2026-12-01

- Min lista: valbar manuell ordning, A–Ö, Ö–A samt nyast eller äldst publicerat.
- Flytta rader med fjärrkontrollen, spara med OK eller avbryt med Bakåt.
- Sorteringsläge och manuell ordning sparas lokalt; befintliga favoriter bevaras.
- About heter nu Om i gränssnittet; redigerbar text och tidigare sparade uppgifter bevaras.
- Avsluta-knapp i huvudvyn för att stänga appen och återgå till föregående skärm.

## 0.1.6-alpha — 2026-12-01

- Fem nya tidsgränser för automatisk döljning: 100, 200, 300, 400 och 500 ms.
- Tidigare sparade tidsgränser och standardvärdet 5 sekunder bevaras.

## 0.1.5-alpha — 2026-12-01

- Inställning för automatisk döljning av spelarkontroller: 2, 3, 5 (standard), 10, 15, 30, 60 sekunder eller aldrig.
- Pil nedåt åt höger i spelaren döljer kontrollpanelen direkt; uppåtpil från centrala uppspelningsknappar gör samma sak. OK eller en riktningsknapp visar kontrollerna igen.
- Hela kontrollpanelen döljs utan animering; inställningen sparas lokalt.

## 0.1.4-alpha — 2026-12-01

- Förberedelser för publicering av källkod på GitHub under GPL-3.0-only.
- Gradle 8.9 Wrapper-bootstrap med verifiering av officiella SHA-256-kontrollsummor.
- CI för test och debug-bygge vid push och pull request; signerad APK och SHA256SUMS vid versionstagg.
- Git-ignore, dokumentation om signering, separat säkerhetsinformation.
- Inga ändringar av uppspelning, svenska sökningen, About eller Androids versionskrav (minSdk 26, targetSdk 34).

## 0.1.3-alpha

- Svensk röstsökning (`sv-SE`) via Androids taligenkänning med tangentbord som reserv.

## 0.1.2-alpha

- About-dialog med lokalt redigerbar text och medföljande standardtext.

## 0.1.1-alpha

- Svenskt skärmtangentbord, sparad sökning och förbättrad navigering.
- Tog bort länkar till SVT Play-appen.

## 0.1.0-alpha

- Första versionen av den inofficiella Android TV-klienten med filter, favoriter, historik och inbyggd spelare.
