@echo off
chcp 65001 >nul
echo ========================================
echo    SecLab 所有服务一键启动脚本
echo ========================================
echo.

echo 正在启动所有服务...
echo.

REM 启动实验环境
echo [1/12] 启动SQL注入实验 (端口8091)...
cd sqli-lab
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 sqli-lab 的 docker-compose.yml 文件
)
cd ..

echo [2/12] 启动XSS实验 (端口8092)...
cd xss-lab
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 xss-lab 的 docker-compose.yml 文件
)
cd ..

echo [3/12] 启动CSRF实验 (端口8093)...
cd csrf-lab
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 csrf-lab 的 docker-compose.yml 文件
)
cd ..

echo [4/12] 启动文件上传实验 (端口8094)...
cd file-upload-lab
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 file-upload-lab 的 docker-compose.yml 文件
)
cd ..

echo [5/12] 启动目录遍历实验 (端口8095)...
cd directory-traversal-lab
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 directory-traversal-lab 的 docker-compose.yml 文件
)
cd ..

echo [6/12] 启动命令注入实验 (端口8090)...
cd command-inject
IF EXIST docker-compose.yml (
    docker-compose up -d
) ELSE (
    echo 警告: 找不到 command-inject 的 docker-compose.yml 文件
)
cd ..

REM 停止并删除已存在的容器，然后启动微服务
echo [7/12] 启动Eureka服务注册中心...
docker stop saclab-eureka 2>nul
docker rm saclab-eureka 2>nul
docker run -d --name saclab-eureka -p 8761:8761 -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" saclab-eureka

echo 等待Eureka服务启动 (30秒)...
timeout /t 30 /nobreak > nul

echo [8/12] 启动Gateway网关服务...
docker stop saclab-gateway 2>nul
docker rm saclab-gateway 2>nul
docker run -d --name saclab-gateway -p 8085:8085 -e "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link saclab-eureka saclab-gateway

echo 等待Gateway服务启动 (10秒)...
timeout /t 10 /nobreak > nul

echo [9/12] 启动用户服务...
docker stop saclab-user-service 2>nul
docker rm saclab-user-service 2>nul
docker run -d --name saclab-user-service -p 8081:8081 -e "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link saclab-eureka saclab-user-service

echo [10/12] 启动实验模块服务...
docker stop saclab-experiment-module-service 2>nul
docker rm saclab-experiment-module-service 2>nul
docker run -d --name saclab-experiment-module-service -p 8082:8082 -e "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link saclab-eureka saclab-experiment-module-service

echo [11/12] 启动镜像服务...
docker stop saclab-image-service 2>nul
docker rm saclab-image-service 2>nul
docker run -d --name saclab-image-service -p 8083:8083 -e "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link saclab-eureka saclab-image-service

echo [12/12] 启动Docker服务...
docker stop saclab-docker-service 2>nul
docker rm saclab-docker-service 2>nul
docker run -d --name saclab-docker-service -p 8084:8084 -e "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://saclab-eureka:8761/eureka/" -e "JAVA_OPTS=-Djava.security.egd=file:/dev/./urandom" --link saclab-eureka saclab-docker-service

REM 启动前端
echo [额外] 前端服务请手动启动...
echo 请在前端目录运行: npm run dev
echo 前端访问地址: http://localhost:5175

REM 启动安全代码容器
echo [额外] 启动安全代码容器...
docker stop sec-code-container 2>nul
docker rm sec-code-container 2>nul
docker run -d --name sec-code-container -p 8080:80 gsycl2004/sec-code

echo.
echo ========================================
echo    所有服务启动完成！
echo ========================================
echo.
echo 服务访问地址：
echo.
echo **************************************
echo *                                    *
echo *   前端访问地址: http://localhost:5173 / *
echo *                                    *
echo **************************************
echo.
echo - Eureka服务注册中心: http://localhost:8761
echo - Gateway网关: http://localhost:8085
echo - 用户服务: http://localhost:8081
echo - 实验模块服务: http://localhost:8082
echo - 镜像服务: http://localhost:8083
echo - Docker服务: http://localhost:8084
echo.
echo 实验环境访问地址：
echo - SQL注入实验: http://localhost:8091
echo - XSS实验: http://localhost:8092
echo - CSRF实验: http://localhost:8093
echo - 文件上传实验: http://localhost:8094
echo - 目录遍历实验: http://localhost:8095
echo - 命令注入实验: http://localhost:8090
echo - 安全代码容器: http://localhost:8080
echo.
echo 查看容器状态: docker ps
echo 停止所有服务: .\stop-all-services.bat
echo.
start http://localhost:5175
echo 已自动在浏览器中打开前端页面...
echo.
pause 