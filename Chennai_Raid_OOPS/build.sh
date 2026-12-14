#!/usr/bin/env bash
set -e
rm -rf out
mkdir -p out
find src -name "*.java" -print0 | xargs -0 javac --release 17 -d out
java -cp out com.ridehailing.app.ChennaiRideApp
