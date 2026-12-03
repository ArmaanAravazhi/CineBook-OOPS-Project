#!/bin/sh
mkdir -p out
javac -d out $(find src -name '*.java') && echo "Build OK -> out/"
