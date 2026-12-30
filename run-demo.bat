@echo off
cd /d "%~dp0"
echo Starting MyStore at http://localhost:8080
echo JDK 17 or later and Maven are required.
call mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
pause
