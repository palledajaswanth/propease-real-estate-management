# Viva & Technical Interview Preparation — PropEase (PART 17)

This guide contains **108 viva questions and answers** written in simple, natural spoken English, based strictly on the actual PropEase codebase.

---

## Section 1: Basic Project Questions (Q1–Q9)

**Q1. Explain your project in 2 minutes.**
My project is **PropEase**, a Real Estate Property Management System built with React on the frontend and 7 Java Spring Boot microservices backed by MySQL 8. Property owners and agents can register, list properties with up to 5 photos and map coordinates, reply to customer enquiries, approve or reschedule site visits, and record sale or rental deals. Customers can search available properties, view details and maps, send enquiries, schedule site visits, and get in-app notifications. Admins can monitor stats across all services, enable or disable users, and remove listings.

**Q2. Why did you choose this project?**
Buying or renting a home usually involves messy phone calls, outdated listings, and double-booked visits. I wanted to build a practical, real-world system that solves these exact problems while letting me learn full-stack React, Spring Security with JWT, MySQL, and microservices communication end-to-end.

**Q3. Who are the users (roles) in your system?**
There are four roles: `CUSTOMER`, `AGENT`, `OWNER`, and `ADMIN`. Customers browse, enquire, and book visits. Agents and Owners list and manage properties, respond to enquiries, handle visits, and close deals. Admin oversees the whole platform.

**Q4. Can an Admin register from the Register page?**
No. In `RegisterPage.jsx`, the dropdown only shows `CUSTOMER`, `AGENT`, and `OWNER`. Even if someone calls `POST /api/auth/register` directly with `role: "ADMIN"`, `AuthService.java` explicitly blocks it and returns HTTP 400. One Admin account (`admin@realestate.com`) is seeded automatically at startup.

**Q5. What is the difference between an Owner and an Agent in your project?**
Both can create, edit, and manage their own property listings, upload images, handle enquiries/visits, and record deals. An `AGENT` also has an `agencyName` field (required during registration), such as *"Vijayawada Homes"* or *"Krishna Realty"*, which is displayed on the Property Details page.

**Q6. What types of properties and listings does PropEase support?**
Property types are `APARTMENT`, `HOUSE`, `VILLA`, and `PLOT`. Listing types are `SALE` (shown as Buy) and `RENT`.

**Q7. What statuses can a property have?**
A property can be `AVAILABLE`, `RESERVED`, `SOLD`, or `RENTED`. Only `AVAILABLE` properties appear in `SearchService` results.

**Q8. What sample data is seeded in your project?**
We seed 6 users (1 Admin, 2 Agents, 1 Owner, 2 Customers) and 10 properties in Vijayawada—including multiple 2BHK apartments for both sale and rent in Benz Circle, Patamata, Gunadala, and Moghalrajpuram—along with placeholder PNG images.

**Q9. What happens if you restart the backend services? Does seeding create duplicate data?**
No. Every `DataSeeder` checks `existsByEmail` (in `AuthService` and `UserService`) or `existsByTitle` (in `PropertyService`) before inserting, so restarting never creates duplicates.

---

## Section 2: Project Architecture Questions (Q10–Q18)

**Q10. Why did you use microservices instead of a monolith?**
In a monolith, authentication, search, visits, and properties are tightly coupled in one app and one database. By splitting them into 7 focused microservices, each module is small, easy to understand, owns its own MySQL database, and can be updated or scaled independently.

**Q11. How many services run in PropEase, and what are their ports?**
There are **9 backend Spring Boot apps** plus React Vite and Kafka: `service-registry` (Eureka on `8761`), `api-gateway` (`8080`), `AuthService` (`8081`), `UserService` (`8082`), `PropertyService` (`8083`), `SearchService` (`8084`), `EnquiryService` (`8085`), `VisitService` (`8086`), and `NotificationService` (`8087`), alongside Apache Kafka (`9092`) and React Vite (`5173`).

