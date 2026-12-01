# Publicering på GitHub

## Första uppladdningen

Skapa ett tomt repo `odeneriksson/stvplay` (utan README, licens eller .gitignore). Kör i projektkatalogen på Fedora med JDK 17 och dina befintliga SDK-verktyg:

```bash
./bootstrap-wrapper.sh
./test.sh
git init -b main
git add .
git status
git diff --cached --stat
git commit -m 'Initial public source: stvplay 0.1.4-alpha'
git remote add origin git@github.com:odeneriksson/stvplay.git
git push -u origin main
```

Om repot redan har commits: klona det, kopiera in uppdaterade projektfiler utan att ersätta `.git`, och använd vanlig commit/push i stället. Force-pusha inte. Wrapper-filerna genereras med Gradle 8.9 och den officiella JAR-kontrollsumman verifieras. Checka in `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` och `.properties`. Inga privata nycklar eller lokala inställningar ska checkas in.

Vid push/pull request: öppna **Actions → Build stvplay**. Ett lyckat bygge ger en debug-APK under Artifacts. Dessa APK:er har inte permanent signatur och är avsedda för test.

## Permanent signering för Releases (en gång)

Skapa en ny privat nyckel utanför projektet. Förvara en säkerhetskopia offline. Förlorad nyckel innebär att installerade APK:er inte kan uppdateras med samma signatur.

```bash
mkdir -p "$HOME/.local/share/stvplay-signing"
chmod 700 "$HOME/.local/share/stvplay-signing"
keytool -genkeypair -v -keystore "$HOME/.local/share/stvplay-signing/release.p12" \
  -storetype PKCS12 -alias stvplay -keyalg RSA -keysize 2048 -validity 10000
chmod 600 "$HOME/.local/share/stvplay-signing/release.p12"
```

För PKCS12 används normalt samma lösenord för lagret och nyckeln. Installera GitHub CLI (`sudo dnf install gh`) och autentisera om behövs (`gh auth login`). Sätt följande repository secrets via CLI, eller Settings → Secrets and variables → Actions → New repository secret:

```bash
base64 -w0 "$HOME/.local/share/stvplay-signing/release.p12" | gh secret set STVPLAY_KEYSTORE_BASE64
printf '%s' stvplay | gh secret set STVPLAY_KEY_ALIAS
gh secret set STVPLAY_KEYSTORE_PASSWORD
gh secret set STVPLAY_KEY_PASSWORD
```

De två sista kommandona ber om lösenord. Base64 är inte kryptering: lägg aldrig värdet i en fil som pushas. Tillåt inte obetrodda personer att ändra release-workflowen eller skapa releasetaggar. Säkerhetsgranska Actions och beroenden före publik distribution.

**Befintlig installation på Android 9:** Dina lokala debug-byggen signerades med en annan nyckel (vanligen `~/.android/debug.keystore`). Byter du till den nya permanenta nyckeln måste debug-appen normalt avinstalleras en gång; det raderar historik, favoriter och inställningar. Gör det först efter att du verifierat och valt att byta till den signerade versionen. För att fortsätta bevara lokala data kan du istället fortsätta bygga debug-APK lokalt på Fedora med samma debug-keystore. Återanvänd inte standard-debugnyckeln som publik release-nyckel.

## Publicera första APK:n

Granska licenser och NOTICE för appens fullständiga beroendeträd (se THIRD_PARTY.md). Kontrollera att Actions-bygget har lyckats och att de fyra hemligheterna finns. Tagga sedan rätt commit:

```bash
git tag -a v0.1.4-alpha -m 'stvplay 0.1.4-alpha'
git push origin v0.1.4-alpha
```

Workflowen kontrollerar att taggen matchar versionName i app/build.gradle, bygger en osignerad release-APK, zipalignar den, signerar med den privata nyckeln, verifierar signaturen och publicerar APK + SHA256SUMS på Releases. Alpha-taggar blir prereleases. Utan hemligheter eller vid byggfel skapas ingen release. Om en release redan finns med samma tagg skriver workflowen inte över den.

På Fedora, efter nedladdning av APK och SHA256SUMS från samma release:

```bash
sha256sum -c SHA256SUMS
adb install -r stvplay-0.1.4-alpha.apk
```

## Nästa version

Öka både `versionCode` och `versionName` i `app/build.gradle`, uppdatera CHANGELOG.md, testa, committa, pusha, och tagga med samma versionName prefixed med `v`. En vanlig push bygger en test-APK; en tagg skapar en release om alla kontroller lyckas. Använd samma signeringsnyckel för framtida releases.
