# Project Report — PropEase: Real Estate Property Management System

---

## PART 1: Project Overview

### 1.1 Project Title
**PropEase — Real Estate Property Management System (Microservices Architecture)**

### 1.2 Introduction
Finding, listing, inspecting, and closing a home purchase or rental involves multiple steps and multiple types of users: property owners, real estate agents, home seekers (customers), and platform administrators. **PropEase** is a web-based real estate management platform built with a **React** frontend and **7 independent Spring Boot microservices** connected to **MySQL 8**.

Each business capability—authentication, user profiles, property listings & deals, search, enquiries, site visits, and in-app notifications—is separated into its own small Spring Boot application running on a dedicated port. This keeps the codebase clean, modular, and easy to maintain while delivering a complete end-to-end property discovery and transaction workflow.

### 1.3 Problem Statement
Traditional property searching relies heavily on unorganized phone calls, physical notice boards, or disconnected spreadsheets. Customers struggle to filter verified properties by city, locality, budget, and BHK configuration; owners and agents lose track of customer enquiries and site visit timings (sometimes double-booking the same slot); and once a property is sold or rented, outdated listings often stay visible to buyers.

**PropEase** solves this by providing a centralized platform where owners and agents publish structured listings with photos and map coordinates, customers search and filter only currently available listings, submit enquiries, schedule non-conflicting site visits, receive real-time in-app status updates, and listers record final sale or lease deals that automatically remove the property from public search.

### 1.4 Existing System & Its Disadvantages
In a typical manual or legacy single-sheet real estate workflow:
- Property details, photos, and availability are shared informally over messaging apps or paper registers.
- **Disadvantages of the existing system**:
  1. **No structured search**: Customers cannot easily filter by city, locality, `BUY`/`RENT`, property type, BHK, and price range.
  2. **Stale availability**: Sold or rented properties continue appearing in listings, wasting buyers' time.
  3. **Visit scheduling conflicts**: Agents may accidentally approve two different customers for the same property at the exact same date and time.
  4. **Lost enquiries**: Customer questions are scattered across calls/messages with no status tracking (`NEW`, `RESPONDED`, `CLOSED`).
  5. **No centralized oversight**: Administrators have no unified view of active users, listing status counts, or ability to disable problematic accounts.

### 1.5 Proposed System & Its Advantages
**PropEase** replaces informal tracking with a role-based web platform backed by 7 RESTful microservices:
- **Advantages of the proposed system**:
  1. **Clean Role Separation**: Dedicated workflows and route protection for `CUSTOMER`, `AGENT`, `OWNER`, and `ADMIN`.
  2. **Live Availability Filtering**: `SearchService` dynamically filters out `RESERVED`, `SOLD`, and `RENTED` listings, returning only `AVAILABLE` properties.
  3. **Conflict-Free Visit Scheduling**: `VisitService` blocks past dates/times and prevents two `APPROVED` visits for the same property at the same date and time.
  4. **Automated Deal Closure**: Recording a sale or rental deal in `PropertyService` automatically updates the property status to `SOLD` or `RENTED` (and captures lease start/end dates for rentals).
  5. **In-App Notifications**: Customers and listers automatically receive notifications when enquiries are submitted/replied to or visits are requested/approved/rejected/rescheduled/cancelled.
  6. **Location Context**: Each property displays latitude/longitude on an embedded OpenStreetMap along with "Similar Properties in Locality".

### 1.6 Main Objective & Secondary Objectives
- **Main Objective**: Build a complete, working end-to-end Real Estate Property Management System using beginner-friendly microservices that supports listing, searching, enquiring, site visit scheduling, deal recording, notifications, and admin moderation.
- **Secondary Objectives**:
  - Implement stateless JWT authentication with BCrypt password hashing and role-based authorization across every microservice.
  - Enforce database-per-service isolation using 6 separate MySQL 8 schemas (`SearchService` remaining stateless with no database).
  - Support local multi-image upload (up to 5 JPG/PNG images, max 2 MB each) with public static serving.
  - Provide a mobile-friendly Bootstrap UI with clear loading, empty, and error states.
  - Seed realistic Vijayawada sample data idempotently without duplicates on restart.

