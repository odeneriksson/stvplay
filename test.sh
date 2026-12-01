#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac -encoding UTF-8 -d "$tmp" app/src/main/java/se/stvplay/app/Program.java tests/ProgramTest.java
java -ea -cp "$tmp" se.stvplay.app.ProgramTest
