#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
root=$PWD
version=8.9
zip_sha=d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab
jar_sha=498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17
verify_jar() {
    printf '%s  %s\n' "$jar_sha" "$1" | sha256sum -c -
}
if [ -f gradlew ] && [ -f gradlew.bat ] && [ -f gradle/wrapper/gradle-wrapper.jar ]; then
    verify_jar gradle/wrapper/gradle-wrapper.jar
    exit 0
fi
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
if command -v gradle >/dev/null && gradle --version | grep -q '^Gradle 8\.9$'; then
    executable=$(command -v gradle)
else
    curl --fail --location --silent --show-error --retry 3 \
        "https://services.gradle.org/distributions/gradle-${version}-bin.zip" -o "$work/gradle.zip"
    printf '%s  %s\n' "$zip_sha" "$work/gradle.zip" | sha256sum -c -
    unzip -q "$work/gradle.zip" -d "$work"
    executable="$work/gradle-${version}/bin/gradle"
fi
# Generate official launchers without loading Android plugins or requiring an SDK.
mkdir "$work/project"
printf "rootProject.name = 'wrapper-bootstrap'\n" > "$work/project/settings.gradle"
: > "$work/project/build.gradle"
"$executable" --no-daemon -p "$work/project" wrapper --gradle-version "$version" \
    --distribution-type bin --gradle-distribution-sha256-sum "$zip_sha"
verify_jar "$work/project/gradle/wrapper/gradle-wrapper.jar"
mkdir -p "$root/gradle/wrapper"
cp "$work/project/gradlew" "$work/project/gradlew.bat" "$root/"
cp "$work/project/gradle/wrapper/gradle-wrapper.jar" "$root/gradle/wrapper/"
cp "$work/project/gradle/wrapper/gradle-wrapper.properties" "$root/gradle/wrapper/"
chmod +x "$root/gradlew"
printf '\nGradle Wrapper %s skapad. Checka in gradlew, gradlew.bat och gradle/wrapper/.\n' "$version"
