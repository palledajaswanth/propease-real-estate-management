# Microservices, Folder Structure, Frontend & Security — PropEase

This document covers **PART 5 (Detailed Microservice Explanation)**, **PART 6 (Complete Project Folder Structure)**, **PART 12 (Frontend Implementation)**, and **PART 13 (Error Handling and Security)**.

---

## PART 5: Detailed Explanation of Each Microservice

### 5.1 AuthService (Port `8081`)
- **What & Why**: Handles user signup, password hashing, login verification, and JWT issuance. Isolates password hashes (`auth_users`) away from public profile fields (`user_profiles`).
- **Main Responsibilities**:
  - Register `CUSTOMER`, `AGENT`, or `OWNER` (explicitly blocks `ADMIN` registration).
  - Hash passwords with `BCryptPasswordEncoder`.
  - Verify credentials and reject `enabled = false` accounts (`403 Forbidden`).
  - Generate HMAC-SHA JWT tokens containing `sub` (email), `userId`, and `role` (`jwt.expiration-ms=86400000` / 24 hours).
  - Call `UserService` (`POST /internal/users`) via `RestClient` during registration—and roll back `auth_users` if profile creation fails.
  - Seed 6 demo accounts idempotently via `DataSeeder`.
- **Packages & Key Classes (`com.realestate.auth`)**:
  - `AuthServiceApplication`: Loads `.env` before starting Spring Boot.
  - `controller/AuthController`: `/api/auth/register`, `/api/auth/login`, `/internal/auth/users/{id}/status`.
  - `service/AuthService`: Business logic, BCrypt checks, rollback on `UserService` failure.
  - `repository/AuthUserRepository`: `findByEmail`, `existsByEmail`.
  - `entity/AuthUser`, `entity/Role` (`CUSTOMER`, `AGENT`, `OWNER`, `ADMIN`).
  - `dto/`: `RegisterRequest`, `LoginRequest`, `AuthResponse`, `UserProfilePayload`.
  - `config/`: `SecurityConfig`, `JwtUtil`, `InternalKeyFilter`, `RestClientConfig`, `DataSeeder`.
  - `exception/`: `ApiException`, `GlobalExceptionHandler`.
- **Frontend Usage**: `AuthContext.jsx` calls `/api/auth/login` and `/api/auth/register` from `LoginPage.jsx` and `RegisterPage.jsx`.

### 5.2 UserService (Port `8082`)
- **What & Why**: Manages user profile details (`fullName`, `phone`, `city`, and `agencyName` for `AGENT`s) and Admin user governance.
- **Main Responsibilities**:
  - Authenticated users view (`GET /api/users/me`) and edit (`PUT /api/users/me`) their profiles.
  - Admin lists all users (`GET /api/users/admin/all`), retrieves counts by role (`GET /api/users/admin/stats`), and enables/disables users (`PUT /api/users/admin/{id}/status`, preventing self-disable).
  - Syncs `enabled` status back to `AuthService` via `PUT /internal/auth/users/{id}/status`.
  - Exposes `/internal/users`, `/internal/users/{id}`, and `/internal/users/by-email` for `AuthService`, `PropertyService`, `EnquiryService`, and `VisitService`.
  - `DataSeeder` seeds matching profiles with IDs `1..6`.
- **Packages & Key Classes (`com.realestate.user`)**:
  - `controller/UserController`, `controller/InternalUserController`.
  - `service/UserService`.
  - `repository/UserProfileRepository` (`findByEmail`, `existsByEmail`, `countByRole`).
  - `entity/UserProfile` (PK `id` matches `AuthUser.id`).
  - `dto/UpdateProfileRequest`.
  - `config/`: `SecurityConfig`, `JwtAuthFilter`, `JwtUtil`, `InternalKeyFilter`, `RestClientConfig`, `DataSeeder`.

