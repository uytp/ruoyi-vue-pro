INSTALL=r'''@echo off
cd /d "%~dp0"
set "BASE=%~dp0"
set "BASE=%BASE:\=/%"
if exist "data\.installed" goto already
echo [1/4] Writing database config...
> runtime\my.ini echo [mysqld]
>> runtime\my.ini echo basedir=%BASE%runtime/mysql
>> runtime\my.ini echo datadir=%BASE%data/mysql
>> runtime\my.ini echo port=3306
>> runtime\my.ini echo bind-address=127.0.0.1
>> runtime\my.ini echo character-set-server=utf8mb4
>> runtime\my.ini echo collation-server=utf8mb4_unicode_ci
>> runtime\my.ini echo default-time-zone='+08:00'
>> runtime\my.ini echo max_allowed_packet=64M
>> runtime\my.ini echo [client]
>> runtime\my.ini echo port=3306
>> runtime\my.ini echo default-character-set=utf8mb4
echo [2/4] Initializing database, about 1 minute...
if exist "data\mysql" rmdir /s /q "data\mysql"
runtime\mysql\bin\mysqld.exe --defaults-file="%~dp0runtime\my.ini" --initialize-insecure --console > logs\mysql-init.log 2>&1
if errorlevel 1 goto initfail
start "TYCW-DB" /min runtime\mysql\bin\mysqld.exe --defaults-file="%~dp0runtime\my.ini" --console
echo Waiting for database...
:waitdb
timeout /t 2 /nobreak >nul
runtime\mysql\bin\mysqladmin.exe -h127.0.0.1 -uroot ping >nul 2>&1
if errorlevel 1 goto waitdb
echo [3/4] Importing data...
runtime\mysql\bin\mysql.exe -h127.0.0.1 -uroot -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '123456';"
runtime\mysql\bin\mysql.exe -h127.0.0.1 -uroot -p123456 --default-character-set=utf8mb4 < db\init.sql
if errorlevel 1 goto importfail
runtime\mysql\bin\mysqladmin.exe -h127.0.0.1 -uroot -p123456 shutdown >nul 2>&1
echo ok> data\.installed
echo [4/4] INSTALL OK. Now run 2-start.bat
goto end
:already
echo Already installed. Run 2-start.bat
goto end
:initfail
echo ERROR: database init failed, see logs\mysql-init.log
goto end
:importfail
echo ERROR: data import failed
:end
pause
'''
START=r'''@echo off
cd /d "%~dp0"
if not exist "data\.installed" goto notinstalled
echo Starting database...
start "TYCW-DB" /min runtime\mysql\bin\mysqld.exe --defaults-file="%~dp0runtime\my.ini" --console
echo Starting cache...
start "TYCW-Redis" /min /d "%~dp0runtime\redis" "%~dp0runtime\redis\redis-server.exe" --port 6379 --bind 127.0.0.1
:waitdb
timeout /t 2 /nobreak >nul
runtime\mysql\bin\mysqladmin.exe -h127.0.0.1 -uroot -p123456 ping >nul 2>&1
if errorlevel 1 goto waitdb
echo Starting server, about 30 seconds...
start "TYCW-Server" /min cmd /c ""%~dp0runtime\jdk\bin\java.exe" -Xms512m -Xmx1024m -Dfile.encoding=UTF-8 -jar "%~dp0app\server.jar" --spring.profiles.active=local > "%~dp0logs\server.log" 2>&1"
echo Starting web...
start "TYCW-Web" /min /d "%~dp0runtime\nginx" "%~dp0runtime\nginx\nginx.exe"
:waitapp
timeout /t 3 /nobreak >nul
curl.exe -s -o nul http://127.0.0.1:48080/admin-api/system/auth/login
if errorlevel 1 goto waitapp
echo.
echo STARTED. Open http://localhost:8090   user: admin   password: admin123
start http://localhost:8090
goto end
:notinstalled
echo Please run 1-install.bat first
:end
pause
'''
STOP=r'''@echo off
cd /d "%~dp0runtime\nginx"
nginx.exe -s stop >nul 2>&1
cd /d "%~dp0"
powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"name='java.exe'\" | Where-Object { $_.CommandLine -like '*server.jar*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }"
runtime\mysql\bin\mysqladmin.exe -h127.0.0.1 -uroot -p123456 shutdown >nul 2>&1
powershell -NoProfile -Command "Get-Process redis-server -ErrorAction SilentlyContinue | Where-Object { $_.Path -like '*runtime*redis*' } | Stop-Process -Force"
echo STOPPED.
timeout /t 2 >nul
'''
