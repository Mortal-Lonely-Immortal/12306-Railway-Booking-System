@echo off
set JAVA_HOME=D:\java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\cbr\IdeaProjects\WebProject\next12306\frontend
call mvn clean compile spring-boot:run
