# stvplay

![Build stvplay](https://github.com/odeneriksson/stvplay/actions/workflows/build.yml/badge.svg)

**Aktuell utvecklingsversion: 0.1.4-alpha** · Android 8.0+ · GPL-3.0-only

[Versionshistorik](CHANGELOG.md) · [GitHub och signering](GITHUB.md) · [Licens](LICENSE)

När den första signerade versionen publicerats finns den under [GitHub Releases](https://github.com/odeneriksson/stvplay/releases).

Inofficiell, fristående Android TV- och Android-klient för SVT Play. Ingen koppling till SVT. stvplay är ett utvecklingsprojekt, inte en färdig eller verifierad ersättare för SVT Play.

## Det som finns i källkoden

- Mörkt, kompakt listgränssnitt med fokusmarkeringar för fjärrkontroll; även mobil layout.
- Nytt, Snart borta, A–Ö, kategorier, direktkanaler och SVT-sökning. Senaste- och utgående-listor följer SVT:s respektive urval, inte ett fullständigt katalogindex.
- Filtrera aktuell lista med flera sökord. Lokal sökning i titel, beskrivning, serie och tillgänglig kategori.
- Dölj program eller serier; återställ från Dolda. Filtrera bort nyckelord (kommaavgränsade).
- Min lista, Sedda, visa osedda, lokal lagring mellan starter.
- Media3/ExoPlayer med HLS, DASH, MP4, stöd för separata WebVTT-texter, automatisk sparning av avspelningsposition och markering som sedd vid slutet av ett program.
- Startikon och Android TV-banner för Android TV/Google TV och kompatibla alternativa launchers.
- Eget svenskt skärmtangentbord med Å, Ä och Ö för sökning, listfilter och blockerade ord. Ingen extern SVT-app öppnas. Sökfrågan sparas lokalt, uppdatering upprepar sökningen och sökresultat visar även sedda avsnitt som standard.
- Ingen egen server, inga konton, ingen egen telemetri, inga annonsbibliotek. Vid vanlig användning görs nätanrop till SVT och de leverantörer SVT:s videolänkar pekar på. Vid röstsökning kan TV:ns taligenkänning använda sin egen nättjänst. Lokal data lagras i Android SharedPreferences; inte SQLite i denna version.

## Röstsökning på svenska

Välj **Sök → Sök med rösten** med fjärrkontrollen och säg ett programnamn eller sökord. När talet har tolkats startar sökningen automatiskt. Vid fel eller avbrott finns det svenska skärmtangentbordet kvar. Taligenkänningen begär `sv-SE` men den installerade tjänsten styr det faktiska språkstödet och eventuell nätanvändning. Androids röstdialog används i första hand; om den saknas försöker appen använda Androids taligenkänningstjänst direkt och begär vid behov mikrofonbehörighet. Mikrofonen är inte ett installationskrav. Ingen egen ljudinspelning, ingen egen talserver och ingen ny tredjepartsbibliotek. Fjärrkontrollens globala mikrofonknapp styrs av TV:ns system och är inte övertagen av stvplay.

## Egen About-text

Knappen **About** finns i appens övre högra hörn. Välj **Redigera** för att ändra texten med det svenska skärmtangentbordet (stora/små bokstäver via Aa, radbrytning via Ny rad). Texten lagras lokalt, även efter omstart och uppdatering med samma signeringsnyckel. **Återställ** återgår till den medföljande texten efter bekräftelse.

Ändra `app/src/main/assets/about.txt` (UTF-8) före bygget för att bestämma standardtexten i APK-filen. Om About redan har redigerats på TV:n behöver du välja Återställ för att se en ny standardtext. Versionsnumret visas separat och hämtas från APK:n.

## Bygg på Fedora / Linux

Förutsätter Android Studio eller Android SDK command-line tools, Android SDK Platform 35, Build Tools 35.0.0, JDK 17 samt curl/unzip om Gradle 8.9 inte redan finns. `./bootstrap-wrapper.sh` genererar de officiella Wrapper-filerna med verifierade kontrollsummor för Gradle 8.9; `./build.sh` gör detta automatiskt om det behövs. Gradle hämtar Android Gradle Plugin 8.7.3, Media3 1.5.1 och jsoup 1.18.3 från deras ordinarie paketkällor. Dessa är valda kompatibilitetsversioner, inte ett påstående om att de är de senaste.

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

Alternativ: kör först `./bootstrap-wrapper.sh` och öppna katalogen i Android Studio. GitHub Actions bygger debug-APK vid push eller pull request och publicerar en signerad release när du pushar en versionstagg och signeringshemligheterna är konfigurerade. Se [GITHUB.md](GITHUB.md). Inget har laddats upp till GitHub automatiskt.

## Installera på Android TV

Aktivera utvecklaralternativ och trådlös felsökning på TV:n. Om TV:n stöder nyare trådlös ADB-parning används `adb pair TV-IP:PORT` och sedan `adb connect TV-IP:PORT` (portarna visas på TV:n). Äldre enheter använder ofta `adb connect TV-IP:5555` efter att nätverksfelsökning aktiverats. Använd endast ett betrott lokalt nät.

```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n se.stvplay.app/.MainActivity
```

Stäng gärna av nätverksfelsökning efter installation. Android 8.0/API 26 eller nyare krävs. Debug-APK:n ska endast användas för egen testning.

## Teststatus och begränsningar

- `./test.sh` kör 7 rena Java-assertioner för sökning, skiftlägeshantering samt blockering av ord, serie och program. De har passerat i leveransmiljön.
- Version 0.1.0-alpha har byggts och startats på användarens Android 9-TV. Version 0.1.4-alpha är inte Android-kompilerad eller testad på TV i leveransmiljön; Android SDK och Gradle saknas här. CI och Wrapper-bootstrap har inte körts med nätåtkomst här. SVT:s API-adapter är oförändrad.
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
