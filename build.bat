@echo off
REM Builds the program, runs every unit test and makes measles-sim.jar (Windows).
setlocal enabledelayedexpansion
cd /d "%~dp0"
set CP=lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar
if exist build rmdir /s /q build
mkdir build\classes build\test-classes
dir /s /b src\main\java\*.java > build\main.txt
dir /s /b src\test\java\*.java > build\test.txt
javac --release 17 -d build\classes @build\main.txt || exit /b 1
javac --release 17 -cp build\classes;%CP% -d build\test-classes @build\test.txt || exit /b 1
set TESTS=
for /r src\test\java %%f in (*Test.java) do (
  set F=%%f
  set F=!F:%CD%\src\test\java\=!
  set F=!F:.java=!
  set F=!F:\=.!
  set TESTS=!TESTS! !F!
)
java -cp build\classes;build\test-classes;%CP% measles.testutil.TestReport %TESTS%
echo Main-Class: measles.ui.cli.Main> build\manifest.txt
jar cfm measles-sim.jar build\manifest.txt -C build\classes .
echo Built measles-sim.jar