### 5.3 PropertyService (Port `8083`)
- **What & Why**: Core domain service for property listings, local image uploads, location metadata, rental/sale deals, and admin listing moderation.
- **Main Responsibilities**:
  - Public read endpoints: featured available listings, single property details, up to 4 similar available properties in the same city & locality, and public `/uploads/**` static serving (`WebConfig`).
  - `AGENT`/`OWNER` CRUD with strict `ownerId` ownership checks.
  - Local file upload (`POST /api/properties/{id}/images`): max 5 images per property, JPG/PNG only (`image/jpeg`, `image/jpg`, `image/png`), max 2 MB each (`spring.servlet.multipart.max-file-size=2MB`), saved with UUID filenames under `${UPLOAD_DIR}/{propertyId}/`.
  - Deal recording (`DealService` + `DealController`): validates ownership, looks up customer email via `UserService` (`/internal/users/by-email`), requires `leaseStartDate` & `leaseEndDate` (`end > start`) for `RENT`, saves `Deal`, and updates property status to `SOLD` or `RENTED`.
  - `DataSeeder`: creates 10 Vijayawada properties (including 2BHK apartments for sale & rent across Benz Circle, Patamata, Gunadala, Moghalrajpuram) and generates placeholder PNGs in `c:/WTN/uploads/seed/`.
- **Packages & Key Classes (`com.realestate.property`)**:
  - `controller/`: `PropertyController`, `DealController`, `InternalPropertyController`.
  - `service/`: `PropertyService`, `DealService`.
  - `repository/`: `PropertyRepository`, `PropertyImageRepository`, `DealRepository`.
  - `entity/`: `Property`, `PropertyImage`, `Deal`, `PropertyType`, `ListingType`, `PropertyStatus`.
  - `dto/`: `PropertyRequest`, `DealRequest`, `UserSummaryDto`.
  - `config/`: `SecurityConfig`, `JwtAuthFilter`, `JwtUtil`, `InternalKeyFilter`, `RestClientConfig`, `WebConfig`, `DataSeeder`.

### 5.4 SearchService (Port `8084`)
- **What & Why**: Stateless search & filter engine (**no database**) decoupled from `PropertyService`.
- **Main Responsibilities**:
  - Calls `PropertyService` (`GET /internal/properties` with `X-Internal-Key`).
  - Filters strictly for `status == "AVAILABLE"` (automatically hiding `RESERVED`, `SOLD`, and `RENTED` listings).
  - Applies optional filters: `city` (contains), `locality` (contains), `listingType` (`BUY` normalized to `SALE`, or `RENT`), `propertyType`, `bhk`, `minPrice`, `maxPrice`.
  - Sorts by `price_asc`, `price_desc`, or `newest` (default).
- **Packages & Key Classes (`com.realestate.search`)**:
  - `controller/SearchController`, `service/SearchService`, `dto/PropertyDto`, `dto/PropertyImageDto`, `config/` (`SecurityConfig`, `JwtAuthFilter`, `JwtUtil`, `RestClientConfig`), `exception/GlobalExceptionHandler`.

### 5.5 EnquiryService (Port `8085`)
- **What & Why**: Manages customer enquiries and lister replies.
- **Main Responsibilities**:
  - `CUSTOMER` submits enquiry (`POST /api/enquiries`): fetches property title & `ownerId` from `PropertyService` and customer name/email from `UserService`, saves with `status = NEW`, and sends `NEW_ENQUIRY` notification to lister via `NotificationService`.
  - `AGENT`/`OWNER` views received enquiries (`GET /api/enquiries/received`), replies (`PUT /api/enquiries/{id}/reply` → sets `RESPONDED` and notifies customer with `ENQUIRY_REPLY`), or closes (`PUT /api/enquiries/{id}/close` → sets `CLOSED`).
  - `ADMIN` retrieves counts (`GET /api/enquiries/admin/stats`).
- **Packages & Key Classes (`com.realestate.enquiry`)**:
  - `controller/EnquiryController`, `service/EnquiryService`, `repository/EnquiryRepository`, `entity/Enquiry`, `entity/EnquiryStatus`, `dto/` (`CreateEnquiryRequest`, `ReplyEnquiryRequest`, `PropertySummaryDto`, `UserSummaryDto`).

