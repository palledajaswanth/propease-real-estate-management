# Installation, Setup & Execution Guide — PropEase (PART 14)

---

## 1. Prerequisites & Required Software

| Software | Version Required / Verified | Check Command |
|---|---|---|
| **Java JDK** | Java 21 (LTS) | `java -version` |
| **Apache Maven** | Maven 3.9+ | `mvn -version` |
| **Node.js & npm** | Node.js 18+ / npm 9+ | `node -v; npm -v` |
| **MySQL Server** | MySQL 8.0 running on port `3306` | `Get-Service *mysql*` |
| **Apache Kafka** | Kafka 4.4.0 at `C:\kafka` (KRaft mode, port `9092`) | `Get-NetTCPConnection -LocalPort 9092` |
| **OS / Shell** | Windows 10/11 (PowerShell) | — |

---

## 2. Database & Environment Variable Setup

### Step 1: Create `.env` from `.env.example`
In `c:\WTN\`, copy `.env.example` to `.env` and update `DB_PASSWORD` with your local MySQL password:

```env
# MySQL Database Settings
DB_HOST=localhost
DB_PORT=3306
DB_USERNAME=root
DB_PASSWORD=<YOUR_MYSQL_PASSWORD>

# Security Keys (keep secret in production)
JWT_SECRET=<YOUR_JWT_SECRET_AT_LEAST_64_CHARS>
INTERNAL_API_KEY=<YOUR_INTERNAL_API_KEY>

# Local folder for property images
UPLOAD_DIR=c:/WTN/uploads
```

> **How `.env` is loaded**: Every Spring Boot `*Application.java` file runs a `loadDotEnv()` method before `SpringApplication.run(...)` that reads `.env` / `../.env` / `c:/WTN/.env` into Java system properties, and `application.properties` also declares `spring.config.import=optional:file:.env[.properties],optional:file:../.env[.properties]`.

### Step 2: MySQL Databases
All 6 stateful services use `createDatabaseIfNotExist=true` in their JDBC URLs, so MySQL schemas are created automatically on first launch. Alternatively, you can pre-create them manually:
```powershell
mysql -u root -p < c:\WTN\scripts\init-databases.sql
```
Databases created: `auth_db`, `user_db`, `property_db`, `enquiry_db`, `visit_db`, `notification_db`.

### Step 3: Install Frontend Dependencies (First Time Only)
```powershell
cd c:\WTN\frontend
npm install
```

---

## 3. Ports Used

| Component | Port | Swagger UI / Console | Database |
|---|---|---|---|
| **Apache Kafka** | `9092` | CLI (`kafka-topics.bat`) | KRaft logs (`C:/kafka/kafka-logs`) |
| `service-registry` (Eureka) | `8761` | `http://localhost:8761` | *(None)* |
| `api-gateway` | `8080` | Routes `/api/**` & `/uploads/**` | *(None)* |
| `auth-service` | `8081` | `http://localhost:8081/swagger-ui/index.html` | `auth_db` |
| `user-service` | `8082` | `http://localhost:8082/swagger-ui/index.html` | `user_db` |
| `property-service` | `8083` | `http://localhost:8083/swagger-ui/index.html` | `property_db` |
| `search-service` | `8084` | `http://localhost:8084/swagger-ui/index.html` | *(None)* |
| `enquiry-service` | `8085` | `http://localhost:8085/swagger-ui/index.html` | `enquiry_db` |
| `visit-service` | `8086` | `http://localhost:8086/swagger-ui/index.html` | `visit_db` |
| `notification-service` | `8087` | `http://localhost:8087/swagger-ui/index.html` | `notification_db` |
| `frontend` (Vite) | `5173` | `http://localhost:5173` | *(Browser)* |

---

## 4. Recommended Startup Order, Run Commands & Testing

### Recommended Order
Start **Apache Kafka (`9092`)**, then **`service-registry` (`8761`)**, then the **7 microservices (`8081`–`8087`)**, then **`api-gateway` (`8080`)**, and finally **`frontend` (`5173`)**.

### Option A: Automated Launch Scripts (Recommended)
```powershell
# Start Kafka, Eureka, all 7 microservices, API Gateway, and frontend
powershell -ExecutionPolicy Bypass -File c:\WTN\scripts\start-all.ps1

# Stop all services (8761, 8080-8087, 5173, 9092)
powershell -ExecutionPolicy Bypass -File c:\WTN\scripts\stop-all.ps1
```