### 1.7 Scope of the Project
- **Included in current implementation**:
  - Registration and login for `CUSTOMER`, `AGENT`, and `OWNER` (with `ADMIN` seeded and blocked from UI registration).
  - Profile viewing and editing (including agent agency name, phone, and city).
  - Property CRUD, status management, 5-image local upload, and OpenStreetMap embed.
  - Stateless property search with multi-criteria filters and sorting.
  - Customer enquiries with lister reply and close actions.
  - Site visit scheduling, approval, rejection, rescheduling, cancellation, and completion.
  - Sale and rental deal recording (with lease dates for rentals).
  - In-app notification feed with read/mark-all-read tracking.
  - Admin dashboard with live counts across services, user enable/disable, and listing removal.
- **Outside current scope (future enhancements)**: Online payment processing, email/SMS OTP or alerts, real-time WebSocket chat, and cloud container deployment.

### 1.8 Target Users & Real-World Applications
- **Customers (Buyers & Tenants)**: Individuals or families searching for apartments, houses, villas, or plots to buy or rent.
- **Real Estate Agents**: Agencies (e.g., *Vijayawada Homes*, *Krishna Realty*) managing multiple client listings, enquiries, and property tours.
- **Property Owners**: Individual landlords or sellers listing their own properties without an intermediary.
- **Platform Administrators**: Operations staff monitoring user counts, disabling abusive accounts, and removing invalid listings.
- **Real-World Applications**: Local city property portals, brokerage management tools, apartment rental portals, and residential layout/plot sales trackers.

### 1.9 Functional & Non-Functional Requirements

#### Functional Requirements (Implemented)
1. User registration (`CUSTOMER`, `AGENT`, `OWNER`) and JWT login.
2. Profile view/edit and Admin user enable/disable (`enabled` synced to `AuthService`).
3. Property listing creation, edit, status change, and deletion with owner checks.
4. Up to 5 JPG/PNG image uploads (max 2 MB each) stored on disk and served at `/uploads/**`.
5. Public search & filtering by city, locality, `BUY`/`RENT`, property type, BHK, min/max price, and sorting (`newest`, `price_asc`, `price_desc`).
6. Property details page with image gallery, OpenStreetMap embed, and similar properties in the same locality.
7. Property enquiry submission (`NEW`), lister reply (`RESPONDED`), and closure (`CLOSED`).
8. Site visit request (`REQUESTED`), approval (`APPROVED`), rejection (`REJECTED`), reschedule, cancellation (`CANCELLED`), and completion (`COMPLETED`) with no past dates and no overlapping approved slots.
9. Sale/rent deal recording (`deals` table) that flips property status to `SOLD` or `RENTED`.
10. In-app notifications for new enquiries, enquiry replies, visit requests, and visit status changes.
11. Admin dashboard displaying counts across all 4 data services, user management, and listing removal.

#### Non-Functional Requirements
- **Security**: BCrypt password hashing, HMAC-SHA JWT signing (`JWT_SECRET`), stateless Spring Security sessions, `X-Internal-Key` protection on `/internal/**` endpoints, and environment-variable secrets via `.env`.
- **Usability & Responsiveness**: Built with Bootstrap 5 responsive grid, navbar collapse, tabs, and clear loading spinners, empty alerts, and error messages.
- **Maintainability**: Uniform beginner-friendly package layout (`controller`, `service`, `repository`, `entity`, `dto`, `config`, `exception`) across every service.
- **Idempotency**: Database seeders check existence (`existsByEmail`, `existsByTitle`) so restarts never create duplicate demo records.