### 5.6 VisitService (Port `8086`)
- **What & Why**: Handles site visit booking and slot conflict enforcement.
- **Main Responsibilities**:
  - `CUSTOMER` requests visit (`POST /api/visits`) only for `AVAILABLE` properties and only for **future** date/time (`LocalDateTime.of(date, time).isAfter(LocalDateTime.now())`). Sends `VISIT_REQUEST` notification to lister.
  - `CUSTOMER` can cancel (`PUT /api/visits/{id}/cancel`), notifying lister.
  - `AGENT`/`OWNER` can approve, reject, mark completed (`PUT /api/visits/{id}/status`), or reschedule (`PUT /api/visits/{id}/reschedule`).
  - **Double-Booking Prevention**: Before setting `APPROVED`, `checkApprovedConflict(...)` queries `existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot(...)` and returns `409 Conflict` if another visit is already `APPROVED` for that property, date, and time.
  - Sends `VISIT_STATUS` notification to the customer on every status update/reschedule.

### 5.7 NotificationService (Port `8087`)
- **What & Why**: Stores and serves in-app notifications without external email/SMS gateways.
- **Main Responsibilities**:
  - Receives internal POSTs at `/internal/notifications` (protected by `X-Internal-Key`) from `EnquiryService` and `VisitService`.
  - Lets any authenticated user fetch their notifications (`GET /api/notifications/my`, ordered newest first), mark one read (`PUT /api/notifications/{id}/read` with ownership check), or mark all read (`PUT /api/notifications/read-all`).

---

## PART 6: Complete Project Folder Structure

```text
c:\WTN\
├── .env                               # Local DB password & keys (git-ignored)
├── .env.example                       # Template for required environment variables
├── .gitignore                         # Ignores .env, target/, node_modules/, dist/, uploads/*
├── README.md                          # Project overview & quick start
├── docs\                              # Complete academic & technical documentation
├── scripts\
│   ├── init-databases.sql             # SQL script to create all 6 MySQL databases
│   ├── start-all.ps1                  # Starts all 7 Spring Boot services + Vite frontend
│   └── stop-all.ps1                   # Stops listeners on ports 8081-8087 & 5173
├── uploads\seed\                      # Seeded placeholder PNGs (created by PropertyService)
│
├── frontend\
│   ├── index.html                     # HTML shell loading /src/main.jsx
│   ├── package.json                   # React, Router, Axios, Bootstrap, Vite dependencies
│   ├── vite.config.js                 # Dev server (:5173) + proxy to ports 8081-8087
│   └── src\
│       ├── main.jsx                   # Imports Bootstrap CSS/JS, wraps App with BrowserRouter & AuthProvider
│       ├── App.jsx                    # Route table + ProtectedRoute wrappers
│       ├── index.css                  # Minimal styling (.hero-banner)
│       ├── api\
│       │   ├── axiosClient.js         # Axios instance + Bearer JWT request interceptor + 401 handler
│       │   ├── errorHelper.js         # Extracts readable backend/network error messages
│       │   └── formatters.js          # INR currency formatting & Bootstrap status badge helpers
│       ├── context\
│       │   └── AuthContext.jsx        # Stores token & user in React state + localStorage
│       ├── components\
│       │   ├── Navbar.jsx             # Role-aware responsive Bootstrap navbar
│       │   ├── ProtectedRoute.jsx     # Redirects guests to /login; shows Access Denied on role mismatch
│       │   ├── PropertyCard.jsx       # Reusable listing card with thumbnail, badges, price
│       │   ├── MapEmbed.jsx           # OpenStreetMap iframe component
│       │   └── NotificationsPanel.jsx # Reusable notification list with Mark Read / Mark All Read
│       └── pages\
│           ├── HomePage.jsx           # Hero quick search bar + Available Properties grid
│           ├── RegisterPage.jsx       # Signup form for Customer, Agent (with Agency Name), Owner
│           ├── LoginPage.jsx          # Sign-in form redirecting by role
│           ├── SearchResultsPage.jsx  # Sidebar filters + URL search params + results grid
│           ├── PropertyDetailsPage.jsx# Gallery, specs, map, Enquire form, Schedule Visit form, Similar list
│           ├── CustomerDashboardPage.jsx # Tabs: My Enquiries, My Visits, Notifications
│           ├── ListerDashboardPage.jsx   # Tabs: My Listings (+Images), Enquiries, Visit Requests, Deals, Notifications
│           ├── AdminDashboardPage.jsx    # Tabs: Overview & Stats, Manage Users, Manage Listings
│           └── ProfilePage.jsx           # View & edit logged-in profile
│
├── auth-service\                      # Port 8081 (com.realestate.auth)
├── user-service\                      # Port 8082 (com.realestate.user)
├── property-service\                  # Port 8083 (com.realestate.property)
├── search-service\                    # Port 8084 (com.realestate.search)
├── enquiry-service\                   # Port 8085 (com.realestate.enquiry)
├── visit-service\                     # Port 8086 (com.realestate.visit)
└── notification-service\              # Port 8087 (com.realestate.notification)
```

