$conn = Get-NetTCPConnection -LocalPort 8081 -ErrorAction SilentlyContinue
if ($conn) {
    foreach ($c in $conn) {
        Stop-Process -Id $c.OwningProcess -Force -ErrorAction SilentlyContinue
        Write-Host "Killed PID: $($c.OwningProcess)"
    }
    Start-Sleep -Seconds 2
} else {
    Write-Host "No process on port 8081"
}
