#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
jar="${ZXING_TEST_JAR:-$out/zxing.jar}"
if [ ! -f "$jar" ]; then
    path=com/google/zxing/core/3.5.4/core-3.5.4.jar
    curl -fSsL --connect-timeout 8 --max-time 35 "https://maven-central.storage-download.googleapis.com/maven2/$path" -o "$jar" ||
        curl -fSsL --connect-timeout 8 --max-time 35 "https://repo.maven.apache.org/maven2/$path" -o "$jar"
fi
printf '%s  %s\n' 71de5d89341b5fcf5dd89da7f44e84d825d0e084cdf3ec77c9abe26b0f0ceb13 "$jar" | sha256sum -c
javac -cp "$jar" -d "$out" app/src/main/java/com/jerry/pet/ScreenshotQr.java tests/ScreenshotQrTest.java
java -cp "$jar:$out" com.jerry.pet.ScreenshotQrTest
