#!/usr/bin/env bash
# Builds the program, runs every unit test and makes measles-sim.jar.
# Needs only a JDK (17 or newer). JUnit 4 is in lib/.
set -e
cd "$(dirname "$0")"
CP="lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar"
rm -rf build && mkdir -p build/classes build/test-classes
javac --release 17 -Xlint:all -d build/classes $(find src/main/java -name "*.java")
javac --release 17 -cp "build/classes:$CP" -d build/test-classes $(find src/test/java -name "*.java")
TESTS=$(cd src/test/java && find . -name "*Test.java" | sed 's|^\./||; s|\.java$||; s|/|.|g' | sort)
java -cp "build/classes:build/test-classes:$CP" measles.testutil.TestReport $TESTS
printf 'Main-Class: measles.ui.cli.Main\n' > build/manifest.txt
jar cfm measles-sim.jar build/manifest.txt -C build/classes .
echo "Built measles-sim.jar"
