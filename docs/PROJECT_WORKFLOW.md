# Authentication, Functional Modules & End-to-End Workflow — PropEase

This document covers **PART 8 (JWT Authentication & Authorization)**, **PART 9 (All 9 Functional Modules)**, and **PART 10 (Complete End-to-End Workflow)**.

---

## PART 8: JWT Authentication and Authorization

### Step-by-Step Authentication Lifecycle
1. **User Registration (`POST /api/auth/register`)**:
   - User submits `RegisterRequest` from `RegisterPage.jsx`.
   - `AuthService.register()` trims/lowercases the email, rejects duplicate emails (`400`), rejects `ADMIN` role (`400`), requires `agencyName` when `role == AGENT`, hashes the password with `BCryptPasswordEncoder`, saves `AuthUser` in `auth_db`, and calls `UserService` (`POST /internal/users`) to save `UserProfile` in `user_db` with the same `id`. If `UserService` fails, `AuthService` deletes the `AuthUser` row (`503`).
2. **Login & Verification (`POST /api/auth/login`)**:
   - `AuthService.login()` looks up `AuthUser` by email (`401` if missing), checks `passwordEncoder.matches(raw, hash)` (`401` if mismatch), and checks `user.isEnabled()` (`403` if disabled by Admin).
   - Fetches `fullName` from `UserService` (`/internal/users/{id}`).
3. **JWT Generation (`JwtUtil.generateToken`)**:
   - Signs a JJWT token with `${JWT_SECRET}` containing `subject` (`email`), `userId` claim, `role` claim, `issuedAt`, and `expiration` (24 hours).
4. **Frontend Token Storage & Transmission**:
   - `AuthContext.saveSession()` stores `token` and `user` JSON in `localStorage`.
   - `axiosClient.js` request interceptor attaches `Authorization: Bearer <token>` on every outgoing API request.
5. **JWT Validation in Every Microservice (`JwtAuthFilter`)**:
   - Reads the `Authorization: Bearer ...` header, verifies the HMAC signature using `${JWT_SECRET}`, extracts `userId` and `role`, and populates `SecurityContextHolder` with `UsernamePasswordAuthenticationToken(userId, null, [ROLE_<role>])`.
6. **Role-Based Access & Logout**:
   - `SecurityConfig` checks roles (`hasRole("CUSTOMER")`, `hasAnyRole("AGENT", "OWNER")`, `hasRole("ADMIN")`).
   - On the frontend, `ProtectedRoute.jsx` checks `isAuthenticated` and `allowedRoles`.
   - Clicking **Logout** calls `AuthContext.logout()`, removing `token` and `user` from `localStorage` and redirecting to `/login`.

```mermaid
sequenceDiagram
    actor U as User (Browser)
    participant FE as React Frontend (:5173)
    participant Auth as AuthService (:8081)
    participant User as UserService (:8082)
    participant Prop as PropertyService (:8083)

    U->>FE: Submit Login Form (email, password)
    FE->>Auth: POST /api/auth/login
    Auth->>Auth: Verify BCrypt hash & enabled flag
    Auth->>User: GET /internal/users/{id} (X-Internal-Key)
    User-->>Auth: fullName
    Auth->>Auth: JwtUtil.generateToken(userId, email, role)
    Auth-->>FE: 200 OK { token, userId, email, fullName, role }
    FE->>FE: Save token & user in localStorage
    U->>FE: Open Protected Page (/lister/dashboard)
    FE->>Prop: GET /api/properties/my (Authorization: Bearer token)
    Prop->>Prop: JwtAuthFilter validates JWT -> sets ROLE_AGENT & userId
    Prop-->>FE: 200 OK [my properties]
```

---

## PART 9: Detailed Functional Modules

1. **Customer, Agent & Owner Registration (`AuthService`, `UserService`, `RegisterPage.jsx`) — Completed**:
   - Validates email, password (`>= 6` chars), phone, role (`CUSTOMER`/`AGENT`/`OWNER`), and `agencyName` (for `AGENT`).
2. **Property Listing Management (`PropertyService`, `ListerDashboardPage.jsx`) — Completed**:
   - Create/Edit/Delete listings and update status (`AVAILABLE`, `RESERVED`, `SOLD`, `RENTED`). Enforces `ownerId == userId` on edits/deletes (Admin can also delete).
