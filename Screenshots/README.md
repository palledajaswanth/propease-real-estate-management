# PropEase — Real Estate Property Management System

**PropEase** is a full-stack **Real Estate Property Management System** built as a college capstone project using **React (Vite + Bootstrap)** on the frontend and **7 Spring Boot (Java 21) microservices** backed by **MySQL 8** databases on the backend.

It enables **Property Owners** and **Real Estate Agents** to list properties with photos and location coordinates, manage enquiries, schedule/approve site visits, and record sale or rental deals—while **Customers** can search available properties, submit enquiries, schedule site visits, and receive in-app notifications, and **Admins** oversee platform statistics, user access, and listing moderation.

---

## Documentation Index

Detailed documentation generated from the actual source code is available in `docs/`:

| Document | Description |
|---|---|
| [Project Report](docs/PROJECT_REPORT.md) | Complete academic project report: overview, problem statement, existing vs. proposed system, tech stack, functional modules, limitations, and future enhancements |
| [Architecture Guide](docs/ARCHITECTURE.md) | Frontend, backend, microservices, database, JWT & internal security architecture with Mermaid system design diagrams |
| [Database Design](docs/DATABASE_DESIGN.md) | All 6 MySQL databases, 8 tables, columns, constraints, SQL DDLs, and Mermaid ER diagram |
| [API Documentation](docs/API_DOCUMENTATION.md) | Complete REST API reference across all 7 microservices with actual DTO request/response JSON examples |
| [Microservices Explanation](docs/MICROSERVICES_EXPLANATION.md) | Service-by-service breakdown (classes, packages, flows, inter-service calls, and scaling concepts) |
| [Project Workflow](docs/PROJECT_WORKFLOW.md) | End-to-end walkthrough of searching a 2BHK apartment in Vijayawada, enquiring, and scheduling/approving a site visit |
| [Setup Guide](docs/SETUP_GUIDE.md) | Step-by-step Windows setup, `.env` configuration, startup order, API testing commands, and troubleshooting |
| [Viva Questions & Answers](docs/VIVA_QUESTIONS.md) | 110+ viva and technical interview Q&As organized by topic in simple spoken English |

---

## Architecture Summary

```mermaid
flowchart LR
    Browser["React Frontend (Vite :5173)"] -->|/api/*, /uploads/*| Gateway["API Gateway (:8080) - JWT & CORS"]
    Gateway -->|lb://AUTH-SERVICE| Auth["AuthService (:8081) - auth_db"]
    Gateway -->|lb://USER-SERVICE| User["UserService (:8082) - user_db"]
    Gateway -->|lb://PROPERTY-SERVICE| Prop["PropertyService (:8083) - property_db"]
    Gateway -->|lb://SEARCH-SERVICE| Search["SearchService (:8084) - No DB"]
    Gateway -->|lb://ENQUIRY-SERVICE| Enq["EnquiryService (:8085) - enquiry_db"]
    Gateway -->|lb://VISIT-SERVICE| Visit["VisitService (:8086) - visit_db"]
    Gateway -->|lb://NOTIFICATION-SERVICE| Notif["NotificationService (:8087) - notification_db"]

    Auth -->|"/internal/users"| User
    User -->|"/internal/auth/users/id/status"| Auth
    Prop -->|"/internal/users"| User
    Search -->|"/internal/properties"| Prop
    Enq -->|"/internal/properties, /internal/users"| Prop
    Visit -->|"/internal/properties, /internal/users"| Prop
    Enq -->|enquiry-events| Kafka["Apache Kafka (:9092)"]
    Visit -->|visit-events| Kafka
    Kafka -->|"@KafkaListener"| Notif
```

- **Frontend Routing & API Gateway**: `frontend/vite.config.js` proxies `/api/*` and `/uploads/*` requests from `http://localhost:5173` to **API Gateway (`8080`)**, which validates JWTs, blocks `/internal/**`, enforces CORS (`http://localhost:5173`), and routes via Eureka service names (`lb://...`).
- **Service Discovery**: Eureka Server (`service-registry` on `8761`) registers the API Gateway and all 7 microservices; inter-service calls resolve logical service names (e.g., `http://user-service`) via `@LoadBalanced` Spring `RestClient` with `/internal/**` protected by `X-Internal-Key`.
- **Database per Service**: 6 independent MySQL 8 databases (`auth_db`, `user_db`, `property_db`, `enquiry_db`, `visit_db`, `notification_db`). `SearchService` has no database.

---

## Technology Stack (Verified from Code)

