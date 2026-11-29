@echo off
setlocal
cd /d "%~dp0"
if not exist data mkdir data
if not exist data\jwt-secret.txt powershell -NoProfile -Command "$b=New-Object byte[] 64; $r=[System.Security.Cryptography.RandomNumberGenerator]::Create(); $r.GetBytes($b); $r.Dispose(); [IO.File]::WriteAllText('data/jwt-secret.txt', [Convert]::ToBase64String($b))"
set /p GRANO_JWT_SECRET=<data\jwt-secret.txt

where docker >nul 2>nul
if errorlevel 1 (
  echo No encuentro Docker. Abre Docker Desktop y vuelve a intentarlo.
  pause
  exit /b 1
)
docker compose up -d --wait
if errorlevel 1 (
  echo No se pudo iniciar PostgreSQL.
  pause
  exit /b 1
)
if exist "%ProgramFiles%\Java\jdk-17\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Java\jdk-17"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where mvn >nul 2>nul
if errorlevel 1 (
  echo Instala Maven y configura Java 17.
  pause
  exit /b 1
)
call mvn -q -DskipTests package
if errorlevel 1 (
  echo No se pudieron compilar las APIs.
  pause
  exit /b 1
)
start "Grano general 8080" /D "%~dp0" java -jar general\target\grano-general-0.1.0-exec.jar --spring.profiles.active=postgres,distribuido --grano.api=general --server.port=8080
powershell -NoProfile -Command "$limite=(Get-Date).AddSeconds(60); do { try { $r=Invoke-WebRequest 'http://127.0.0.1:8080/api/auth/csrf' -TimeoutSec 2; if ($r.StatusCode -eq 200) { exit 0 } } catch {}; Start-Sleep 2 } while ((Get-Date) -lt $limite); exit 1"
if errorlevel 1 (
  echo La API general no inicio en 8080.
  pause
  exit /b 1
)
start "Grano productos 8081" /D "%~dp0" java -jar productos\target\grano-productos-0.1.0-exec.jar --spring.profiles.active=postgres,distribuido --grano.api=productos --spring.jpa.hibernate.ddl-auto=none --grano.cuentas-demo.enabled=false
start "Grano clientes 8082" /D "%~dp0" java -jar clientes\target\grano-clientes-0.1.0-exec.jar --spring.profiles.active=postgres,distribuido --grano.api=clientes --spring.jpa.hibernate.ddl-auto=none --grano.cuentas-demo.enabled=false
start "Grano pedidos 8083" /D "%~dp0" java -jar pedidos\target\grano-pedidos-0.1.0-exec.jar --spring.profiles.active=postgres,distribuido --grano.api=pedidos --spring.jpa.hibernate.ddl-auto=none --grano.cuentas-demo.enabled=false
echo Esperando que respondan las tres APIs...
powershell -NoProfile -Command "$puertos=@(8081,8082,8083); foreach($p in $puertos) { $limite=(Get-Date).AddSeconds(90); while (!(Test-NetConnection 127.0.0.1 -Port $p -InformationLevel Quiet)) { if ((Get-Date) -ge $limite) { exit 1 }; Start-Sleep -Seconds 2 } }; exit 0"
if errorlevel 1 (
  echo Una API no respondio. Revisa las ventanas Java antes de abrir React.
  pause
  exit /b 1
)
echo APIs iniciadas en los puertos 8080, 8081, 8082 y 8083.