### 1.10 Real-World Example of What PropEase Actually Does
Suppose **Ravi Kumar** (`agent1@realestate.com`, an Agent at *Vijayawada Homes*) lists `"2BHK Modern Apartment in Benz Circle"` for ₹54,00,000. A customer (**Ananya**) registers on `/register`, searches on `/search` for **2BHK Apartments in Vijayawada**, clicks into the Benz Circle listing, views the photos and OpenStreetMap location, sends a question (*"Is covered parking included?"*), and requests a site visit for **2027-04-10 at 16:30**. Ravi sees two new notifications in his dashboard, replies to her enquiry, and clicks **Approve** on the site visit. Ananya immediately sees `APPROVED` in **My Visits** and receives a notification. If Ananya later buys the apartment, Ravi records the deal in the **Deals** tab—marking the apartment `SOLD` so future buyers no longer see it in search results.

---

## PART 2: Technology Stack (Verified from Actual Files)

All dependencies below were inspected directly from `frontend/package.json`, each service's `pom.xml`, `application.properties`, and source files.

| Category | Technology Name | Version | Purpose | Why Used | Where Used in Project | Communication / Interaction |
|---|---|---|---|---|---|---|
| **Frontend Framework** | React | `^18.3.1` | Component-based Single Page Application UI | Industry-standard, simple functional components with Hooks (`useState`, `useEffect`, `useContext`) | `frontend/src/pages/*`, `frontend/src/components/*`, `frontend/src/context/AuthContext.jsx` | Renders UI and updates state from Axios JSON responses |
| **Frontend Routing** | React Router DOM | `^7.1.1` | Client-side page navigation & query params | Supports `<Routes>`, `<Link>`, `useNavigate`, `useParams`, `useSearchParams` | `frontend/src/App.jsx`, `ProtectedRoute.jsx`, `SearchResultsPage.jsx`, dashboards | Maps URLs like `/properties/:id` and `/search?city=...` |
| **Frontend Styling** | Bootstrap | `^5.3.3` | Responsive CSS grid, navbar, cards, tabs, forms, badges | Fast, beginner-friendly UI styling without custom CSS complexity | Imported in `frontend/src/main.jsx`, used in all JSX pages | Works purely in the browser DOM |
| **HTTP Client (Frontend)** | Axios | `^1.7.9` | Promise-based REST API calls | Easy request/response interceptors for automatically attaching JWT headers | `frontend/src/api/axiosClient.js`, all pages | Sends JSON/multipart HTTP requests to Vite proxy (`localhost:5173`) |
| **Frontend Build / Dev Proxy** | Vite & `@vitejs/plugin-react` | `^6.0.5` / `^4.3.4` | Fast dev server, bundler, and API reverse proxy | Replaces an API Gateway during local development via `server.proxy` | `frontend/vite.config.js`, `frontend/package.json` | Forwards `/api/*` and `/uploads/*` to ports `8081`–`8087` |
| **Programming Language (Backend)** | Java | `21` | Backend business logic and REST APIs | LTS version required by Spring Boot 3.4 | `<java.version>21</java.version>` in all 7 `pom.xml` files | Compiled with Maven to JVM bytecode |
| **Programming Language (Frontend)** | JavaScript (ES Modules) | ES2022+ (`"type": "module"`) | React components and client logic | Beginner-friendly without TypeScript overhead | All `.js` and `.jsx` files in `frontend/src/` | Bundled by Vite for the browser |
| **Backend Framework** | Spring Boot (`spring-boot-starter-web`) | `3.4.1` | Embedded Tomcat HTTP servers & REST controllers | Rapid production-ready REST service setup with minimal boilerplate | Parent POM of all 7 services | Exposes JSON endpoints on ports `8081`–`8087` |
| **Security & Authorization** | Spring Security (`spring-boot-starter-security`) | `3.4.1` | Stateless endpoint authorization & BCrypt password encoding | Role-based access rules (`hasRole`, `hasAnyRole`) and filter chain | `SecurityConfig.java` and `JwtAuthFilter.java` in services | Runs before controllers on every HTTP request |
| **JWT Library** | JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | `0.12.6` | Generate and verify signed JWT tokens (`userId`, `role`) | Clean Java API for HMAC-SHA JWT signing & parsing | `JwtUtil.java` in all 7 services | `AuthService` signs tokens; all other services verify with shared `JWT_SECRET` |
| **Input Validation** | Spring Boot Validation (`spring-boot-starter-validation`) | `3.4.1` | Bean Validation (`@NotBlank`, `@Email`, `@NotNull`, `@Positive`, `@Size`) | Declarative DTO input checks before service logic runs | All DB-backed services' DTOs & `@Valid` controller parameters | Returns `400 Bad Request` via `GlobalExceptionHandler` |
| **Database** | MySQL 8 | `8.0` (`mysql-connector-j`) | Relational persistence across 6 separate databases | Reliable ACID storage with automatic schema creation (`createDatabaseIfNotExist=true`) | Configured in `application.properties` of 6 services (all except `search-service`) | Connected over JDBC (`localhost:3306`) |
| **ORM / Connectivity** | Spring Data JPA / Hibernate | `3.4.1` (Hibernate `6.6.4.Final`) | Java Entity-to-table mapping & repository queries | Eliminates manual SQL boilerplate via `JpaRepository` | `entity/*` and `repository/*` in 6 services | Translates method names into parameterized SQL queries |
| **Inter-Service Communication** | Spring `RestClient` | `3.4.1` | Synchronous HTTP REST calls between microservices | Simple fluent API included in Spring Web 6.1+ (no Feign/Eureka needed) | `RestClientConfig.java` & services (`Auth`, `User`, `Property`, `Search`, `Enquiry`, `Visit`) | Sends JSON requests with `X-Internal-Key` header to `http://localhost:808x/internal/...` |
| **Image Storage** | Local Filesystem (`java.nio.file`) + Spring Resource Handler | JDK 21 / Spring MVC | Saves uploaded JPG/PNG images and placeholder seed PNGs (`java.awt.image`) | Simple local disk persistence without cloud S3 setup | `PropertyService.java`, `DataSeeder.java`, `WebConfig.java`, `c:/WTN/uploads/` | Stored on disk; URLs stored in `property_images`; served at `/uploads/**` |
| **Notification System** | Custom `NotificationService` (MySQL-backed REST) | Built-in | Stores in-app notifications (`NEW_ENQUIRY`, `ENQUIRY_REPLY`, `VISIT_REQUEST`, `VISIT_STATUS`) | Meets requirement without external email/SMS providers | `notification-service` (`8087`) & `NotificationsPanel.jsx` | Called via `RestClient` from `EnquiryService` and `VisitService` |
| **Map Integration** | OpenStreetMap Embed (`<iframe>`) | Public Embed | Displays interactive map pin on Property Details | Zero API key setup compared to Google Maps | `frontend/src/components/MapEmbed.jsx` | Browser loads OSM embed using `latitude` & `longitude` |
| **Build Tools** | Apache Maven & npm | Maven `3.9+`, npm | Compiles Java services and bundles React app | Standard build tools for Spring Boot and Vite | `*/pom.xml` and `frontend/package.json` | Run via `mvn spring-boot:run`, `mvn compile`, `npm run dev` |
| **Dev & Automation Scripts** | PowerShell scripts | Windows PowerShell | One-command launch/stop of all 8 processes | Avoids opening and typing into 8 terminals manually | `scripts/start-all.ps1`, `scripts/stop-all.ps1` | Starts/stops Java & Node processes by directory/port |