3. **Property Image Upload (`PropertyService`, `ListerDashboardPage.jsx`) — Completed**:
   - Enforces max 5 images per property, `.jpg`/`.jpeg`/`.png` only, max 2 MB each, stored in `${UPLOAD_DIR}/{propertyId}/` and served at `/uploads/**`.
4. **Property Search & Filtering (`SearchService`, `HomePage.jsx`, `SearchResultsPage.jsx`) — Completed**:
   - Stateless filtering on `AVAILABLE` properties by `city`, `locality`, `listingType` (`BUY`->`SALE`/`RENT`), `propertyType`, `bhk`, `minPrice`, `maxPrice`, and sorting (`newest`, `price_asc`, `price_desc`).
5. **Location-Based Details & Similar Properties (`PropertyService`, `PropertyDetailsPage.jsx`, `MapEmbed.jsx`) — Completed**:
   - Displays full address, pincode, interactive OpenStreetMap iframe using `latitude`/`longitude`, and up to 4 available properties in the same `city` & `locality`.
6. **Property Enquiry Management (`EnquiryService`, `NotificationService`, `PropertyDetailsPage.jsx`, `CustomerDashboardPage.jsx`, `ListerDashboardPage.jsx`) — Completed**:
   - Customer submits (`NEW`) → Lister replies (`RESPONDED`) → Lister closes (`CLOSED`).
7. **Site Visit Scheduling (`VisitService`, `NotificationService`, `PropertyDetailsPage.jsx`, dashboards) — Completed**:
   - Future-only validation, `AVAILABLE`-only property check, conflict check (`409` if another visit is already `APPROVED` at same property/date/time), plus Approve, Reject, Reschedule, Cancel, and Mark Completed.
8. **Rental & Sale Management (`DealService`, `DealController`, `ListerDashboardPage.jsx`) — Completed**:
   - Records `SALE` or `RENT` deals (with mandatory `leaseStartDate` and `leaseEndDate` for `RENT`), looks up customer via `UserService`, and sets property status to `SOLD` or `RENTED` so it disappears from search.
9. **Admin Dashboard (`AdminDashboardPage.jsx` + Admin endpoints in `User`, `Property`, `Enquiry`, `Visit` services) — Completed**:
   - Displays live counts across 4 databases, enables/disables users (syncing to `AuthService`), and deletes listings.

---

## PART 10: Complete End-to-End Workflow (Vijayawada 2BHK Scenario)

**Scenario**: A customer searches for a **2BHK apartment in Vijayawada**, views details, submits an enquiry, schedules a site visit, and the agent sees the notification and approves the visit.

### Step-by-Step Trace (Frontend → Backend → Database)

| Step | Action | Frontend Component | API Endpoint | Backend Service & Controller | Service & Repository Call | Response / Effect |
|---|---|---|---|---|---|---|
| 1 | Open app | `HomePage.jsx` | `GET /api/properties/featured` | `PropertyService` → `PropertyController.getFeatured()` | `PropertyService.getFeaturedProperties()` → `PropertyRepository.findByStatusOrderByCreatedAtDesc(AVAILABLE)` | Displays 10 seeded available properties |
| 2 | Register / Login as Customer | `RegisterPage.jsx` / `LoginPage.jsx` | `POST /api/auth/register` or `/login` | `AuthService` → `AuthController` | `AuthService.register()` / `login()` → `AuthUserRepository` + `UserService` | Returns JWT; stored in `localStorage` |
| 3 | Search `Vijayawada`, `APARTMENT`, `2 BHK` | `HomePage.jsx` → `SearchResultsPage.jsx` | `GET /api/search?city=Vijayawada&propertyType=APARTMENT&bhk=2` | `SearchService` → `SearchController.search()` | `SearchService.search()` calls `PropertyService /internal/properties`, filters `AVAILABLE` + criteria | Returns 8 matching 2BHK apartments |
| 4 | Select property & view details + map + images | `PropertyCard.jsx` → `PropertyDetailsPage.jsx` | `GET /api/properties/1`, `/api/properties/1/similar`, `/uploads/seed/prop_1_1.png` | `PropertyService` → `PropertyController.getById()` & `getSimilar()` | `PropertyRepository.findById(1)` & `findTop4ByCityIgnoreCase...` | Renders gallery, OpenStreetMap (`16.4971, 80.6542`), and similar Benz Circle flats |
| 5 | Submit enquiry | `PropertyDetailsPage.jsx` | `POST /api/enquiries` | `EnquiryService` → `EnquiryController.create()` | `EnquiryService.createEnquiry()` → `EnquiryRepository.save()` + `NotificationService /internal/notifications` | Saves `NEW` enquiry (`enquiry_db`) & creates `NEW_ENQUIRY` notification for Agent 1 |
| 6 | Schedule site visit (`2027-04-10`, `16:30`) | `PropertyDetailsPage.jsx` | `POST /api/visits` | `VisitService` → `VisitController.schedule()` | `VisitService.scheduleVisit()` validates future date + `AVAILABLE` → `SiteVisitRepository.save()` + `NotificationService` | Saves `REQUESTED` visit (`visit_db`) & creates `VISIT_REQUEST` notification for Agent 1 |
| 7 | Agent views notification & approves visit | `ListerDashboardPage.jsx` | `GET /api/notifications/my`, `PUT /api/visits/{id}/status` | `NotificationService` (8087) & `VisitService` (8086) | `VisitService.updateVisitStatus()` checks ownership & `existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot` → updates `APPROVED` + notifies Customer | Visit becomes `APPROVED`; `VISIT_STATUS` notification saved in `notification_db` |
| 8 | Customer sees `APPROVED` & notification | `CustomerDashboardPage.jsx` | `GET /api/visits/my`, `GET /api/notifications/my` | `VisitService` & `NotificationService` | `SiteVisitRepository.findByCustomerIdOrderByCreatedAtDesc()` & `NotificationRepository.findByUserIdOrderByCreatedAtDesc()` | Customer sees `APPROVED` badge & `"Site Visit APPROVED"` notification |

