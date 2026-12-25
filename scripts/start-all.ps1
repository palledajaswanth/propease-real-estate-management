# Start Kafka, Eureka Service Registry, all 7 Spring Boot microservices, API Gateway, and the React Vite frontend on Windows
$root = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path "$root\.env")) {
    Write-Host "ERROR: .env file not found at $root\.env" -ForegroundColor Red
    Write-Host "Copy .env.example to .env and set DB_PASSWORD first." -ForegroundColor Yellow
    exit 1
}

# 0. Start Apache Kafka (port 9092) if installed at C:\kafka and not already running
$kafkaRunning = Get-NetTCPConnection -LocalPort 9092 -State Listen -ErrorAction SilentlyContinue
if ($kafkaRunning) {
    Write-Host "Apache Kafka is already running on port 9092." -ForegroundColor Green
} elseif (Test-Path "C:\kafka\bin\windows\kafka-server-start.bat") {
    Write-Host "Starting Apache Kafka on port 9092..." -ForegroundColor DarkYellow
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:KAFKA_HEAP_OPTS='-Xmx1G -Xms1G'; cd 'C:\kafka'; .\bin\windows\kafka-server-start.bat .\config\server.properties"
    Start-Sleep -Seconds 6
} else {
    Write-Host "WARNING: C:\kafka not found. Services will still start, but async notifications require Kafka." -ForegroundColor Yellow
}

# 1. Start Eureka Service Registry first so microservices and gateway can register immediately
$registryPath = Join-Path $root "service-registry"
Write-Host "Starting service-registry (Eureka Server) on port 8761..." -ForegroundColor Magenta
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$registryPath'; mvn spring-boot:run"
Start-Sleep -Seconds 8

# 2. Start all 7 domain microservices
$services = @(
    @{ Name = "user-service";         Port = 8082 },
    @{ Name = "auth-service";         Port = 8081 },
    @{ Name = "property-service";     Port = 8083 },
    @{ Name = "search-service";       Port = 8084 },
    @{ Name = "enquiry-service";      Port = 8085 },
    @{ Name = "visit-service";        Port = 8086 },
    @{ Name = "notification-service"; Port = 8087 }
)

foreach ($svc in $services) {
    $svcPath = Join-Path $root $svc.Name
    Write-Host "Starting $($svc.Name) on port $($svc.Port)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$svcPath'; mvn spring-boot:run"
    Start-Sleep -Seconds 2
}

# 3. Start Spring Cloud API Gateway
$gatewayPath = Join-Path $root "api-gateway"
Write-Host "Starting api-gateway on port 8080..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$gatewayPath'; mvn spring-boot:run"
Start-Sleep -Seconds 3

# 4. Start React Vite frontend
$frontendPath = Join-Path $root "frontend"
Write-Host "Starting React Vite frontend on port 5173..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$frontendPath'; npm run dev"

Write-Host ""
Write-Host "All services launched in separate PowerShell windows." -ForegroundColor Green
Write-Host "Kafka Broker:     localhost:9092"
Write-Host "Eureka Dashboard: http://localhost:8761"
Write-Host "API Gateway:      http://localhost:8080"
Write-Host "Frontend App:     http://localhost:5173"
