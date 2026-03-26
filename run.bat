@echo off
echo ==========================================
echo        KHOI DONG DU AN CINEBOOK
echo ==========================================

echo [1/3] Tat cac tien trinh Java cu (neu co)...
taskkill /F /IM java.exe >nul 2>&1

echo [2/3] Thiet lap duong dan Maven...
set PATH=c:\FPT\tools\apache-maven-3.9.6\bin;%PATH%

echo [3/3] Dang chay du an Spring Boot (Vui long doi)...
mvn spring-boot:run

pause
