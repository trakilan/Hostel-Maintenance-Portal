#!/bin/sh
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src src/hostel/Main.java && java -cp out hostel.Main