| Layer | Technology | Version |
|---|---|---|
| Frontend | React, React Router DOM, Axios, Bootstrap, Vite | React `^18.3.1`, Router `^7.1.1`, Axios `^1.7.9`, Bootstrap `^5.3.3`, Vite `^6.0.5` |
| Backend | Java, Spring Boot (Web, Data JPA, Security, Validation, Actuator) | Java `21`, Spring Boot `3.4.1` |
| Service Discovery & Gateway | Spring Cloud Netflix Eureka Server/Client, Spring Cloud Gateway | Spring Cloud `2024.0.0` |
| Messaging / Async Events | Apache Kafka + Spring Kafka (`KafkaTemplate`, `@KafkaListener`) | Kafka `4.4.0` (KRaft mode) |
| API Documentation | Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui`) | `2.8.5` |
| Logging | SLF4J + Logback (console & rolling file logs in `c:\WTN\logs\`) | Spring Boot default |
| Testing | JUnit 5, Mockito, Spring Security Test, MockMvc (`47` tests across `7` services) | Spring Boot Starter Test `3.4.1` |
| Authentication | JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`), BCrypt | JJWT `0.12.6` |
| Database | MySQL 8 + `mysql-connector-j` + Hibernate JPA | MySQL `8.0` |
| Build Tools | Apache Maven (`pom.xml`), npm (`package.json`) | Maven `3.9+` |
| Map Display | OpenStreetMap embedded `<iframe>` | Public embed |

---

## Microservices & Ports

| Service | Port | Database | Swagger UI | Responsibility |
|---|---|---|---|---|
| `service-registry` | `8761` | *(None)* | *(N/A)* | Eureka Service Discovery Server (`http://localhost:8761`) |
| `api-gateway` | `8080` | *(None)* | *(N/A)* | Spring Cloud API Gateway: Eureka routing, centralized CORS, JWT filter, `/internal/**` block |
| `auth-service` | `8081` | `auth_db` | `http://localhost:8081/swagger-ui/index.html` | Register, login, BCrypt hashing, JWT generation (`userId`, `role`), enable/disable sync |
| `user-service` | `8082` | `user_db` | `http://localhost:8082/swagger-ui/index.html` | View/edit user profiles, agent details (`agencyName`), admin user list & toggle |
| `property-service` | `8083` | `property_db` | `http://localhost:8083/swagger-ui/index.html` | Property CRUD, up-to-5 JPG/PNG local image uploads, deals (`SALE`/`RENT`), admin moderation |
| `search-service` | `8084` | *(None)* | `http://localhost:8084/swagger-ui/index.html` | Stateless filtering & sorting of `AVAILABLE` properties fetched from `PropertyService` |
| `enquiry-service` | `8085` | `enquiry_db` | `http://localhost:8085/swagger-ui/index.html` | Customer enquiries (`NEW`), lister replies (`RESPONDED`), close (`CLOSED`), publishes `EnquiryEvent` to Kafka |
| `visit-service` | `8086` | `visit_db` | `http://localhost:8086/swagger-ui/index.html` | Future-only site visit requests, conflict-free approval/reject/reschedule/cancel, publishes `VisitEvent` to Kafka |
| `notification-service` | `8087` | `notification_db` | `http://localhost:8087/swagger-ui/index.html` | Consumes `enquiry-events` & `visit-events` via `@KafkaListener`, saves in-app notifications, read/unread management |
| `frontend` | `5173` | *(Browser)* | *(N/A)* | React SPA with role-protected routes and Vite dev proxy |

---

## Quick Start (Windows)

1. **Copy `.env.example` to `.env`** in `c:\WTN\` and set `DB_PASSWORD` (and keep `JWT_SECRET`, `INTERNAL_API_KEY`, `UPLOAD_DIR=c:/WTN/uploads`).
2. **Install frontend packages** (first time only):
   ```powershell
   cd c:\WTN\frontend
   npm install
   ```
3. **Start Kafka (if not already running at `C:\kafka`), Eureka, all 7 services, API Gateway + frontend**:
   ```powershell
   powershell -ExecutionPolicy Bypass -File c:\WTN\scripts\start-all.ps1
   ```
   *(To start Kafka manually on Windows 11 in KRaft mode: `$env:KAFKA_HEAP_OPTS='-Xmx1G -Xms1G'; cd C:\kafka; .\bin\windows\kafka-server-start.bat .\config\server.properties`.)*
4. **Open in browser**: `http://localhost:5173`
5. **Stop all services**:
   ```powershell
   powershell -ExecutionPolicy Bypass -File c:\WTN\scripts\stop-all.ps1
   ```
6. **Run backend tests & frontend build**:
   ```powershell
   # Example for one service (repeat for all 7 *-service folders)
   mvn -f c:\WTN\auth-service\pom.xml clean test
   cd c:\WTN\frontend; npm run build
   ```

See [Setup Guide](docs/SETUP_GUIDE.md) for manual terminal startup commands and troubleshooting.

---

## Demo Accounts (Seeded Automatically)

| Role | Email | Password | Name / Agency |
|---|---|---|---|
| `ADMIN` | `admin@realestate.com` | `Admin@123` | System Admin |
| `AGENT` | `agent1@realestate.com` | `Agent@123` | Ravi Kumar (Vijayawada Homes) |
| `AGENT` | `agent2@realestate.com` | `Agent@123` | Priya Sharma (Krishna Realty) |
| `OWNER` | `owner1@realestate.com` | `Owner@123` | Suresh Reddy |
| `CUSTOMER` | `customer1@realestate.com` | `Customer@123` | Ananya Rao |
| `CUSTOMER` | `customer2@realestate.com` | `Customer@123` | Karthik Verma |
