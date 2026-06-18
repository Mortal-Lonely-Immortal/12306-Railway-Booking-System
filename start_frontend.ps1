$env:JAVA_HOME = "D:\java\jdk-17"
Set-Location "C:\Users\cbr\IdeaProjects\WebProject\next12306\frontend"
mvn clean compile spring-boot:run 2>&1 | Tee-Object -FilePath "C:\Users\cbr\AppData\Local\Temp\frontend_output.log"
