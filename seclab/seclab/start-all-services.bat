@echo off
setlocal EnableExtensions
chcp 65001 >nul
cd /d "%~dp0"

REM SecLab all backend local startup script.
REM Default local mode:
REM - user-service login/register backend runs with Gradle bootRun on port 8083.
REM - Docker image-service on port 8083 is skipped to avoid port conflict.
REM - Docker microservice images are started only if they already exist locally.
REM
REM Optional switches:
REM   set START_LOCAL_USER_SERVICE=false   Use Docker user-service on 8081 instead.
REM   set START_AI_AGENT=false             Do not start ai-agent-service on 8010.
REM   set START_CPOLAR=true                Also open cpolar tunnel for ai-agent-service.

if "%START_LOCAL_USER_SERVICE%"=="" set "START_LOCAL_USER_SERVICE=true"
if "%START_AI_AGENT%"=="" set "START_AI_AGENT=true"
if "%START_CPOLAR%"=="" set "START_CPOLAR=false"
if "%USER_SERVICE_DB_HOST%"=="" set "USER_SERVICE_DB_HOST=127.0.0.1"
if "%USER_SERVICE_DB_PORT%"=="" set "USER_SERVICE_DB_PORT=3307"
if "%USER_SERVICE_DB_NAME%"=="" set "USER_SERVICE_DB_NAME=userservice"
if "%USER_SERVICE_DB_USERNAME%"=="" set "USER_SERVICE_DB_USERNAME=seclab_app"
if "%USER_SERVICE_DB_PASSWORD%"=="" set "USER_SERVICE_DB_PASSWORD=Seclab@123"

set "CPOLAR_DIR=D:\cpolar"
set "CPOLAR_EXE=%CPOLAR_DIR%\cpolar.exe"

echo ========================================
echo   SecLab all backend one-click startup
echo ========================================
echo.
echo Working directory: %CD%
echo Local user-service mode: %START_LOCAL_USER_SERVICE%
echo user-service DB: %USER_SERVICE_DB_HOST%:%USER_SERVICE_DB_PORT%/%USER_SERVICE_DB_NAME%
echo AI Agent startup: %START_AI_AGENT%
echo cpolar startup: %START_CPOLAR%
echo.

echo [1/12] Starting SQL injection lab on 8091...
call :start_sqli_lab

echo [2/12] Starting XSS lab on 8092...
call :compose_up "xss-lab"

echo [3/12] Starting CSRF lab on 8093...
call :compose_up "csrf-lab"

echo [4/12] Starting file upload lab on 8094...
call :compose_up "file-upload-lab"

echo [5/12] Starting directory traversal lab on 8095...
call :compose_up "directory-traversal-lab"

echo [6/12] Starting command injection lab on 8090...
call :compose_up "command-inject"

echo [7/12] Starting Eureka registry if image exists...
call :run_image_if_exists "saclab-eureka" "saclab-eureka" "8761:8761" "" ""

echo [8/12] Starting Gateway if image exists...
call :run_image_if_exists "saclab-gateway" "saclab-gateway" "8085:8085" "saclab-eureka" "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/"

echo [9/12] Starting user-service login/register backend...
if /I "%START_LOCAL_USER_SERVICE%"=="true" (
    call :start_local_user_service
) else (
    call :run_image_if_exists "saclab-user-service" "saclab-user-service" "8081:8081" "saclab-eureka" "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/"
)

echo [10/12] Starting experiment-module-service if image exists...
call :run_image_if_exists "saclab-experiment-module-service" "saclab-experiment-module-service" "8082:8082" "saclab-eureka" "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/"

echo [11/12] Starting image-service if available...
if /I "%START_LOCAL_USER_SERVICE%"=="true" (
    echo Skipping Docker image-service on 8083 because local user-service uses 8083.
) else (
    call :run_image_if_exists "saclab-image-service" "saclab-image-service" "8083:8083" "saclab-eureka" "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/"
)

echo [12/12] Starting docker-service if image exists...
call :run_image_if_exists "saclab-docker-service" "saclab-docker-service" "8084:8084" "saclab-eureka" "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/"

