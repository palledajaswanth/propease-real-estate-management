# Stop all running services on ports 8761, 8080-8087, 5173, and 9092 (Kafka)
$ports = @(8761, 8080, 8081, 8082, 8083, 8084, 8085, 8086, 8087, 5173, 9092)

foreach ($port in $ports) {
    $connections = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($conn in $connections) {
        $procId = $conn.OwningProcess
        if ($procId -gt 0) {
            try {
                Stop-Process -Id $procId -Force -ErrorAction Stop
                Write-Host "Stopped process $procId on port $port" -ForegroundColor Yellow
            } catch {
                Write-Host "Could not stop process $procId on port ${port}: $_" -ForegroundColor Red
            }
        }
    }
}

Write-Host "All PropEase ports checked and stopped." -ForegroundColor Green