### Technologies Explicitly NOT Implemented (Verified Absent)
- **Service Discovery (Eureka)**: Not used; services use hardcoded `localhost` URLs in `application.properties`.
- **API Gateway (Spring Cloud Gateway)**: Not used; Vite dev proxy handles browser routing.
- **Config Server / Docker / Redis / Kafka / RabbitMQ**: Not used anywhere in `pom.xml` or config files.
- **Automated Testing Frameworks**: No JUnit tests in `src/test/` and no Jest/Vitest/Cypress tests in `frontend/`. Verification was done via Maven compilation, Vite production builds, and PowerShell REST API calls.

---

## PART 9: Functional Modules Summary

| # | Module | Status | Primary Service(s) | Frontend Page(s) |
|---|---|---|---|---|
| 1 | Customer, Agent & Owner Registration + Login | **Completed** | `AuthService` (8081), `UserService` (8082) | `RegisterPage.jsx`, `LoginPage.jsx`, `ProfilePage.jsx` |
| 2 | Property Listing Management (CRUD + Status) | **Completed** | `PropertyService` (8083) | `ListerDashboardPage.jsx` |
| 3 | Property Image Upload (Max 5 JPG/PNG, 2 MB) | **Completed** | `PropertyService` (8083) | `ListerDashboardPage.jsx`, `PropertyDetailsPage.jsx` |
| 4 | Property Search & Filtering (Stateless) | **Completed** | `SearchService` (8084), `PropertyService` (8083) | `HomePage.jsx`, `SearchResultsPage.jsx` |
| 5 | Location-Based Details & Similar Properties | **Completed** | `PropertyService` (8083) | `PropertyDetailsPage.jsx`, `MapEmbed.jsx` |
| 6 | Property Enquiry Management | **Completed** | `EnquiryService` (8085), `NotificationService` (8087) | `PropertyDetailsPage.jsx`, `CustomerDashboardPage.jsx`, `ListerDashboardPage.jsx` |
| 7 | Site Visit Scheduling (No past dates / no conflicts) | **Completed** | `VisitService` (8086), `NotificationService` (8087) | `PropertyDetailsPage.jsx`, `CustomerDashboardPage.jsx`, `ListerDashboardPage.jsx` |
| 8 | Rental & Sale Management (Deals) | **Completed** | `PropertyService` (8083), `UserService` (8082) | `ListerDashboardPage.jsx` (`Deals` tab) |
| 9 | Admin Dashboard (Stats, User Toggle, Listing Removal) | **Completed** | `User`, `Property`, `Enquiry`, `Visit`, `Auth` services | `AdminDashboardPage.jsx` |

