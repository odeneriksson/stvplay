# stvplay

![Build stvplay](https://github.com/odeneriksson/stvplay/actions/workflows/build.yml/badge.svg)

**Aktuell utvecklingsversion: 0.1.10-alpha** · Android 8.0+ · GPL-3.0-only

[Versionshistorik](CHANGELOG.md) · [Licens](LICENSE)

Signerade versioner finns under [GitHub Releases](https://github.com/odeneriksson/stvplay/releases).

Inofficiell, fristående Android TV- och Android-klient för SVT Play. Ingen koppling till SVT. stvplay är ett utvecklingsprojekt, inte en färdig eller verifierad ersättare för SVT Play.

## Det som finns i källkoden

- Mörkt, kompakt listgränssnitt med fokusmarkeringar för fjärrkontroll; även mobil layout.
- Nytt, Snart borta, A–Ö, kategorier, direktkanaler och SVT-sökning. Senaste- och utgående-listor följer SVT:s respektive urval, inte ett fullständigt katalogindex.
- Filtrera aktuell lista med flera sökord. Lokal sökning i titel, beskrivning, serie och tillgänglig kategori.
- Dölj program eller serier; återställ från Dolda. Filtrera bort nyckelord (kommaavgränsade).
- Min lista, Sedda, visa osedda, lokal lagring mellan starter.
- Media3/ExoPlayer med HLS, DASH, MP4, stöd för separata WebVTT-texter, automatisk sparning av avspelningsposition och markering som sedd vid slutet av ett program.
- Densitetsanpassade startikoner och Android TV-banners i mipmap-resurser, deklarerade för både appen och startaktiviteten.
- Eget svenskt skärmtangentbord med Å, Ä och Ö för sökning, listfilter och blockerade ord. Ingen extern SVT-app öppnas. Sökfrågan sparas lokalt, uppdatering upprepar sökningen och sökresultat visar även sedda avsnitt som standard.
- Ingen egen server, inga konton, ingen egen telemetri, inga annonsbibliotek. Vid vanlig användning görs nätanrop till SVT och de leverantörer SVT:s videolänkar pekar på. Vid röstsökning kan TV:ns taligenkänning använda sin egen nättjänst. Lokal data lagras i Android SharedPreferences; inte SQLite i denna version.

## Sortera och flytta i Min lista

Välj **Sortera** i Min lista för manuell ordning, A–Ö (standard), Ö–A, nyast eller äldst publicerat. Program utan känt publiceringsdatum hamnar sist. Sorteringsläget sparas lokalt. För att flytta ett program, välj raden och sedan **Flytta rad**. Uppåt/nedåt flyttar programmet; OK sparar och Bakåt avbryter. Flyttningen utgår från hela listan i aktuell sorteringsordning, även om listan är filtrerad. När du sparar växlar appen till manuell ordning. Om du bara växlar sorteringsläge bevaras den manuella ordningen. Nya favoriter läggs sist i den manuella ordningen.

## Spelarkontroller

Välj **Inställningar → Dölj spelarkontroller efter** i huvudvyn för att bestämma när kontrollerna ska döljas automatiskt: 100, 200, 300, 400 eller 500 ms; 2, 3, 5 (standard), 10, 15, 30 eller 60 sekunder; eller aldrig. De kortaste tiderna kan göra det svårt att navigera mellan kontrollerna med fjärrkontrollen. Tiden gäller även vid paus. Valet sparas lokalt. Välj pilen ↘ i spelarens nedre knapprad, eller tryck uppåt från de centrala uppspelningsknapparna, för att dölja panelen direkt. OK eller en riktningsknapp visar kontrollerna igen. Bakåt lämnar fortfarande spelaren.

## Bildkvalitet och uppspelningsinformation

Välj **Inställningar → Bildkvalitet** i huvudvyn eller **Meny** i spelarens nedre knapprad. Med dolda kontroller kan du även hålla inne OK tills fjärrkontrollen skickar en upprepning och sedan släppa knappen; MENU eller INFO fungerar om fjärrkontrollen har dessa knappar och Android skickar dem till appen.

- **Automatisk** (standard): Media3:s adaptiva kvalitetsval.
- **Högsta tillgängliga kvalitet**: högsta upplösning bland stödda videospår i den valda strömmen; vid samma upplösning prioriteras högre bithastighet.
- **1080p, 720p, 576p, 480p eller 360p**: välj bästa stödda upplösning upp till målet, annars lägsta stödda upplösning ovanför målet. Om upplösningar saknas i metadata används automatiskt val när ett specifikt mål har valts.

Manuella val låser videospåret och kan orsaka buffring om nätet inte räcker till. Ljud och undertexter påverkas inte av kvalitetsvalet. Kvalitetsvalet sparas lokalt och kan ändras under pågående uppspelning, utan att öppna programmet på nytt. En kort övergång kan uppstå. SVT:s källmaterial och enhetens avkodarstöd avgör vilken kvalitet som är möjlig.

**Teknisk uppspelningsinformation** (av som standard) visar upplösning, bildfrekvens enligt formatet, deklarerad bithastighet för videospåret (inte uppmätt nätverkshastighet), MIME-format, protokoll, buffert, tappade bildrutor enligt avkodarens räknare och aktuellt kvalitetsläge. Informationen uppdateras varje sekund och ligger kvar även när spelarkontrollerna döljs, tills den stängs av i spelarmenyn. Saknade värden visas som streck.

## Textning

Välj **Inställningar → Textning** eller **Meny → Textning** under uppspelning. Lägena är Alltid av, Svenska när tillgängligt och Automatisk (standard). Alla val sparas lokalt. Textstorlek, vit/gul färg, bakgrund och nedre marginal kan ställas in. Uttryckligen positionssatta undertexter kan fortfarande behålla sin källplacering. När Censurverket är på används ett svenskt/odefinierat textspår om det finns, även med visningen avstängd; i automatiskt läge kan detta ge synlig textning. Alltid av döljer alltid textningen.

## Censurverket (experimentellt)

**Inställningar → Censurverket**. Funktionen är av som standard och påverkar inte vanliga visningar förrän den aktiveras. Den ändrar inte SVT:s material, utan tystar spelaren lokalt och kan spela ett kort ersättningsljud.

- **Public service – tystnad**: hela matchande undertextintervallet tystas.
- **Censurpip**: ett kort pip, följt av tystnad under resten av intervallet.
- **Svordomsroulette**: välj slumpmässigt bland redigerbara ersättningsord. Sex medföljande syntetiska svenska ordklipp; egna ord kräver en installerad lokal svensk Android-röst, annars används pip.
- **Ladugården**: slumpmässigt syntetiskt ko-, gris- eller getliknande ljud.
- **Fullständig urspårning**: slumpmässigt val mellan de fyra andra lägena.

Förbjudna ord och uttryck skrivs ett per rad, matchas skiftlägesokänsligt och med ordgränser. Ordlistan kan kompletteras med appens befintliga programfilter eller importeras via Androids filväljare (UTF-8 TXT, högst 1 MB). uBlock-importen stöder bokstavliga `:has-text`/`:contains` och enkla regexalternativ med `|`, inklusive en omslutande grupp och enkel `\s+`. Avancerade regex-, CSS-, nätverks- och undantagsregler är inte översättbara och ignoreras. Granska importen. Ingen extern filterserver krävs.

Inspelade program med separata WebVTT-filer kan förhandsläsas före uppspelning (svenskt spår prioriteras). Överlappande censurintervall slås samman och en valbar marginal läggs till före/efter. Tidskodsfiler med `X-TIMESTAMP-MAP` förhandsläses inte eftersom de kan använda en annan tidsbas. Vid avsaknad av förhandsläsbara tidskoder (bl.a. direktkanaler) används textremsor som ExoPlayer levererar i realtid. Den metoden har ingen säker förmarginal och kan missa början av ett uttryck eller hela uttryck som inte textas. En matchande realtidsremsa tystas maximalt åtta sekunder om ingen ny cue kommer; när den försvinner tillämpas eftermarginalen. Censur kan omfatta hela meningar, missa fraser som delas mellan separata textremsor och vara osynkroniserad med talet. Hårdkodad text i bilden analyseras inte. Ingen taligenkänning av programljudet ingår.

Ljudläget, marginalen och på/av kan ändras även från spelarmenyn. Ljudvolymen återställs när censurintervallet slutar, vid avstängning och när spelaren stängs. Räknaren visar censurerade uppspelningstillfällen, inte exakt antal ord. Med teknisk uppspelningsinformation aktiverad visas aktuell censurmetod och dagsräknare. All analys och ersättningsljud sker på enheten (hämtning av textfiler från SVT:s angivna länkar); inga nya servrar, konton eller biblioteksberoenden krävs. Bundlade WAV-filer genererades med eSpeak (svensk syntetisk röst) respektive enkel ljudsyntes, inte verkliga djurinspelningar.

## Röstsökning på svenska

Välj **Sök → Sök med rösten** med fjärrkontrollen och säg ett programnamn eller sökord. När talet har tolkats startar sökningen automatiskt. Vid fel eller avbrott finns det svenska skärmtangentbordet kvar. Taligenkänningen begär `sv-SE` men den installerade tjänsten styr det faktiska språkstödet och eventuell nätanvändning. Androids röstdialog används i första hand; om den saknas försöker appen använda Androids taligenkänningstjänst direkt och begär vid behov mikrofonbehörighet. Mikrofonen är inte ett installationskrav. Ingen egen ljudinspelning, ingen egen talserver och ingen ny tredjepartsbibliotek. Fjärrkontrollens globala mikrofonknapp styrs av TV:ns system och är inte övertagen av stvplay.

## Om och Avsluta

Knappen **Om** finns i appens övre högra hörn. Välj **Redigera** för att ändra texten med det svenska skärmtangentbordet (stora/små bokstäver via Aa, radbrytning via Ny rad). Texten lagras lokalt, även efter omstart och uppdatering med samma signeringsnyckel. **Återställ** återgår till den medföljande texten efter bekräftelse.

Ändra `app/src/main/assets/about.txt` (UTF-8) före bygget för att bestämma standardtexten i APK-filen. Om informationen redan har redigerats på TV:n behöver du välja Återställ för att se en ny standardtext. Versionsnumret visas separat och hämtas från APK:n.

Knappen **Avsluta** stänger appens aktivitet och tar bort den från listan över senaste appar. När appen startats från TV:ns launcher återgår du dit. Favoriter, historik och inställningar bevaras.

## Bygg på Fedora / Linux

Förutsätter Android Studio eller Android SDK command-line tools, Android SDK Platform 35, Build Tools 35.0.0 och JDK 17. Gradle Wrapper ingår i repot och hämtar Gradle 8.9 vid behov. Gradle hämtar Android Gradle Plugin 8.7.3, Media3 1.5.1 och jsoup 1.18.3 från deras ordinarie paketkällor.

```bash
sudo dnf install java-17-openjdk-devel android-tools unzip curl
# Installera Android SDK om det inte redan finns.
# https://developer.android.com/studio
# https://gradle.org/releases/
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
# Använd din faktiska SDK-sökväg och JDK 17-installation (t.ex. /opt/jdk17 på FC45).
sdkmanager --licenses
sdkmanager 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
./build.sh
```

Färdig debug-APK vid lyckat bygge: `app/build/outputs/apk/debug/app-debug.apk`.

Alternativ: öppna projektkatalogen i Android Studio. GitHub Actions bygger debug-APK vid push eller pull request och publicerar en signerad release när en versionstagg pushas och signeringshemligheterna är konfigurerade.

## Installera på Android TV

Aktivera utvecklaralternativ och trådlös felsökning på TV:n. Om TV:n stöder nyare trådlös ADB-parning används `adb pair TV-IP:PORT` och sedan `adb connect TV-IP:PORT` (portarna visas på TV:n). Äldre enheter använder ofta `adb connect TV-IP:5555` efter att nätverksfelsökning aktiverats. Använd endast ett betrott lokalt nät.

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n se.stvplay.app/.MainActivity
```

Stäng gärna av nätverksfelsökning efter installation. Android 8.0/API 26 eller nyare krävs. Debug-APK:n ska endast användas för egen testning.

## Teststatus och begränsningar

- `./test.sh` kör 7 filtertester, 16 sorterings- och flyttester, 22 bildkvalitetstester samt 34 censurtester som rena Java-assertioner.
- Versionerna 0.1.0-alpha och 0.1.4-alpha har provkörts på en Android 9-TV. 0.1.8-alpha har byggts via GitHub Actions och publicerats som signerad release. Fullständig Android-kompilering och TV-test av 0.1.10-alpha återstår. SVT:s API-adapter är oförändrad sedan 0.1.4-alpha.
- Inga geografiska spärrar, ålders- eller andra åtkomstkontroller kringgås. DRM-uppspelning implementeras inte. Vid rättighetsfel visas ett felmeddelande.
- Utgångsdatum, publiceringstid, beskrivning, kategori och seriens namn visas/används där API:t levererar dessa fält. Saknade metadata uppfinns inte. Ingen garanti om att senaste-listan täcker hela SVT-utbudet.
- Stabil identitet för ett avsnitt mellan olika katalogvyer kan kräva ytterligare API-normalisering; serieblockering matchar normaliserat serienamn. Kategoriblockering via ord är begränsad till de metadata som levererats.
- Fallback från A–Ö och sökning läser faktiskt länkade program på SVT:s webbplats, men kan vara ofullständig. Katalogens cache är inte en offline-videofunktion.
- Ingen automatisk programbevakning, Ollama-integration, fullständig undertext-/tillgänglighetshantering, användarstyrd startsida eller avancerad kategorifiltrering i denna alpha. Fungerande API- och TV-test är nästa prioritet.

## Tekniska referenser

- https://github.com/kodi-svtplay/xbmc-svtplay/blob/krypton/resources/lib/api/graphql.py — offentligt dokumenterade GraphQL-operationer och identifierare. De hårdkodade hashvärdena i SvtApi.java är kompatibilitetsförsök och kan vara föråldrade. Koden här är separat Java-implementation.
- https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/svt.py — video-API, serieuppslag, metadata.
- https://github.com/streamlink/streamlink/blob/master/src/streamlink/plugins/svtplay.py — kanalidentifierare och videoreferenser.

stvplay hämtar innehåll direkt från SVT, utan att lagra eller distribuera själva videomaterialet.

## Licens

Appens egen källkod licensieras under GNU General Public License v3.0 only ([LICENSE](LICENSE)). Se [THIRD_PARTY.md](THIRD_PARTY.md) för tredjepartskomponenter och återstående licensgranskning. SVT:s programinnehåll omfattas inte av appens licens.
