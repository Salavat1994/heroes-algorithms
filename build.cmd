@echo off
setlocal
cd /d "%~dp0"
set "LIB=libs\heroes_task_lib-1.0-SNAPSHOT.jar"
if not exist build\classes mkdir build\classes
if not exist build\tests mkdir build\tests
javac --release 17 -encoding UTF-8 -cp "%LIB%" -d build\classes src\programs\*.java || exit /b 1
jar --create --file build\obf.jar -C build\classes programs || exit /b 1
javac --release 17 -encoding UTF-8 -cp "%LIB%;build\obf.jar" -d build\tests test\HeroesTest.java || exit /b 1
java -cp "%LIB%;build\obf.jar;build\tests" HeroesTest || exit /b 1
copy /Y build\obf.jar obf.jar >nul || exit /b 1
echo OK: obf.jar