**Q12. Did you use Eureka, Spring Cloud Gateway, Kafka, Swagger, SLF4J Logging, and JUnit/Mockito?**
Yes. All 7 microservices and `api-gateway` register with **Netflix Eureka (`8761`)**, traffic from React (`5173`) goes through **Spring Cloud Gateway (`8080`)**, notification events flow asynchronously over **Apache Kafka (`9092`)**, every service exposes **Springdoc OpenAPI / Swagger UI (`2.8.5`)**, logs via **SLF4J + Logback** to `c:\WTN\logs\`, and is covered by **47 JUnit 5 + Mockito + MockMvc tests**. We still avoid Docker/Redis for clean local execution on Windows.

**Q13. How does the frontend communicate with 7 different backend ports without CORS errors?**
In `frontend/vite.config.js`, `server.proxy` sends all `/api/*` and `/uploads/*` requests to **API Gateway (`http://localhost:8080`)**, which uses Eureka service names (`lb://...`) and configures centralized CORS (`CorsWebFilter`) strictly for `http://localhost:5173`.

**Q14. How do microservices talk to each other internally?**
For synchronous calls (like `AuthService` creating a profile or `SearchService` fetching properties), services use `@LoadBalanced` Spring `RestClient` with Eureka logical names (`http://user-service`, `http://property-service`) under `/internal/**` protected by `X-Internal-Key`. For asynchronous notifications, `EnquiryService` and `VisitService` publish events (`EnquiryEvent`, `VisitEvent`) to Apache Kafka (`enquiry-events`, `visit-events`), and `NotificationService` consumes them via `@KafkaListener`.

**Q15. Why are `/internal/**` endpoints blocked from browser access?**
`/internal/**` endpoints are meant strictly for service-to-service communication. Neither `vite.config.js` nor `api-gateway` routes exposes `/internal/**`, `JwtAuthGatewayFilter` explicitly rejects any `/internal/**` path and strips spoofed client headers, and `InternalKeyFilter` requires the backend-only `X-Internal-Key` secret.

**Q16. Which microservice has no database, and why?**
`SearchService` (`8084`) has no database. It fetches live property data via Eureka from `PropertyService` (`GET http://property-service/internal/properties`) and performs filtering and sorting in Java so search always stays in sync with `SOLD`/`RENTED` updates.

**Q17. What happens if Apache Kafka (9092) or NotificationService (8087) goes down?**
If Kafka or `NotificationService` is temporarily down, customers and agents can still save enquiries and site visits cleanly without long delays because producer timeouts are short (`max.block.ms=2000`) and failures are caught and logged by `EnquiryService` and `VisitService`.

**Q18. How is the external map shown without a paid Google Maps API key?**
`MapEmbed.jsx` uses a free OpenStreetMap embed `<iframe>` built from each property's `latitude` and `longitude` fields, plus an "Open larger map" link.

---

## Section 3: Java Questions (Q19–Q27)

**Q19. Which Java version does your project use, and why?**
Java 21 (configured via `<java.version>21</java.version>` in every `pom.xml`), because it is the latest Long-Term Support (LTS) release required by Spring Boot 3.4.

**Q20. Where do you use Java enums in your project?**
We use enums for fixed sets of values: `Role` (`CUSTOMER`, `AGENT`, `OWNER`, `ADMIN`), `PropertyType` (`APARTMENT`, `HOUSE`, `VILLA`, `PLOT`), `ListingType` (`SALE`, `RENT`), `PropertyStatus` (`AVAILABLE`, `RESERVED`, `SOLD`, `RENTED`), `EnquiryStatus` (`NEW`, `RESPONDED`, `CLOSED`), and `VisitStatus` (`REQUESTED`, `APPROVED`, `REJECTED`, `CANCELLED`, `COMPLETED`).

**Q21. How do you handle dates and times in Java?**
We use the modern `java.time` API: `LocalDate` for visit dates, deal dates, and lease dates; `LocalTime` for visit times; and `LocalDateTime` for `createdAt`/`updatedAt` timestamps and future-slot validation (`LocalDateTime.of(date, time).isAfter(LocalDateTime.now())`).

**Q22. How did you generate placeholder images in Java without external image files?**
In `PropertyService`'s `DataSeeder.java`, we used Java's built-in `BufferedImage`, `Graphics2D`, and `ImageIO.write(...)` in headless mode (`java.awt.headless=true`) to draw simple PNG cards and save them in `c:\WTN\uploads\seed\`.

**Q23. How do you load `.env` variables in Java when Spring Boot doesn't load `.env` by default?**
Each `*Application.java` class runs a `loadDotEnv()` method in `main()` before `SpringApplication.run(...)`. It reads `.env` line by line and puts keys into `System.setProperty(...)` so Spring's `${DB_PASSWORD}`, `${JWT_SECRET}`, and `${INTERNAL_API_KEY}` placeholders resolve reliably.

**Q24. How do you handle file paths and unique filenames for uploaded images?**
We use `java.nio.file.Path` and `Files.createDirectories(...)`, and generate unique names with `UUID.randomUUID() + "." + ext` so two uploads with the same name (`photo.jpg`) never overwrite each other.

**Q25. Where do you use Java Collections and Streams?**
We use `List`, `ArrayList`, `Map`, `HashMap`, and `LinkedHashMap` (for ordered admin stats), plus Java Streams in `GlobalExceptionHandler` to extract the first validation error message and `Comparator.comparing(...)` in `SearchService` for sorting prices and dates.

**Q26. How do you create custom exceptions in Java?**
Each service defines `ApiException extends RuntimeException` carrying an `HttpStatus` and message, which is thrown by service classes (for example `403 Forbidden`, `404 Not Found`, or `409 Conflict`).

**Q27. Why do entity and DTO classes use wrapper types like `Long` and `Double` instead of primitives `long` and `double`?**
Wrapper classes allow `null` checks—for example, distinguishing an unsaved entity (`id == null`), optional `bhk` or coordinates, and Bean Validation `@NotNull` checks on request DTOs.

---

## Section 4: Spring Boot Questions (Q28–Q36)

**Q28. What Spring Boot version and starters are used?**
Spring Boot `3.4.1`, using `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, and `spring-boot-starter-validation` (SearchService only uses `web` and `security`).

**Q29. What does `@SpringBootApplication` do?**
It combines `@Configuration`, `@EnableAutoConfiguration`, and `@ComponentScan`, automatically setting up embedded Tomcat, Spring MVC, JPA, and Spring Security based on `pom.xml` and `application.properties`.

**Q30. How does dependency injection work in your services and controllers?**
We use constructor injection (for example `public PropertyController(PropertyService propertyService)`), which Spring automatically wires without needing `@Autowired` on single constructors.

**Q31. How do you handle exceptions globally across REST controllers?**
Every service has a `@RestControllerAdvice` class (`GlobalExceptionHandler`) with `@ExceptionHandler` methods for `ApiException`, `MethodArgumentNotValidException`, `MaxUploadSizeExceededException` (in `PropertyService`), and generic `Exception`, returning consistent `{ "message": "..." }` JSON.

**Q32. What is `@Transactional` and where did you use it?**
`@Transactional` ensures multiple database changes succeed or fail together. We used it in `DealService.recordDeal()` (saving the `Deal` and updating `Property.status` to `SOLD`/`RENTED`) and in `PropertyService.uploadImages()` / `deleteImage()`.

**Q33. How does `CommandLineRunner` work in your project?**
Spring Boot runs any `@Component` implementing `CommandLineRunner` right after startup. We used it in `DataSeeder` inside `AuthService`, `UserService`, and `PropertyService` to seed demo users and Vijayawada properties.

**Q34. How do you serve uploaded images publicly from Spring Boot?**
In `PropertyService`, `WebConfig` implements `WebMvcConfigurer` and maps `/uploads/**` to `file:///c:/WTN/uploads/` via `addResourceHandlers`, while `SecurityConfig` permits `GET /uploads/**`.

**Q35. How do you configure `RestClient` in Spring Boot?**
Each service that calls another service defines a `@Bean public RestClient restClient()` in `RestClientConfig.java` and injects it into its `@Service` class.

**Q36. How did you enforce upload file size limits in Spring Boot?**
In `property-service/src/main/resources/application.properties`, we set `spring.servlet.multipart.max-file-size=2MB` and `max-request-size=12MB`, and also check `file.getSize() > 2 * 1024 * 1024` in Java.

---

## Section 5: Microservices Questions (Q37–Q45)

**Q37. Explain each of your 7 microservices in one sentence each.**
1. `AuthService`: Registers/logs in users with BCrypt and issues JWTs.
2. `UserService`: Manages user profiles, agent details, and admin user enable/disable.
3. `PropertyService`: Handles property CRUD, image uploads, similar listings, and sale/rent deals.
4. `SearchService`: Statelessly filters and sorts `AVAILABLE` properties from `PropertyService`.
5. `EnquiryService`: Manages customer enquiries and lister replies.
6. `VisitService`: Handles site visit requests, approvals, rescheduling, and slot conflict checks.
7. `NotificationService`: Stores and serves in-app notifications for enquiries and visits.

**Q38. How does `AuthService` keep `auth_users` and `user_profiles` in sync during registration?**
`AuthService` saves `AuthUser` first to get the auto-generated `id`, then sends `UserProfilePayload` with that exact `id` to `UserService` (`POST /internal/users`). If the `RestClient` call fails, `AuthService` deletes the `AuthUser` row so no orphan account is left behind.

**Q39. When Admin disables a user, how does `UserService` stop them from logging in?**
`UserService` updates `user_profiles.enabled = false` in `user_db` and immediately calls `PUT /internal/auth/users/{id}/status` on `AuthService` to set `auth_users.enabled = false` in `auth_db`. On login, `AuthService` rejects disabled users with HTTP 403.

**Q40. Why do `Enquiry` and `SiteVisit` store `propertyTitle` and `customerName` in their own tables?**
Because microservices have separate databases, `EnquiryService` cannot JOIN `property_db.properties` or `user_db.user_profiles`. Fetching and storing `propertyTitle` and `customerName` at creation time makes listing pages fast and independent.

**Q41. How does `SearchService` work internally?**
`SearchController` accepts optional query params (`city`, `locality`, `listingType`, `propertyType`, `bhk`, `minPrice`, `maxPrice`, `sortBy`), `SearchService` fetches all properties from `PropertyService /internal/properties`, keeps only `status == "AVAILABLE"`, applies matching filters, and sorts the list.

**Q42. What happens in `DealService` when a property is sold or rented?**
`DealService` checks that the logged-in lister owns the property, looks up the customer by email via `UserService` (`/internal/users/by-email`), validates lease dates if it's a rental, saves the `Deal` record, and updates `property.status` to `SOLD` or `RENTED`.

**Q43. How do `EnquiryService` and `VisitService` trigger notifications?**
Both services inject `RestClient` and call `POST http://localhost:8087/internal/notifications` with `X-Internal-Key` whenever an enquiry is created/replied or a visit is requested, cancelled, rescheduled, approved, rejected, or completed.

**Q44. Why didn't you use an API Gateway?**
The project uses React with Vite, and Vite's built-in dev proxy cleanly routes each `/api/<module>` prefix to its microservice port during development, keeping the setup lightweight and avoiding an extra server process.

**Q45. How does Admin Dashboard get stats from 4 different databases?**
`AdminDashboardPage.jsx` uses `Promise.all(...)` to call four admin stats endpoints in parallel: `/api/users/admin/stats`, `/api/properties/admin/stats`, `/api/enquiries/admin/stats`, and `/api/visits/admin/stats`.

---

## Section 6: JWT and Spring Security Questions (Q46–Q54)

**Q46. How does JWT work in your project?**
When a user logs in, `AuthService` creates a signed JSON Web Token containing their `email`, `userId`, and `role`. The React frontend stores it in `localStorage` and sends it in the `Authorization: Bearer <token>` header. Each microservice validates the signature using the shared `JWT_SECRET` and knows who the user is without calling `AuthService` again.

**Q47. What claims are stored inside your JWT?**
The subject (`sub`) is the user's email, plus custom claims `userId` (Long) and `role` (String: `CUSTOMER`, `AGENT`, `OWNER`, or `ADMIN`), along with `issuedAt` and `expiration` (24 hours).

**Q48. What does `JwtAuthFilter` do?**
`JwtAuthFilter` extends `OncePerRequestFilter`. On every request, it checks for `Authorization: Bearer ...`, parses the JWT with `JwtUtil`, extracts `userId` and `role`, and sets `UsernamePasswordAuthenticationToken(userId, null, [ROLE_<role>])` in `SecurityContextHolder`.

**Q49. Why do you use `BCryptPasswordEncoder` instead of plain text or MD5?**
BCrypt automatically adds a random salt per password and uses an adaptive hashing cost factor, making it resistant to rainbow-table and brute-force attacks.

**Q50. Why is CSRF disabled in `SecurityConfig`?**
Because we use stateless REST APIs with JWTs sent in the `Authorization` header (not session cookies), CSRF protection is not needed (`SessionCreationPolicy.STATELESS`).

**Q51. How do you check record ownership, not just user role?**
Spring Security checks the role (e.g., `hasAnyRole("AGENT", "OWNER")`), and then the service layer checks the ID from `Authentication.getPrincipal()` against the database record—for example `if (!property.getOwnerId().equals(userId)) throw new ApiException(HttpStatus.FORBIDDEN, ...)`.

**Q52. How are `/internal/**` endpoints secured?**
In services that expose `/internal/**` (`AuthService`, `UserService`, `PropertyService`, `NotificationService`), `InternalKeyFilter` runs before `UsernamePasswordAuthenticationFilter` and rejects any `/internal/` request whose `X-Internal-Key` header does not match `${INTERNAL_API_KEY}` with HTTP 403.

**Q53. Which endpoints are public without login?**
`POST /api/auth/register`, `POST /api/auth/login`, `GET /api/search`, `GET /api/properties/featured`, `GET /api/properties/{id}`, `GET /api/properties/{id}/similar`, and `GET /uploads/**`.

**Q54. What happens when an Admin disables a user account?**
`AuthUser.enabled` becomes `false`, so `AuthService.login()` throws HTTP 403 (`"Your account is disabled. Please contact admin."`) and refuses to issue a JWT. Also, an Admin is blocked from disabling their own account.

---

## Section 7: REST API Questions (Q55–Q63)

**Q55. What is REST and how is it used in PropEase?**
REST uses standard HTTP methods (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) on resource URLs (`/api/properties`, `/api/enquiries`, `/api/visits`) exchanging JSON payloads.

**Q56. Why did you use both `PUT` and `PATCH` in `PropertyController`?**
`PUT /api/properties/{id}` replaces/updates all editable property fields using `PropertyRequest`, whereas `PATCH /api/properties/{id}/status` updates only the `status` field.

**Q57. How do you validate REST request bodies?**
DTO classes like `RegisterRequest` and `PropertyRequest` use annotations (`@NotBlank`, `@Email`, `@Size`, `@NotNull`, `@Positive`) and controllers annotate `@RequestBody` with `@Valid`. Invalid payloads trigger `400 Bad Request` automatically.

**Q58. What HTTP status codes does your API return?**
`200 OK` for reads/updates/deletes, `201 Created` for register/create/upload/deal/enquiry/visit, `400 Bad Request` for validation/past-date errors, `401 Unauthorized` for bad login, `403 Forbidden` for role/ownership/disabled-account failures, `404 Not Found` for missing records, `409 Conflict` for overlapping approved visits, and `503 Service Unavailable` if a downstream service is unreachable during sync.

**Q59. How does multipart file upload work in `PropertyController`?**
`POST /api/properties/{id}/images` accepts `@RequestParam("files") MultipartFile[] files`, validates count, size, MIME type, and extension, writes files to disk, and returns the created `PropertyImage` JSON list.

**Q60. How does `SearchController` receive optional filters?**
Using `@RequestParam(required = false)` for `city`, `locality`, `listingType`, `propertyType`, `bhk`, `minPrice`, `maxPrice`, and `sortBy` (default `"newest"`).

**Q61. How do you pass the logged-in user's ID to controllers securely?**
We do **not** trust a `userId` sent in the request body. Controllers take `Authentication auth` injected by `JwtAuthFilter` and read `(Long) auth.getPrincipal()` directly from the verified JWT.

**Q62. What is the difference between `GET /api/enquiries/my` and `GET /api/enquiries/received`?**
`/my` is restricted to `CUSTOMER` and returns enquiries sent by that customer; `/received` is restricted to `AGENT` and `OWNER` and returns enquiries addressed to that lister's properties.

**Q63. How does `VisitController` support rescheduling?**
`PUT /api/visits/{id}/reschedule` accepts `RescheduleVisitRequest` (`visitDate`, `visitTime`, `listerNotes`, `approve`), checks that the new slot is in the future and free of approved conflicts, updates the visit, and notifies the customer.

---

## Section 8: Database Questions (Q64–Q72)

**Q64. How many MySQL databases are in your project, and what are their names?**
There are 6 databases: `auth_db`, `user_db`, `property_db`, `enquiry_db`, `visit_db`, and `notification_db`.

**Q65. How are the databases and tables created?**
Each JDBC URL includes `createDatabaseIfNotExist=true` so MySQL creates the database automatically, and `spring.jpa.hibernate.ddl-auto=update` creates/updates tables from `@Entity` classes. We also provide `scripts/init-databases.sql`.

**Q66. Explain the `@OneToMany` and `@ManyToOne` relationship in `property_db`.**
In `Property.java`, `images` is `@OneToMany(mappedBy = "property", cascade = CascadeType.ALL, orphanRemoval = true)`. In `PropertyImage.java`, `property` is `@ManyToOne` with `@JoinColumn(name = "property_id", nullable = false)` and `@JsonIgnore` (to prevent infinite JSON recursion).

**Q67. Why did you put `@JsonIgnore` on `PropertyImage.property`?**
Because `Property` serializes its `List<PropertyImage>` and `PropertyImage` points back to `Property`. Without `@JsonIgnore`, Jackson would loop infinitely during JSON serialization.

**Q68. How do `UserProfile` and `AuthUser` share the same primary key ID?**
`AuthUser` uses `@GeneratedValue(strategy = GenerationType.IDENTITY)`, while `UserProfile.id` does **not** use `@GeneratedValue`—it receives `user.getId()` from `AuthService` when the profile is created.

**Q69. How does Spring Data JPA prevent SQL injection?**
Derived repository methods (like `findByEmail`, `findByOwnerIdOrderByCreatedAtDesc`) and JPA `save()` use parameterized JDBC `PreparedStatement`s under the hood, never raw string concatenation.

**Q70. How does `VisitService` enforce "no two approved visits at the same property and time" at the database level?**
`SiteVisitRepository` provides `existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot(propertyId, visitDate, visitTime, VisitStatus.APPROVED, currentVisitId)`, which runs a targeted query before approving or rescheduling.

**Q71. How does "similar properties in this locality" query the database?**
`PropertyRepository` defines `findTop4ByCityIgnoreCaseAndLocalityIgnoreCaseAndStatusAndIdNot(city, locality, PropertyStatus.AVAILABLE, id)`, returning up to 4 available listings in the same locality excluding the current property.

**Q72. What columns are stored in the `deals` table?**
`id`, `property_id`, `property_title`, `lister_id`, `customer_id`, `customer_name`, `customer_email`, `deal_type` (`SALE`/`RENT`), `amount`, `deal_date`, `lease_start_date`, `lease_end_date`, `notes`, and `created_at`.

---

## Section 9: Frontend Questions (Q73–Q81)

**Q73. How is the React frontend structured?**
`src/api/` has `axiosClient.js`, `errorHelper.js`, and `formatters.js`; `src/context/` has `AuthContext.jsx`; `src/components/` has `Navbar`, `ProtectedRoute`, `PropertyCard`, `MapEmbed`, and `NotificationsPanel`; and `src/pages/` contains the 9 pages.

**Q74. How does the frontend communicate with the backend?**
Pages use `axiosClient` to send HTTP requests to `/api/...` on `localhost:5173`, and `vite.config.js` proxies each path to ports `8081`–`8087`.

**Q75. How is the JWT stored and sent on every frontend request?**
`AuthContext` stores `token` and `user` in `localStorage`. In `axiosClient.js`, a request interceptor reads `localStorage.getItem('token')` and sets `config.headers.Authorization = 'Bearer ' + token`.

**Q76. How are routes protected by role on the frontend?**
`ProtectedRoute.jsx` wraps dashboard and profile routes in `App.jsx`. If `isAuthenticated` is false, it redirects to `/login`. If `allowedRoles` is provided and doesn't include `user.role`, it renders an "Access denied" alert.

**Q77. How do search filters stay in the URL when searching?**
`HomePage` navigates to `/search?city=...`, and `SearchResultsPage` uses React Router's `useSearchParams()` to sync sidebar filters with the URL query string and trigger `GET /api/search`.

**Q78. How did you format prices in Indian Rupees (INR)?**
In `src/api/formatters.js`, `formatPrice(price, listingType)` uses `Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })` and appends `/ month` when `listingType === 'RENT'`.

**Q79. How do you handle loading, empty, and error states in React?**
Every page keeps `loading`, `error`, and data array state. While loading it renders a Bootstrap `spinner-border`; on error `errorHelper.js` displays a readable Bootstrap `alert-danger`; and when arrays are empty it shows a helpful `alert-info` message.

**Q80. How did you make the UI mobile-friendly?**
We used Bootstrap 5's responsive grid (`col-sm-6 col-lg-4`, `col-lg-8`/`col-lg-4`), collapsible `navbar-toggler` menu, `table-responsive` tables in Admin Dashboard, and `flex-wrap` button groups.

**Q81. How does the `Deals` form handle Sale vs. Rent differently in the UI?**
In `ListerDashboardPage.jsx`, when the selected property has `listingType === 'RENT'`, the form dynamically renders **Lease Start Date** and **Lease End Date** inputs as required fields; for `SALE` listings, those fields are hidden.

---

## Section 10: Scenario-Based Questions (Q82–Q90)

**Q82. Walk through what happens when a customer searches for a "2BHK apartment in Vijayawada".**
`HomePage` or `SearchResultsPage` sends `GET /api/search?city=Vijayawada&propertyType=APARTMENT&bhk=2`. Vite proxies this to `SearchService` (`8084`), which calls `PropertyService /internal/properties`, keeps only `AVAILABLE` records matching Vijayawada, `APARTMENT`, and `bhk == 2`, sorts them, and returns JSON rendered as `PropertyCard`s.

**Q83. How is a site visit scheduled and approved end-to-end?**
On `PropertyDetailsPage`, a logged-in Customer picks a future date and time and submits `POST /api/visits`. `VisitService` validates the date is in the future and the property is `AVAILABLE`, saves `REQUESTED`, and calls `NotificationService` to notify the lister. The Agent opens `Visit Requests`, clicks **Approve**, `VisitService` checks for slot conflicts, updates the visit to `APPROVED`, and sends a `VISIT_STATUS` notification to the customer.

**Q84. What happens if a customer tries to schedule a visit for yesterday or an already-sold property?**
`VisitService` rejects past date/times with `400 Bad Request` (`"Visit date and time must be in the future"`), and rejects non-available properties with `400 Bad Request` (`"Visits can only be scheduled for AVAILABLE properties"`). Also, the UI sets `min={todayDate}` on the date input and disables the form when `property.status !== 'AVAILABLE'`.

**Q85. What happens if two customers request the exact same date/time on the same property and the Agent approves both?**
The first approval succeeds (`APPROVED`). When the Agent clicks **Approve** on the second visit, `VisitService` detects the existing `APPROVED` visit at that property/date/time and returns `409 Conflict`, displaying an error alert so the Agent can **Reschedule** the second customer to another time.

**Q86. How does image upload work when an Agent adds photos?**
In `ListerDashboardPage.jsx`, the client validates `.jpg`/`.jpeg`/`.png` extensions, `<= 2 MB` size, and `<= 5` total count, then sends `FormData` to `POST /api/properties/{id}/images`. `PropertyService` verifies ownership, saves files to `c:/WTN/uploads/{propertyId}/`, saves metadata to `property_images`, and serves them publicly at `/uploads/{propertyId}/{uuid}.jpg`.

**Q87. What happens to search results right after an Owner records a Sale or Rent deal?**
`DealService` updates the property's `status` to `SOLD` or `RENTED`. On the next search, `SearchService` filters out all properties whose status is not `AVAILABLE`, so that property immediately disappears from search.

**Q88. What happens if Customer A tries to cancel Customer B's visit, or Agent 1 tries to edit Owner 1's property?**
Both services compare `auth.getPrincipal()` (`userId`) against the record's `customerId` or `ownerId`, and throw `ApiException(HttpStatus.FORBIDDEN, ...)` returning `403 Forbidden`.

**Q89. What happens if a Customer enters a wrong password or a disabled user tries to log in?**
Wrong password returns `401 Unauthorized` (`"Invalid email or password"`). A disabled account passes password check or fails the `enabled` check and returns `403 Forbidden` (`"Your account is disabled. Please contact admin."`).

**Q90. How does a customer track replies to their enquiries?**
The customer goes to **My Dashboard** (`/customer/dashboard`) -> **My Enquiries** tab (`GET /api/enquiries/my`), where they see the status (`NEW`, `RESPONDED`, or `CLOSED`) and the lister's reply text, plus a notification in the **Notifications** tab.

---

## Section 11: Implementation-Related Questions (Q91–Q99)

**Q91. What problem did you face with `.env` files in Spring Boot, and how did you solve it?**
Spring Boot does not load `.env` automatically by default on Windows. We added `loadDotEnv()` in every `*Application.java` `main()` method (plus `spring.config.import` in `application.properties`) so `DB_PASSWORD`, `JWT_SECRET`, and `INTERNAL_API_KEY` are always loaded cleanly.

**Q92. Why did `LoginPage` show a generic error earlier, and how did you improve it?**
When `AuthService` was stopped, Vite returned a plain `500` response without `data.message`. We created `frontend/src/api/errorHelper.js` to extract backend `message` fields, surface clear HTTP `500` service-unavailable messages, and handle network errors uniformly.

**Q93. Why did `PropertyService` have `orphanRemoval = true` on `images`?**
So when `deleteImage()` removes a `PropertyImage` from `property.getImages()` and deletes it from `PropertyImageRepository`, JPA stays synchronized and cleanly deletes the row and local file.

**Q94. Why does `SearchService` normalize `BUY` to `SALE`?**
Users naturally think in terms of "Buy or Rent" (`BUY` / `RENT` in the UI dropdowns), while `ListingType` in `PropertyService` is `SALE` / `RENT`. Normalizing `BUY` -> `SALE` in `SearchService` ensures both query values work.

**Q95. How does `PropertyService` populate `ownerName`, `ownerPhone`, and `agencyName` when creating a listing?**
`PropertyService.createProperty()` calls `UserService` (`GET /internal/users/{userId}`) via `RestClient` and copies those fields onto the `Property` entity so `PropertyDetailsPage` can display lister contact info without an extra frontend call.

**Q96. How does `DealService` link a deal to a customer account?**
The lister enters `customerEmail` (for example `customer1@realestate.com`), and `DealService` calls `UserService` (`GET /internal/users/by-email?email=...`) to fetch `customerId` and `customerName` automatically.

**Q97. Why does `UserController.updateUserStatus()` prevent Admin from disabling themselves?**
If the only Admin disabled their own account, they would lock themselves out of `/admin/dashboard`. `UserService.updateUserStatus()` checks `if (targetUserId.equals(adminUserId) && !enabled)` and throws `400 Bad Request`.

**Q98. How do you ensure `PropertyService` doesn't crash on Windows when generating seed images?**
In `DataSeeder.run()`, we set `System.setProperty("java.awt.headless", "true")` before calling `BufferedImage` and `Graphics2D`.

**Q99. How do you start and stop all 8 processes easily on Windows?**
We wrote `scripts/start-all.ps1` (launches `user-service` first, then the remaining 6 services and Vite in separate PowerShell windows) and `scripts/stop-all.ps1` (kills processes listening on ports `8081`–`8087` and `5173`).

---

## Section 12: Challenges & Future Enhancements (Q100–Q108)

**Q100. What were the biggest challenges you faced while building this project?**
1. Loading `.env` variables consistently across 7 independent Spring Boot projects on Windows.
2. Keeping `auth_db` and `user_db` synchronized during user registration (with rollback) and admin enable/disable.
3. Enforcing non-overlapping approved site visits and removing `SOLD`/`RENTED` properties cleanly from search.
4. Handling multipart image upload validation and static public serving under `/uploads/**`.

**Q101. What is your contribution to the project?**
I designed and implemented the complete end-to-end system: the 6 MySQL schemas and 7 Spring Boot microservices, JWT + internal key security, local image upload and seed image generator, React Bootstrap frontend with role-protected routes, Windows automation scripts, and full API/architecture documentation.

**Q102. What happens if a customer opens an already-issued JWT after an Admin disables them?**
New logins are blocked immediately (`403 Forbidden`). However, because JWTs are stateless and valid for 24 hours, existing tokens remain valid until expiry unless a token-blocklist or active-status check is added in future versions.

**Q103. How would you add pagination if there were 10,000 properties?**
We would update `PropertyRepository` and `SearchService` to accept `page` and `size` parameters (using Spring Data `Pageable`) and add Next/Previous page controls in `SearchResultsPage.jsx` and `AdminDashboardPage.jsx`.

**Q104. How would you upgrade notifications from pull-based to real-time?**
We could add Spring WebSockets (STOMP) or Server-Sent Events (SSE) in `NotificationService` so a badge updates live in `Navbar.jsx` without refreshing, plus JavaMailSender / Twilio for email and SMS alerts.

**Q105. How would you deploy this project to the cloud in the future?**
Containerize each of the 7 Spring Boot services and the React build (via Nginx) using Dockerfiles, add Spring Cloud Gateway + Eureka (or Kubernetes Services) for dynamic routing, store images in AWS S3 instead of local disk, and use managed MySQL (AWS RDS).

**Q106. How would you add online payments or booking deposits?**
Add a `PaymentService` integrated with Razorpay or Stripe webhooks so when a customer pays a booking deposit, the property automatically transitions from `AVAILABLE` to `RESERVED` and records a verified transaction ID in `deals`.

**Q107. How would you improve search performance at scale?**
Index properties in Elasticsearch or cache `/internal/properties` in Redis with cache invalidation whenever a property is created, updated, or marked `SOLD`/`RENTED`.

**Q108. How is automated testing implemented in this project?**
All 7 microservices have JUnit 5 + Mockito unit tests (covering `JwtUtil`, service business rules, mocked repositories, mocked `RestClient`, and mocked `KafkaTemplate`/event listener) plus `@WebMvcTest` + `MockMvc` controller tests in `src/test/java` (**47 passing tests total**, running completely isolated from real MySQL, Kafka, and Eureka).

---

## Section 13: Eureka, API Gateway, Kafka, Swagger, Logging & Testing (Q109–Q116)

**Q109. How does Eureka Service Discovery work in PropEase?**
`service-registry` runs Eureka Server on port `8761`. Each microservice and `api-gateway` registers on startup and replaces hardcoded `localhost:808x` URLs with `@LoadBalanced RestClient` calls using service names like `http://user-service` and `http://property-service`.

**Q110. Why do you validate JWT at both the API Gateway and each microservice?**
Validating JWT signature and expiry at `api-gateway` (`8080`) blocks invalid/expired tokens early (`401` JSON) before requests ever reach backend services, while keeping per-service `JwtAuthFilter` and `SecurityConfig` preserves defense-in-depth, RBAC (`403` JSON), and record-ownership checks.

**Q111. How do you prevent clients from spoofing role or internal headers at the Gateway?**
`JwtAuthGatewayFilter` strips any incoming `X-Internal-Key`, `X-User-Id`, `X-User-Role`, and `X-User-Email` headers before forwarding, and rejects `/internal/**` routes completely.

**Q112. How does Apache Kafka handle enquiries and site visits asynchronously?**
`EnquiryService` publishes `EnquiryEvent` messages to the `enquiry-events` topic (`NEW_ENQUIRY`, `ENQUIRY_REPLY`), and `VisitService` publishes `VisitEvent` messages to `visit-events` (`VISIT_REQUEST`, `VISIT_STATUS`) via `KafkaTemplate`. `NotificationService` listens with `@KafkaListener(groupId="notification-group")` and saves notifications into `notification_db`.

**Q113. How do you prevent Kafka bad messages from crashing or looping forever?**
`NotificationEventListener` deserializes JSON inside a `try/catch`, validates required fields (`recipientUserId`, `eventType`, `title`, `message`), and logs and discards malformed/incomplete messages cleanly without throwing exceptions back to the listener container.

**Q114. How did you document REST APIs with Swagger UI without exposing `/internal/**` endpoints?**
Every microservice uses `springdoc-openapi-starter-webmvc-ui` (`2.8.5`), defines a `bearerAuth` HTTP Bearer JWT security scheme in `OpenApiConfig`, permits `/swagger-ui/**` and `/v3/api-docs/**`, and hides internal controllers via `@Hidden` plus `springdoc.paths-to-exclude=/internal/**`.

**Q115. How is logging configured safely across all services?**
Every service uses SLF4J (`LoggerFactory`) with Logback writing formatted console logs and rolling log files in `c:\WTN\logs\`. Logs record service name, timestamps, levels (`INFO`, `DEBUG`, `WARN`, `ERROR`), and masked emails, never logging passwords, JWT tokens, or `.env` secrets.

**Q116. Why do your JUnit 5 and Mockito tests avoid touching the real MySQL database or Kafka broker?**
By mocking `JpaRepository`, `RestClient`, and `KafkaTemplate` in unit tests and using `@WebMvcTest` with `@MockitoBean` and `src/test/resources/application.properties` (`eureka.client.enabled=false`, `spring.kafka.listener.auto-startup=false`), `mvn clean test` runs fast and safely without altering live capstone data.
