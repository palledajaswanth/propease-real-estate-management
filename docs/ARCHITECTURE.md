# System Architecture & Design — PropEase

This document explains the actual implemented architecture of **PropEase** based strictly on the workspace source code, including **PART 3 (Complete Project Architecture)**, **PART 4 (Why Microservices?)**, and **PART 15 (System Design Diagrams)**.

---

## 1. High-Level Architecture Overview

PropEase uses a **Microservices Architecture with Service Discovery, Centralized API Gateway, and Asynchronous Kafka Messaging** (no Docker, Redis, or Config Server):

1. **Frontend Layer (`frontend` — React + Vite on port `5173`)**:
   - Single Page Application built with React 18, React Router 7, Bootstrap 5, and Axios.
   - `vite.config.js` proxies `/api/*` and `/uploads/*` requests to **API Gateway (`8080`)**.
2. **API Gateway Layer (`api-gateway` — Spring Cloud Gateway on port `8080`)**:
   - Single backend entry point registered with Eureka, routing traffic via load-balanced service names (`lb://AUTH-SERVICE`, etc.).
   - Enforces centralized CORS (`http://localhost:5173` only), validates Bearer JWT signature and expiry (`401` JSON on invalid/expired tokens), blocks `/internal/**`, and strips untrusted client identity headers.
3. **Service Discovery Layer (`service-registry` — Netflix Eureka Server on port `8761`)**:
   - Registers `api-gateway` and all 7 domain microservices (`AUTH-SERVICE`, `USER-SERVICE`, `PROPERTY-SERVICE`, `SEARCH-SERVICE`, `ENQUIRY-SERVICE`, `VISIT-SERVICE`, `NOTIFICATION-SERVICE`).
