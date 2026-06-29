@echo off
REM Build the CoJACK4J stream-like cognitive-parameter library.
REM Produces build\classes\ and build\lib\cojack4j-0.5.0.jar

setlocal
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot
set LIB=C:\Program Files (x86)\AOS\CoJACK.1.1.3-b100\lib
set CP=%LIB%\cojack.jar;%LIB%\jack.jar;%LIB%\log4j-1.2.16.jar;%LIB%\jcommon-1.0.10.jar;%LIB%\jfreechart-1.0.6.jar;%LIB%\swing-layout-1.0.1.jar

if exist build\classes rmdir /s /q build\classes
mkdir build\classes

echo Compiling...
"%JAVA_HOME%\bin\javac.exe" -d build\classes -cp "%CP%" src\cojack4j\*.java src\cojack4j\examples\*.java
if errorlevel 1 goto :error

echo Packaging jar (library only, excludes examples)...
if exist build\lib rmdir /s /q build\lib
mkdir build\lib
if exist build\stage rmdir /s /q build\stage
mkdir build\stage\cojack4j
copy /y build\classes\cojack4j\*.class build\stage\cojack4j\ >nul

> build\MANIFEST.MF echo Manifest-Version: 1.0
>> build\MANIFEST.MF echo Implementation-Title: CoJACK4J - stream-like cognitive parameter settings
>> build\MANIFEST.MF echo Implementation-Version: 0.5.0
>> build\MANIFEST.MF echo Built-Against: AOS CoJACK 1.1.3-b100
>> build\MANIFEST.MF echo Build-JDK: 21

"%JAVA_HOME%\bin\jar.exe" --create --file build\lib\cojack4j-0.5.0.jar --manifest build\MANIFEST.MF -C build\stage cojack4j
if errorlevel 1 goto :error

echo.
echo BUILD OK : build\lib\cojack4j-0.5.0.jar
goto :eof

:error
echo.
echo BUILD FAILED
exit /b 1
