#!/bin/sh
# Build src + test vào out/ rồi chạy toàn bộ test (macOS/Linux). Cần JDK 17+.
cd "$(dirname "$0")" || exit 1
rm -rf out
javac -encoding UTF-8 -d out $(find src test -name "*.java") || { echo "BUILD FAILED"; exit 1; }
java -Djava.awt.headless=true -cp out AllTests