echo [extra] Starting secure code container on 8080...
docker stop sec-code-container 2>nul
docker rm sec-code-container 2>nul
docker run -d --name sec-code-container -p 8080:80 gsycl2004/sec-code
echo.

if /I "%START_AI_AGENT%"=="true" (
    echo [extra] Starting AI Agent service on 8010...
    call :start_ai_agent
)

if /I "%START_CPOLAR%"=="true" (
    echo [extra] Starting cpolar tunnel to AI Agent 8010...
    call :start_cpolar
) else (
    echo [extra] cpolar is not started by default.
    echo         To start it too: set START_CPOLAR=true then run this script again.
)

echo.
echo ========================================
echo   Startup commands have been issued
echo ========================================
echo.
echo Core local backend:
echo - user-service login/register: http://localhost:8083
echo - AI Agent service:            http://localhost:8010
echo - AI Agent health:             http://localhost:8010/health
echo - AI Docker tool list:         http://localhost:8010/api/docker/list
echo.
echo Docker microservices, if local images exist:
echo - Eureka:                      http://localhost:8761
echo - Gateway:                     http://localhost:8085
echo - experiment-module-service:   http://localhost:8082
echo - docker-service:              http://localhost:8084
echo.
echo Lab URLs:
echo - SQL injection:               http://localhost:8091
echo - XSS:                         http://localhost:8092
echo - CSRF:                        http://localhost:8093
echo - File upload:                 http://localhost:8094
echo - Directory traversal:         http://localhost:8095
echo - Command injection:           http://localhost:8090
echo - Secure code container:       http://localhost:8080
echo.
echo Frontend is not started here. Start it manually:
echo   cd D:\SecLab\SecLab-FrontEnd-2
echo   npm run dev
echo.
echo Useful checks:
echo   curl http://127.0.0.1:8083/stu/login
echo   curl http://127.0.0.1:8010/health
echo   curl http://127.0.0.1:8010/api/docker/list
echo   docker ps
echo.
pause
exit /b 0

:compose_up
set "LAB_DIR=%~1"
if exist "%CD%\%LAB_DIR%\docker-compose.yml" (
    docker compose -f "%CD%\%LAB_DIR%\docker-compose.yml" up -d
) else (
    echo WARNING: %LAB_DIR%\docker-compose.yml not found, skipped.
)
exit /b 0

:start_sqli_lab
if exist "%CD%\sqli-lab\docker-compose.yml" (
    REM Keep this explicit: user expects this exact startup path for SQLi lab.
    docker compose -f sqli-lab/docker-compose.yml up -d
) else (
    echo WARNING: sqli-lab\docker-compose.yml not found, skipped.
)
exit /b 0

:run_image_if_exists
set "IMAGE_NAME=%~1"
set "CONTAINER_NAME=%~2"
set "PORT_MAP=%~3"
set "LINK_NAME=%~4"
set "ENV_PAIR=%~5"

docker image inspect "%IMAGE_NAME%" >nul 2>nul
if errorlevel 1 (
    echo SKIP: Docker image "%IMAGE_NAME%" not found locally.
    echo       Build service images first if this service is required.
    exit /b 0
)

docker stop "%CONTAINER_NAME%" 2>nul
docker rm "%CONTAINER_NAME%" 2>nul

if "%LINK_NAME%"=="" (
    docker run -d --name "%CONTAINER_NAME%" -p "%PORT_MAP%" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" "%IMAGE_NAME%"
) else (
    docker run -d --name "%CONTAINER_NAME%" -p "%PORT_MAP%" -e "%ENV_PAIR%" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link "%LINK_NAME%" "%IMAGE_NAME%"
)
exit /b 0

:start_local_user_service
netstat -ano | findstr /R /C:":8083 .*LISTENING" >nul
if not errorlevel 1 (
    echo user-service already appears to be listening on 8083, skipping bootRun start.
    exit /b 0
)

if "%USER_SERVICE_DB_HOST%:%USER_SERVICE_DB_PORT%"=="127.0.0.1:3307" (
    call :ensure_user_service_db
)

if not exist "%CD%\user-service\gradlew.bat" (
    echo ERROR: user-service Gradle wrapper not found: %CD%\user-service\gradlew.bat
    echo Login/register backend was NOT started.
    exit /b 1
)

