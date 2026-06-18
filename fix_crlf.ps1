$path = "C:\Users\cbr\IdeaProjects\WebProject\next12306\start-all.bat"
$content = [System.IO.File]::ReadAllText($path)
$content = $content -replace "`r`n", "`n" -replace "`n", "`r`n"
[System.IO.File]::WriteAllText($path, $content)
Write-Host "Fixed: CRLF line endings"
