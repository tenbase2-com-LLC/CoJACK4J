@echo off
REM Run a CoJACK4J example.  Usage:  run-cojack4j.bat [ExampleClass]
REM   default example = QuickStart
REM   others: SentryApp  CognitiveStreamDemo  GuiDemo

setlocal
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.10.7-hotspot
set LIB=C:\Program Files (x86)\AOS\CoJACK.1.1.3-b100\lib
set CP=%LIB%\cojack.jar;%LIB%\jack.jar;%LIB%\log4j-1.2.16.jar;%LIB%\jcommon-1.0.10.jar;%LIB%\jfreechart-1.0.6.jar;%LIB%\swing-layout-1.0.1.jar

set EXAMPLE=%1
if "%EXAMPLE%"=="" set EXAMPLE=QuickStart

REM Build first if needed (project root '.' is on the classpath so data\cojack.xml resolves)
if not exist build\classes\cojack4j\Cognition.class call build-cojack4j.bat

echo Running cojack4j.examples.%EXAMPLE% ...
echo.
"%JAVA_HOME%\bin\java.exe" -cp "build\classes;.;%CP%" cojack4j.examples.%EXAMPLE%