### End-to-End Sequence Diagram

```mermaid
sequenceDiagram
    actor Cust as Customer
    actor Agent as Agent 1
    participant FE as React Frontend (:5173)
    participant Auth as AuthService (:8081)
    participant Search as SearchService (:8084)
    participant Prop as PropertyService (:8083)
    participant Enq as EnquiryService (:8085)
    participant Visit as VisitService (:8086)
    participant Notif as NotificationService (:8087)

    Cust->>FE: Register / Login
    FE->>Auth: POST /api/auth/register
    Auth-->>FE: 201 Created { token, userId, role: CUSTOMER }

    Cust->>FE: Search city=Vijayawada, type=APARTMENT, bhk=2
    FE->>Search: GET /api/search?city=Vijayawada&propertyType=APARTMENT&bhk=2
    Search->>Prop: GET /internal/properties
    Prop-->>Search: All properties
    Search-->>FE: 200 OK [Available 2BHK Vijayawada apartments]

    Cust->>FE: Open "2BHK Modern Apartment in Benz Circle"
    FE->>Prop: GET /api/properties/1 & /similar & /uploads/seed/...
    Prop-->>FE: Property details, images, coordinates, similar listings

    Cust->>FE: Submit Enquiry
    FE->>Enq: POST /api/enquiries (Bearer token)
    Enq->>Prop: GET /internal/properties/1
    Enq->>Notif: POST /internal/notifications (NEW_ENQUIRY -> Agent)
    Enq-->>FE: 201 Created (status=NEW)

    Cust->>FE: Schedule Visit (2027-04-10 16:30)
    FE->>Visit: POST /api/visits (Bearer token)
    Visit->>Prop: GET /internal/properties/1
    Visit->>Notif: POST /internal/notifications (VISIT_REQUEST -> Agent)
    Visit-->>FE: 201 Created (status=REQUESTED)

    Agent->>FE: Login & Open Dashboard
    FE->>Notif: GET /api/notifications/my
    Notif-->>FE: Shows VISIT_REQUEST & NEW_ENQUIRY
    Agent->>FE: Click Approve on Visit Request
    FE->>Visit: PUT /api/visits/{id}/status { status: "APPROVED" }
    Visit->>Visit: Check future date & no overlapping APPROVED slot
    Visit->>Notif: POST /internal/notifications (VISIT_STATUS -> Customer)
    Visit-->>FE: 200 OK (status=APPROVED)

    Cust->>FE: Open My Visits & Notifications
    FE->>Visit: GET /api/visits/my
    FE->>Notif: GET /api/notifications/my
    FE-->>Cust: Displays APPROVED badge & "Site Visit APPROVED" notification
```