---

## PART 12: Frontend Implementation Details

- **Architecture**: Functional React components using `useState`, `useEffect`, `useContext`, and React Router hooks (`useNavigate`, `useParams`, `useSearchParams`).
- **State & Auth**: `AuthContext` persists `token` and `user` (`userId`, `email`, `fullName`, `role`) in `localStorage`.
- **HTTP Interceptors (`axiosClient.js`)**:
  - *Request interceptor*: Reads `localStorage.getItem('token')` and injects `Authorization: Bearer <token>`.
  - *Response interceptor*: On HTTP `401` (for non-login URLs), clears stale `token` and `user` from `localStorage`.
- **Route Guards (`ProtectedRoute.jsx`)**:
  - `/customer/dashboard`: `['CUSTOMER']`
  - `/lister/dashboard`: `['AGENT', 'OWNER']`
  - `/admin/dashboard`: `['ADMIN']`
  - `/profile`: Any authenticated user
- **Image Rendering**: Uses relative URLs like `/uploads/seed/prop_1_1.png` or `/uploads/{id}/{uuid}.jpg`, which Vite proxies to `PropertyService` (`8083`).
- **Responsive Design**: Uses Bootstrap 5 (`container`, `row`, `col-sm-*`, `col-md-*`, `col-lg-*`, `navbar-expand-lg`, `table-responsive`, `d-flex flex-wrap`) so every page works cleanly on mobile and desktop screens.

---

## PART 13: Error Handling & Security

### Implemented Protections
1. **Input Validation**: Bean Validation annotations (`@NotBlank`, `@Email`, `@Size(min=6)`, `@NotNull`, `@Positive`) validated via `@Valid` in controllers; `MethodArgumentNotValidException` returns clean `400 Bad Request` `{ "message": "..." }` via `GlobalExceptionHandler`.
2. **Global Exception Handling**: Every microservice has `GlobalExceptionHandler` (`@RestControllerAdvice`) handling `ApiException`, validation errors, `MaxUploadSizeExceededException` (`PropertyService`), and unexpected exceptions uniformly.
3. **Authentication & Password Security**: BCrypt hashing in `AuthService`; HMAC-SHA JWT tokens signed with `${JWT_SECRET}` and validated by `JwtAuthFilter` in all downstream services.
4. **Authorization & Ownership Checks**:
   - Endpoint-level role rules in `SecurityConfig` (`hasRole`, `hasAnyRole`).
   - Record-level ownership checks in services (e.g., `PropertyService.checkOwnership`, `DealService`, `EnquiryService`, `VisitService`, `NotificationService`).
5. **Internal API Protection**: `InternalKeyFilter` enforces `X-Internal-Key == ${INTERNAL_API_KEY}` on `/internal/**`, and Vite never proxies `/internal`.
6. **SQL Injection Prevention**: All database access uses Spring Data JPA derived queries (`findBy...`, `existsBy...`), which compile to parameterized PreparedStatements.
7. **File Upload Validation**: Checks count (`<= 5`), size (`<= 2 MB`), MIME type (`image/jpeg`, `image/jpg`, `image/png`), and file extension (`.jpg`, `.jpeg`, `.png`), and renames files with `UUID.randomUUID()` to prevent path traversal or filename collisions.
8. **CORS**: Avoided in development because Vite proxies all `/api/*` and `/uploads/*` requests on the same origin (`http://localhost:5173`).

### Security Improvements to Consider for Production
- Add a Spring `CorsConfigurationSource` if frontend and backend are ever hosted on different domains without a reverse proxy.
- Use shorter JWT lifetimes with refresh tokens or token revocation when an admin disables a user (currently, disabling blocks new logins immediately, while an already-issued JWT remains valid until expiry).
- Inspect image file magic bytes in addition to MIME type and extension.