start "SecLab user-service login-register 8083" /D "%CD%\user-service" cmd /k "set USER_SERVICE_DB_HOST=%USER_SERVICE_DB_HOST%&& set USER_SERVICE_DB_PORT=%USER_SERVICE_DB_PORT%&& set USER_SERVICE_DB_NAME=%USER_SERVICE_DB_NAME%&& set USER_SERVICE_DB_USERNAME=%USER_SERVICE_DB_USERNAME%&& set USER_SERVICE_DB_PASSWORD=%USER_SERVICE_DB_PASSWORD%&& .\gradlew.bat bootRun"
echo Keep the "SecLab user-service login-register 8083" window open.
echo Waiting for local user-service startup on http://localhost:8083 ...
timeout /t 12 /nobreak >nul
exit /b 0

:ensure_user_service_db
docker info >nul 2>nul
if errorlevel 1 (
    echo ERROR: Docker is not running. user-service database on 3307 cannot be started.
    exit /b 1
)

docker ps -a --format "{{.Names}}" | findstr /X /C:"seclab-userservice-db" >nul
if errorlevel 1 (
    echo Creating user-service MySQL container on 3307...
    docker run -d --name seclab-userservice-db -e MYSQL_ROOT_PASSWORD=SeclabRoot123 -e MYSQL_DATABASE=%USER_SERVICE_DB_NAME% -e MYSQL_USER=%USER_SERVICE_DB_USERNAME% -e MYSQL_PASSWORD=%USER_SERVICE_DB_PASSWORD% -p 3307:3306 mysql:5.7
) else (
    echo Starting user-service MySQL container on 3307...
    docker start seclab-userservice-db >nul
)

echo Waiting for user-service MySQL on 3307...
for /L %%I in (1,1,30) do (
    docker exec seclab-userservice-db mysqladmin ping -h127.0.0.1 -u%USER_SERVICE_DB_USERNAME% -p%USER_SERVICE_DB_PASSWORD% --silent >nul 2>nul
    if not errorlevel 1 goto user_service_db_ready
    timeout /t 2 /nobreak >nul
)
echo ERROR: user-service MySQL container did not become ready.
exit /b 1
:user_service_db_ready
if exist "%CD%\..\..\database\sql\user-service-local-init.sql" (
    echo Applying user-service local init SQL...
    type "%CD%\..\..\database\sql\user-service-local-init.sql" | docker exec -i seclab-userservice-db mysql -u%USER_SERVICE_DB_USERNAME% -p%USER_SERVICE_DB_PASSWORD% %USER_SERVICE_DB_NAME%
)
exit /b 0

:start_ai_agent
netstat -ano | findstr /R /C:":8010 .*LISTENING" >nul
if not errorlevel 1 (
    echo ai-agent-service already appears to be listening on 8010, skipping start.
    exit /b 0
)

if not exist "%CD%\ai-agent-service\main.py" (
    echo WARNING: ai-agent-service\main.py not found, skipped.
    exit /b 0
)

if exist "%CD%\ai-agent-service\venv\Scripts\activate.bat" (
    start "SecLab AI Agent 8010" /D "%CD%\ai-agent-service" cmd /k "call venv\Scripts\activate.bat && python main.py"
) else if exist "%CD%\ai-agent-service\.venv\Scripts\activate.bat" (
    start "SecLab AI Agent 8010" /D "%CD%\ai-agent-service" cmd /k "call .venv\Scripts\activate.bat && python main.py"
) else (
    start "SecLab AI Agent 8010" /D "%CD%\ai-agent-service" cmd /k "python main.py"
)
echo Keep the "SecLab AI Agent 8010" window open.
timeout /t 3 /nobreak >nul
exit /b 0

:start_cpolar
if not exist "%CPOLAR_EXE%" (
    echo WARNING: cpolar not found: %CPOLAR_EXE%
    exit /b 0
)
start "SecLab cpolar 8010" /D "%CPOLAR_DIR%" cmd /k ".\cpolar.exe http 8010"
echo Copy the latest "Forwarding https://..." URL from the cpolar window for Dify.
exit /b 0