### Option B: Manual Startup (PowerShell Terminals)
```powershell
# Terminal 0: Kafka (Windows 11 requires KAFKA_HEAP_OPTS to skip removed wmic check)
$env:KAFKA_HEAP_OPTS="-Xmx1G -Xms1G"; cd C:\kafka; .\bin\windows\kafka-server-start.bat .\config\server.properties

# Terminal 1: Eureka Service Registry
cd c:\WTN\service-registry; mvn spring-boot:run

# Terminals 2-8: Microservices
cd c:\WTN\user-service; mvn spring-boot:run
cd c:\WTN\auth-service; mvn spring-boot:run
cd c:\WTN\property-service; mvn spring-boot:run
cd c:\WTN\search-service; mvn spring-boot:run
cd c:\WTN\enquiry-service; mvn spring-boot:run
cd c:\WTN\visit-service; mvn spring-boot:run
cd c:\WTN\notification-service; mvn spring-boot:run

# Terminal 9: API Gateway
cd c:\WTN\api-gateway; mvn spring-boot:run

# Terminal 10: React Frontend
cd c:\WTN\frontend; npm run dev
```

Open **http://localhost:5173** in your browser. Rolling SLF4J log files for every service are written to `c:\WTN\logs\`.

### Running Automated Tests & Production Build
```powershell
# Run JUnit 5 + Mockito + MockMvc tests (47 tests total, no real DB/Kafka/Eureka needed)
foreach ($s in "auth-service","user-service","property-service","search-service","enquiry-service","visit-service","notification-service") {
    mvn -f "c:\WTN\$s\pom.xml" clean test
}

# Compile infrastructure services
mvn -f c:\WTN\service-registry\pom.xml compile
mvn -f c:\WTN\api-gateway\pom.xml compile

# Frontend production build
cd c:\WTN\frontend; npm run build
```

---

## 5. How to Test APIs (PowerShell Example)

```powershell
# 1. Login as Agent 1 via Vite proxy
$login = Invoke-RestMethod "http://localhost:5173/api/auth/login" -Method POST -ContentType "application/json" -Body '{"email":"agent1@realestate.com","password":"Agent@123"}'

# 2. Search 2BHK apartments in Vijayawada
Invoke-RestMethod "http://localhost:5173/api/search?city=Vijayawada&propertyType=APARTMENT&bhk=2"

# 3. View Agent 1's own properties
Invoke-RestMethod "http://localhost:5173/api/properties/my" -Headers @{ Authorization = "Bearer $($login.token)" }
```

---

## 6. Common Errors & Solutions

| Error | Cause | Solution |
|---|---|---|
| `'wmic' is not recognized` when starting Kafka on Windows 11 | `kafka-server-start.bat` invokes `wmic` if `KAFKA_HEAP_OPTS` is empty | Set `$env:KAFKA_HEAP_OPTS="-Xmx1G -Xms1G"` before running `kafka-server-start.bat` (handled automatically in `scripts\start-all.ps1`) |
| `Backend service unavailable (HTTP 500/503)` on login/search | API Gateway (`8080`), Eureka (`8761`), or target service (`8081`–`8087`) is still starting or stopped | Check `http://localhost:8761` and `Get-NetTCPConnection -LocalPort 8761,8080,8081,8082,8083,8084,8085,8086,8087 -State Listen` |
| `Access denied for user 'root'@'localhost'` | Wrong `DB_PASSWORD` in `c:\WTN\.env` | Update `DB_PASSWORD` in `c:\WTN\.env` and restart the service |
| `Communications link failure` | MySQL 8 service is stopped | Start the `MySQL80` Windows service (`net start MySQL80` as Admin) |
| `Port 808x was already in use` | Previous instance still running | Run `c:\WTN\scripts\stop-all.ps1` and start again |
| `Could not create user profile in UserService` | `AuthService` register called while `UserService` (`8082`) is stopped | Start `user-service` first, then retry registration |
| `File too large` on image upload | Image exceeds `2 MB` or property already has `5` images | Compress/resize JPG/PNG below 2 MB and keep total <= 5 |
| `409 Conflict` when approving visit | Another visit is already `APPROVED` for the same property, date & time | Reschedule one visit to a different time slot |