*(Detailed per-module code walkthroughs are documented in [Microservices Explanation](MICROSERVICES_EXPLANATION.md) and [Project Workflow](PROJECT_WORKFLOW.md).)*

---

## PART 16: Project Limitations & Future Enhancements

### Current Limitations
1. **Hardcoded Local Service URLs**: `application.properties` points to `http://localhost:808x`—no service discovery or load balancing.
2. **Synchronous Coupling on Internal Calls**: If `UserService` is down, `AuthService` cannot register new users (rolls back `AuthUser`); if `PropertyService` is down, `SearchService`, `EnquiryService`, and `VisitService` cannot fetch property data.
3. **No Distributed Transactions (2PC/Saga)**: `UserService` updates `user_db` and then calls `AuthService`; `PropertyService` deletes properties without cascading deletes to `enquiry_db` or `visit_db`.
4. **Polling-Free In-App Notifications Only**: Notifications require page load or refresh (`GET /api/notifications/my`); no WebSockets, email, or SMS alerts exist.
5. **Local Disk Image Storage**: Images saved in `c:/WTN/uploads` do not automatically replicate across multiple servers.
6. **No Automated Test Suite or Refresh Tokens**: No JUnit/React Testing Library tests; JWT expires after 24 hours (`86400000` ms) with no refresh token flow.
7. **No Pagination**: `GET /api/search`, `/api/users/admin/all`, and `/api/properties/admin/all` load full lists into memory.

### Proposed Future Enhancements (Not Currently Implemented)
- **Payment Integration**: Booking token / rent deposit via Razorpay or Stripe.
- **Real-Time Chat & Push Notifications**: WebSockets / STOMP for live buyer-agent messaging and instant notification bell updates.
- **Email & SMS Alerts**: JavaMailSender / Twilio integration inside `NotificationService`.
- **Pagination & Caching**: Spring Data `Pageable` on listings/search plus Redis caching in `SearchService`.
- **Cloud Storage & Deployment**: Amazon S3 for images, Docker Compose / Kubernetes manifests, and an API Gateway + Eureka for production deployment.
- **Automated Testing**: JUnit 5 + MockMvc tests per microservice and React Testing Library / Playwright end-to-end tests.
