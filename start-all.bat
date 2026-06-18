@echo off
chcp 65001 >nul
title 12306 一键启动

echo ========================================
echo   12306 铁路售票系统 — 一键启动
echo ========================================
echo.

set PROJECT_DIR=%~dp0

:: 检查环境变量
if "%MYSQL_USER%"=="" (
    echo [WARN] MYSQL_USER 未设置，使用默认值 root
    set MYSQL_USER=root
)
if "%MYSQL_PASSWORD%"=="" (
    echo [WARN] MYSQL_PASSWORD 未设置，数据库连接将使用空密码
    set MYSQL_PASSWORD=
)

echo.
echo 请确保以下服务已启动：
echo   MySQL   (localhost:3306)
echo   Redis   (localhost:6379)
echo   ES      (localhost:9200)
echo   RabbitMQ(localhost:5672)
echo   ZK      (localhost:2181)
echo   Canal   (localhost:11111)
echo.
echo 按任意键继续启动应用...
pause >nul

:: ==================== 4. Frontend 用户端 (:8081) ====================
echo.
echo [1/3] 启动 Frontend 用户端（端口 8081）...
start "Frontend-8081" cmd /c "cd /d %PROJECT_DIR% && mvn spring-boot:run -pl frontend -DskipTests"

:: ==================== 5. Backend 管理端 (:8082) ====================
echo [2/3] 启动 Backend 管理端（端口 8082）...
start "Backend-8082" cmd /c "cd /d %PROJECT_DIR% && mvn spring-boot:run -pl backend -DskipTests"

:: ==================== 6. Sync 同步守护 ====================
echo [3/3] 启动 Sync 同步守护 ...
start "Sync" cmd /c "cd /d %PROJECT_DIR% && mvn spring-boot:run -pl sync -DskipTests -Dspring-boot.run.jvmArguments=-Xmx256m"

echo.
echo ========================================
echo   全部启动完成！
echo   Frontend : http://localhost:8081
echo   Backend  : http://localhost:8082
echo ========================================
echo.
echo 按任意键关闭此窗口（不会停止服务）
pause >nul
