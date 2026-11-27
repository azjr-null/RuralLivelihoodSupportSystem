#!/bin/sh
# Compiles the project into the "out" folder (needs JDK 17+)
mkdir -p out
javac -d out $(find src -name "*.java") && echo "BUILD OK"