4. **Microservices Layer (7 independent Spring Boot `3.4.1` apps on ports `8081`–`8087`)**:
   - Every service runs as an independent Java `21` process with its own Spring Security RBAC (`403` JSON), Actuator health checks, SLF4J rolling logs (`c:\WTN\logs\`), Springdoc OpenAPI (`2.8.5`) Swagger UI (`/internal/**` excluded), and JUnit 5 + Mockito + `@WebMvcTest` test suites (`47` tests total).
   - Six services persist data in dedicated MySQL `8` databases; `search-service` (`8084`) is stateless.
5. **Inter-Service Sync & Async Communication (`@LoadBalanced RestClient` + Apache Kafka `9092`)**:
   - Synchronous internal calls resolve Eureka service names (e.g. `http://user-service`) via `@LoadBalanced RestClient` under `/internal/**` protected by `X-Internal-Key`.
   - Asynchronous notification events (`EnquiryEvent` on `enquiry-events`, `VisitEvent` on `visit-events`) are published via `KafkaTemplate` and consumed by `NotificationService` (`@KafkaListener`), with short producer timeouts (`max.block.ms=2000`) so enquiries and visits still save if Kafka is offline.
4. **Authentication Architecture (Stateless JWT)**:
   - `AuthService` (`8081`) verifies BCrypt passwords and signs JWT tokens containing `sub` (email), `userId`, and `role`.
   - All downstream services (`8082`–`8087`) independently verify the JWT signature using the shared `JWT_SECRET` environment variable inside `JwtAuthFilter`—no session state or calls back to `AuthService` are needed per request.
5. **External Integration**:
   - `MapEmbed.jsx` embeds OpenStreetMap (`https://www.openstreetmap.org/export/embed.html`) in an `<iframe>` using stored property coordinates. No other external APIs exist.

---

## 2. Complete System Architecture Diagram

```mermaid
flowchart TB
    User["User Browser (Customer / Agent / Owner / Admin)"]
    OSM["OpenStreetMap Embed (External iframe)"]

    subgraph FE["Frontend (:5173 - React + Vite)"]
        UI["React Pages & Components"]
        Axios["Axios Client + JWT Interceptor"]
        Proxy["Vite Dev Proxy (vite.config.js)"]
        UI --> Axios --> Proxy
    end

    User --> UI
    UI -.->|Map Coordinates| OSM

    subgraph BE["7 Spring Boot Microservices (Java 21)"]
        Auth["AuthService (:8081)"]
        UserSvc["UserService (:8082)"]
        Prop["PropertyService (:8083)"]
        Search["SearchService (:8084 - Stateless)"]
        Enq["EnquiryService (:8085)"]
        Visit["VisitService (:8086)"]
        Notif["NotificationService (:8087)"]
    end

    Proxy -->|"/api/*, /uploads/*"| GW["API Gateway (:8080)\nJWT Filter, CORS, Eureka Routing"]

    Eureka["Eureka Server\nservice-registry (:8761)"]
    Kafka["Apache Kafka (:9092 - KRaft)\nenquiry-events | visit-events"]

    GW -->|lb://AUTH-SERVICE| Auth
    GW -->|lb://USER-SERVICE| UserSvc
    GW -->|lb://PROPERTY-SERVICE| Prop
    GW -->|lb://SEARCH-SERVICE| Search
    GW -->|lb://ENQUIRY-SERVICE| Enq
    GW -->|lb://VISIT-SERVICE| Visit
    GW -->|lb://NOTIFICATION-SERVICE| Notif

    Auth -->|"RestClient /internal/users"| UserSvc
    UserSvc -->|"RestClient /internal/auth/users/id/status"| Auth
    Prop -->|"RestClient /internal/users, /internal/enquiries, /internal/visits"| UserSvc
    Search -->|"RestClient /internal/properties"| Prop
    Enq -->|"RestClient /internal/properties & /internal/users"| Prop
    Visit -->|"RestClient /internal/properties & /internal/users"| Prop
    Enq -->|KafkaTemplate| Kafka
    Visit -->|KafkaTemplate| Kafka
    Kafka -->|"@KafkaListener"| Notif
    BE -.->|Registers & Discovers| Eureka
    GW -.->|Discovers Routes| Eureka

    subgraph DB["MySQL 8 Server (:3306) & Local Disk"]
        D1[("auth_db")]
        D2[("user_db")]
        D3[("property_db")]
        D4[("enquiry_db")]
        D5[("visit_db")]
        D6[("notification_db")]
        Disk["Local Folder: c:/WTN/uploads"]
    end

    Auth --> D1
    UserSvc --> D2
    Prop --> D3
    Prop --> Disk
    Enq --> D4
    Visit --> D5
    Notif --> D6
```

---

## 3. Why Microservices Architecture?

### What is Monolithic vs. Microservices Architecture?
- **Monolithic Architecture**: All modules (Auth, Users, Properties, Search, Enquiries, Visits, Notifications) live inside one single codebase, compile into one WAR/JAR file, share one process and typically one single database.
- **Microservices Architecture**: Each business domain is built as an independent small service with its own codebase, port, deployment unit, and private database, communicating over lightweight APIs (REST/JSON).

### Key Differences
| Aspect | Monolithic Architecture | Microservices Architecture (PropEase) |
|---|---|---|
| **Codebase** | Single large project | 7 focused Spring Boot projects (`auth-service` .. `notification-service`) |
| **Database** | Shared single database | 6 separate MySQL databases (`auth_db`, `user_db`, etc.) + 1 stateless service |
| **Scaling** | Must scale the entire application together | Can scale busy services independently (e.g. multiple `SearchService` instances) |
| **Failure Impact** | One uncaught crash/OOM takes down the whole app | If `NotificationService` (`8087`) stops, search, login, and property browsing continue working |
| **Complexity** | Simpler deployment initially | Requires managing multiple ports, inter-service HTTP calls, and `.env` consistency |

### Why Microservices Were Chosen for PropEase
1. **Clear separation of responsibilities** for a capstone demonstration: each of the 7 modules maps cleanly to one microservice.
2. **Independent data ownership**: credentials (`auth_db`) are isolated from profile data (`user_db`) and property/deal records (`property_db`).
3. **Stateless search scaling**: `SearchService` (`8084`) has zero database connections and can be scaled or modified without touching MySQL schemas.
4. **Resilient async events**: `EnquiryService` and `VisitService` publish events to Kafka with short timeouts (`max.block.ms=2000`, `request.timeout.ms=2000`) wrapped in error logging, so a temporary Kafka or `NotificationService` outage never blocks saving an enquiry or site visit.

### What Happens When a Service Becomes Unavailable?
| Unavailable Service | Impact on PropEase |
|---|---|
| **AuthService (`8081`)** | New login/register fails (frontend displays HTTP 500/unavailable error via `errorHelper.js`). Already logged-in users with valid JWTs can still access other services because JWT validation is local. |
| **UserService (`8082`)** | Profile page fails; `AuthService` rolls back new registrations if `/internal/users` fails; `PropertyService` falls back to role name if owner lookup fails. |
| **PropertyService (`8083`)** | Property CRUD, image display, `SearchService`, and creating new enquiries/visits fail because they query `/internal/properties`. |
| **SearchService (`8084`)** | `/search` page shows an error, while Home featured listings (`/api/properties/featured`) and direct property pages still work. |
| **Kafka Broker (`9092`) / NotificationService (`8087`)** | Notifications are delayed or skipped when Kafka is down, **but** `EnquiryService` and `VisitService` catch failures and complete HTTP requests in `< 2` seconds. `NotificationEventListener` also logs and discards malformed messages cleanly. |

### How the Application Can Be Scaled
- **Horizontal Scaling**: Because every service uses `SessionCreationPolicy.STATELESS` with JWTs (no sticky HTTP sessions), multiple instances of `search-service` or `property-service` can run behind a reverse proxy/load balancer.
- **Database Scaling**: Each service owns a small, decoupled schema (`auth_db`, `property_db`, etc.) that can move onto separate MySQL hosts independently.

---

## 4. System Design Diagrams

### 4.1 High-Level & Component Design

```mermaid
flowchart LR
    subgraph Client["React Client Components"]
        Nav["Navbar.jsx"]
        Guard["ProtectedRoute.jsx"]
        Pages["9 Page Components"]
        AuthCtx["AuthContext.jsx"]
    end

    subgraph SecurityLayer["Per-Service Security"]
        IKF["InternalKeyFilter (/internal/**)"]
        JAF["JwtAuthFilter (Bearer Token)"]
        SC["SecurityConfig (Role Rules)"]
    end

    subgraph DomainLayer["Service Internals"]
        Ctrl["RestControllers"]
        Svc["Service Classes"]
        Repo["JpaRepositories"]
    end

    Pages --> AuthCtx
    Pages --> Guard
    Pages -->|Axios + JWT| JAF
    JAF --> SC --> Ctrl --> Svc --> Repo
    IKF --> Ctrl
```

### 4.2 Use Case Diagram (Implemented Roles & Capabilities)

```mermaid
flowchart LR
    Guest["Unauthenticated Visitor"]
    Cust["CUSTOMER"]
    Lister["AGENT / OWNER"]
    Adm["ADMIN"]

    UC1(["Register / Login"])
    UC2(["Search & Filter Properties"])
    UC3(["View Property, Photos & Map"])
    UC4(["Manage Profile"])
    UC5(["Submit Enquiry"])
    UC6(["Schedule / Cancel Site Visit"])
    UC7(["Create / Edit / Delete Listing + Upload Images"])
    UC8(["Reply / Close Enquiries"])
    UC9(["Approve / Reject / Reschedule / Complete Visits"])
    UC10(["Record Sale / Rent Deal"])
    UC11(["View Notifications"])
    UC12(["View Platform Stats, Toggle Users, Remove Listings"])

    Guest --> UC1
    Guest --> UC2
    Guest --> UC3

    Cust --> UC2
    Cust --> UC3
    Cust --> UC4
    Cust --> UC5
    Cust --> UC6
    Cust --> UC11

    Lister --> UC2
    Lister --> UC3
    Lister --> UC4
    Lister --> UC7
    Lister --> UC8
    Lister --> UC9
    Lister --> UC10
    Lister --> UC11

    Adm --> UC2
    Adm --> UC3
    Adm --> UC4
    Adm --> UC12
```

### 4.3 Activity Diagram — Site Visit Scheduling & Approval

```mermaid
flowchart TD
    Start(["Customer opens Property Details"]) --> CheckAvail{"Property Status == AVAILABLE?"}
    CheckAvail -- No --> DisabledMsg["Show Visits Disabled Message"]
    CheckAvail -- Yes --> PickSlot["Select Future Date, Time & Notes"]
    PickSlot --> PostVisit["POST /api/visits"]
    PostVisit --> FutureCheck{"Is DateTime in Future?"}
    FutureCheck -- No --> Err400["Return 400 Bad Request"]
    FutureCheck -- Yes --> SaveReq["Save Visit as REQUESTED"]
    SaveReq --> NotifLister["Notify Lister (VISIT_REQUEST)"]
    NotifLister --> ListerReview["Lister opens Visit Requests Tab"]
    ListerReview --> Decision{"Lister Action"}
    Decision -- Reject --> MarkRej["Update Status = REJECTED"]
    Decision -- Approve --> ConflictCheck{"Another APPROVED Visit at Same Property, Date & Time?"}
    ConflictCheck -- Yes --> Err409["Return 409 Conflict"]
    ConflictCheck -- No --> MarkApp["Update Status = APPROVED"]
    Decision -- Reschedule --> FutureCheck2{"New Slot Future & Conflict-Free?"}
    FutureCheck2 -- Yes --> MarkApp
    MarkRej --> NotifCust["Notify Customer (VISIT_STATUS)"]
    MarkApp --> NotifCust
    NotifCust --> End(["Customer views Status & Notification"])
```

### 4.4 State Diagrams — Property, Enquiry, and Visit Lifecycles

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE : Property Created
    AVAILABLE --> RESERVED : Lister updates status
    AVAILABLE --> SOLD : SALE Deal Recorded
    RESERVED --> SOLD : SALE Deal Recorded
    AVAILABLE --> RENTED : RENT Deal Recorded
    RESERVED --> RENTED : RENT Deal Recorded
```

```mermaid
stateDiagram-v2
    [*] --> REQUESTED : Customer Schedules Visit
    REQUESTED --> APPROVED : Lister Approves / Reschedules
    REQUESTED --> REJECTED : Lister Rejects
    REQUESTED --> CANCELLED : Customer Cancels
    APPROVED --> CANCELLED : Customer Cancels
    APPROVED --> COMPLETED : Lister Marks Completed
    APPROVED --> REJECTED : Lister Rejects
```

### 4.5 Data Flow Diagram (DFD Level 1)

```mermaid
flowchart LR
    C["Customer"] -->|"Search Query"| PSearch["Search Process (8084)"]
    PSearch -->|"/internal/properties"| DProp[("property_db")]
    PSearch -->|"AVAILABLE Matches"| C

    C -->|"Enquiry / Visit JSON"| PInteract["Enquiry & Visit Processes (8085 / 8086)"]
    PInteract -->|"Save Enquiry / Visit"| DEnqVis[("enquiry_db / visit_db")]
    PInteract -->|Kafka Events| Kafka["Apache Kafka (:9092)"]
    Kafka -->|"@KafkaListener"| PNotif["Notification Process (8087)"]
    PNotif --> DNotif[("notification_db")]
    PNotif -->|"In-App Alerts"| C
    PNotif -->|"In-App Alerts"| L["Agent / Owner"]

    L -->|"Listing + Images / Deal JSON"| PProp["Property & Deal Process (8083)"]
    PProp --> DProp
    PProp -->|"Save JPG/PNG"| FS["Local Disk: c:/WTN/uploads"]
```

### 4.6 Deployment Diagram (Local Windows Environment)

```mermaid
flowchart TB
    subgraph WinHost["Windows Workstation (localhost)"]
        subgraph NodeProc["Node.js Process (:5173)"]
            Vite["Vite Dev Server + Proxy"]
        end

        subgraph JVMProcs["9 Spring Boot Processes (Java 21) + Kafka"]
            J0["service-registry (:8761) & api-gateway (:8080)"]
            JK["Apache Kafka (:9092 - KRaft)"]
            J1["auth-service (:8081)"]
            J2["user-service (:8082)"]
            J3["property-service (:8083)"]
            J4["search-service (:8084)"]
            J5["enquiry-service (:8085)"]
            J6["visit-service (:8086)"]
            J7["notification-service (:8087)"]
        end

        subgraph Storage["Local Persistence & Logs"]
            MySQL["MySQL 8.0 Service (:3306)\n6 Schemas"]
            LocalFS["NTFS Directory: c:/WTN/uploads"]
            Logs["Rolling Logs: c:/WTN/logs/*.log"]
        end
    end

    Vite --> J0 --> JVMProcs
    J5 & J6 --> JK --> J7
    JVMProcs --> MySQL
    J3 --> LocalFS
    JVMProcs --> Logs
```
