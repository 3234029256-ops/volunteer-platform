@echo off

chcp 65001 >nul

setlocal



set "ROOT=%~dp0"

set "BACKEND=%ROOT%volunteer-platform-backend"

set "FRONTEND=%ROOT%volunteer-platform-frontend"



echo 正在启动高校志愿者服务平台...

echo.

echo 后端地址: http://localhost:8081/api

echo 前端地址: http://localhost:5173

echo.



if not exist "%BACKEND%\pom.xml" (

  echo 未找到后端项目: "%BACKEND%\pom.xml"

  pause

  exit /b 1

)



if not exist "%FRONTEND%\package.json" (

  echo 未找到前端项目: "%FRONTEND%\package.json"

  pause

  exit /b 1

)



start "volunteer-platform-backend" /D "%BACKEND%" cmd /k "chcp 65001 >nul && mvn -Dfile.encoding=UTF-8 spring-boot:run"

start "volunteer-platform-frontend" /D "%FRONTEND%" cmd /k "chcp 65001 >nul && npm run dev -- --host 0.0.0.0"



echo 已打开后端和前端启动窗口，请等待编译完成。

echo 如果首次启动较慢，是 Maven 或 npm 正在解析依赖。

echo.

pause

