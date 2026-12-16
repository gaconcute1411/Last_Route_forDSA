#!/bin/sh
# Build src vào out/ rồi mở game (macOS/Linux). Tham số 1 (tùy chọn): seed. Cần JDK 17+.
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java") || { echo "BUILD FAILED"; exit 1; }
java -cp "out:." ui.GameWindow "$@"
