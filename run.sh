#!/bin/sh
# Launches the Swing desktop app. Use "./run.sh --demo" for console tests, "./run.sh --server" for the report server.
[ -d out ] || ./build.sh
java -ea -cp out rlsms.Main "$@"
