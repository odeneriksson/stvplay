#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac -encoding UTF-8 -d "$tmp" app/src/main/java/se/stvplay/app/Program.java app/src/main/java/se/stvplay/app/SavedOrder.java tests/ProgramTest.java tests/SavedOrderTest.java app/src/main/java/se/stvplay/app/VideoQuality.java tests/VideoQualityTest.java app/src/main/java/se/stvplay/app/CensorRules.java tests/CensorRulesTest.java
java -ea -cp "$tmp" se.stvplay.app.ProgramTest
java -ea -cp "$tmp" se.stvplay.app.SavedOrderTest
java -ea -cp "$tmp" se.stvplay.app.VideoQualityTest
java -ea -cp "$tmp" se.stvplay.app.CensorRulesTest
