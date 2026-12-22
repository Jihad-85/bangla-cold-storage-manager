#!/bin/bash
# Starts Himagar on Mac / Linux. In a terminal, from this folder:  ./run.sh
# It compiles every .java file together, then opens the app.
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java") || exit 1
cp -r src/main/resources/* out/
java -cp out com.himagar.ui.HimagarApp
