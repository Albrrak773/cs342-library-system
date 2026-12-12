#!/bin/sh
# Compile and run the Library system (Linux / macOS). Needs JDK 8 or newer.
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -d out src/*.java && java -cp "out:lib/sqlite-jdbc.jar" Main
