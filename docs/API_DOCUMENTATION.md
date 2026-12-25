# REST API Documentation — PropEase (PART 11)

All endpoints below were extracted directly from the `@RestController` and `SecurityConfig` classes across all 7 microservices.

- **Public Endpoints**: Accessible without a `Bearer` token.
- **Authenticated Endpoints**: Require `Authorization: Bearer <jwt_token>`.
- **Internal Endpoints (`/internal/**`)**: Require `X-Internal-Key: <INTERNAL_API_KEY>` and are **not** exposed through `frontend/vite.config.js`.
- **Standard Error JSON Format**:
  ```json
  { "message": "Human-readable error reason" }
  ```

---

## 1. AuthService (`http://localhost:8081` — Vite proxy: `/api/auth`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | Register a new Customer, Agent, or Owner and create profile in UserService | No | Public |
| `POST` | `/api/auth/login` | Verify credentials, check `enabled`, and return JWT | No | Public |
| `PUT` | `/internal/auth/users/{id}/status` | Sync `enabled` status from UserService | `X-Internal-Key` | Internal |

### Examples

**`POST /api/auth/register`**
```json
// Request (RegisterRequest)
{
  "email": "ananya.new@realestate.com",
  "password": "Password@123",
  "fullName": "Ananya New",
  "phone": "9988776655",
  "role": "CUSTOMER",
  "agencyName": "",
  "city": "Vijayawada"
}

// Response: 201 Created (AuthResponse)
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "userId": 7,
  "email": "ananya.new@realestate.com",
  "fullName": "Ananya New",
  "role": "CUSTOMER"
}
```

**`POST /api/auth/login`**
```json
// Request (LoginRequest)
{
  "email": "agent1@realestate.com",
  "password": "Agent@123"
}

// Response: 200 OK (AuthResponse)
{
  "token": "eyJhbGciOiJIUzUxMiJ9...",
  "userId": 2,
  "email": "agent1@realestate.com",
  "fullName": "Ravi Kumar",
  "role": "AGENT"
}
```

---

## 2. UserService (`http://localhost:8082` — Vite proxy: `/api/users`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `GET` | `/api/users/me` | View logged-in user's profile | Yes | Any authenticated |
| `PUT` | `/api/users/me` | Edit logged-in user's profile | Yes | Any authenticated |
| `GET` | `/api/users/admin/all` | List all user profiles | Yes | `ADMIN` |
| `PUT` | `/api/users/admin/{id}/status` | Enable/disable a user and sync to AuthService | Yes | `ADMIN` |
| `GET` | `/api/users/admin/stats` | Count users grouped by role | Yes | `ADMIN` |
| `POST` | `/internal/users` | Create profile during registration | `X-Internal-Key` | Internal |
| `GET` | `/internal/users/{id}` | Lookup user profile by ID | `X-Internal-Key` | Internal |
| `GET` | `/internal/users/by-email?email=...` | Lookup user profile by email | `X-Internal-Key` | Internal |

### Examples

**`PUT /api/users/me`**
```json
// Request (UpdateProfileRequest)
{
  "fullName": "Ravi Kumar V",
  "phone": "9876543210",
  "city": "Vijayawada",
  "agencyName": "Vijayawada Homes"
}

// Response: 200 OK (UserProfile)
{
  "id": 2,
  "email": "agent1@realestate.com",
  "fullName": "Ravi Kumar V",
  "phone": "9876543210",
  "role": "AGENT",
  "agencyName": "Vijayawada Homes",
  "city": "Vijayawada",
  "enabled": true,
  "createdAt": "2026-12-24T17:24:17.513151",
  "updatedAt": "2026-12-24T17:45:00.000000"
}
```

**`GET /api/users/admin/stats`**
```json
{
  "CUSTOMER": 2,
  "AGENT": 2,
  "OWNER": 1,
  "ADMIN": 1,
  "total": 6
}
```

---

## 3. PropertyService (`http://localhost:8083` — Vite proxies: `/api/properties`, `/api/deals`, `/uploads`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `GET` | `/api/properties/featured` | List all `AVAILABLE` properties (newest first) | No | Public |
| `GET` | `/api/properties/{id}` | Get full property details & images | No | Public |
| `GET` | `/api/properties/{id}/similar` | Get up to 4 available properties in same city & locality | No | Public |
| `GET` | `/uploads/{folder}/{file}` | Serve local property image file | No | Public |
| `GET` | `/api/properties/my` | List logged-in lister's own properties | Yes | `AGENT`, `OWNER` |
| `POST` | `/api/properties` | Create a new property listing | Yes | `AGENT`, `OWNER` |
| `PUT` | `/api/properties/{id}` | Update own property listing | Yes | `AGENT`, `OWNER` (Owner check) |
| `PATCH` | `/api/properties/{id}/status` | Update listing status (`AVAILABLE`, `RESERVED`, `SOLD`, `RENTED`) | Yes | `AGENT`, `OWNER` (Owner check) |
| `DELETE` | `/api/properties/{id}` | Delete property listing | Yes | Owner or `ADMIN` |
| `POST` | `/api/properties/{id}/images` | Upload up to 5 JPG/PNG files (`multipart/form-data`, key `files`, max 2 MB each) | Yes | `AGENT`, `OWNER` (Owner check) |
| `DELETE` | `/api/properties/{id}/images/{imageId}` | Delete an image from own property | Yes | `AGENT`, `OWNER` (Owner check) |
| `POST` | `/api/deals` | Record a `SALE` or `RENT` deal & update property to `SOLD`/`RENTED` | Yes | `AGENT`, `OWNER` (Owner check) |
| `GET` | `/api/deals/my` | List deals recorded by logged-in lister | Yes | `AGENT`, `OWNER` |
| `GET` | `/api/properties/admin/all` | List all properties across the platform | Yes | `ADMIN` |
| `GET` | `/api/properties/admin/stats` | Property counts grouped by status | Yes | `ADMIN` |
| `GET` | `/internal/properties` | List all properties for `SearchService` | `X-Internal-Key` | Internal |
| `GET` | `/internal/properties/{id}` | Get single property summary | `X-Internal-Key` | Internal |
| `PUT` | `/internal/properties/{id}/status` | Internal status update endpoint | `X-Internal-Key` | Internal |

### Examples

**`POST /api/properties`**
```json
// Request (PropertyRequest)
{
  "title": "2BHK Corner Flat in Patamata",
  "description": "East-facing apartment near main road",
  "propertyType": "APARTMENT",
  "listingType": "SALE",
  "bhk": 2,
  "areaSqft": 1200,
  "price": 5000000,
  "amenities": "Lift, Car Parking, Power Backup",
  "status": "AVAILABLE",
  "city": "Vijayawada",
  "locality": "Patamata",
  "address": "Plot 12, NTR Colony, Patamata",
  "pincode": "520010",
  "latitude": 16.4932,
  "longitude": 80.6654
}
```

**`PATCH /api/properties/{id}/status`**
```json
{ "status": "RESERVED" }
```

**`POST /api/deals`** (Rental example)
```json
// Request (DealRequest)
{
  "propertyId": 2,
  "customerEmail": "customer1@realestate.com",
  "customerName": "Ananya Rao",
  "amount": 18000,
  "dealDate": "2026-12-24",
  "leaseStartDate": "2027-01-01",
  "leaseEndDate": "2027-12-31",
  "notes": "12-month family lease"
}

// Response: 201 Created (Deal)
{
  "id": 1,
  "propertyId": 2,
  "propertyTitle": "2BHK Semi-Furnished Apartment in Benz Circle",
  "listerId": 3,
  "customerId": 5,
  "customerName": "Ananya Rao",
  "customerEmail": "customer1@realestate.com",
  "dealType": "RENT",
  "amount": 18000.0,
  "dealDate": "2026-12-24",
  "leaseStartDate": "2027-01-01",
  "leaseEndDate": "2027-12-31",
  "notes": "12-month family lease",
  "createdAt": "2026-12-24T21:25:00"
}
```

---

## 4. SearchService (`http://localhost:8084` — Vite proxy: `/api/search`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `GET` | `/api/search` | Search `AVAILABLE` properties with optional query filters | No | Public |

**Query Parameters (all optional)**:
- `city` (substring match, case-insensitive)
- `locality` (substring match, case-insensitive)
- `listingType` (`BUY`, `SALE`, or `RENT` — `BUY` is normalized to `SALE`)
- `propertyType` (`APARTMENT`, `HOUSE`, `VILLA`, `PLOT`)
- `bhk` (integer)
- `minPrice` (double)
- `maxPrice` (double)
- `sortBy` (`newest` [default], `price_asc`, `price_desc`)

**Example**:
`GET /api/search?city=Vijayawada&propertyType=APARTMENT&bhk=2&sortBy=price_asc` → returns JSON array of `PropertyDto` objects where `status == "AVAILABLE"`.

---

## 5. EnquiryService (`http://localhost:8085` — Vite proxy: `/api/enquiries`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `POST` | `/api/enquiries` | Submit enquiry on a property & notify lister | Yes | `CUSTOMER` |
| `GET` | `/api/enquiries/my` | List customer's own enquiries | Yes | `CUSTOMER` |
| `GET` | `/api/enquiries/received` | List enquiries received for lister's properties | Yes | `AGENT`, `OWNER` |
| `PUT` | `/api/enquiries/{id}/reply` | Reply to enquiry (`RESPONDED`) & notify customer | Yes | `AGENT`, `OWNER` (Lister check) |
| `PUT` | `/api/enquiries/{id}/close` | Close enquiry (`CLOSED`) | Yes | `AGENT`, `OWNER` (Lister check) |
| `GET` | `/api/enquiries/admin/stats` | Enquiry counts grouped by status | Yes | `ADMIN` |

### Examples

**`POST /api/enquiries`**
```json
// Request (CreateEnquiryRequest)
{
  "propertyId": 1,
  "message": "Is covered car parking included in this flat?"
}
```

**`PUT /api/enquiries/{id}/reply`**
```json
// Request (ReplyEnquiryRequest)
{
  "reply": "Yes, one covered stilt parking slot is included."
}
```

---

## 6. VisitService (`http://localhost:8086` — Vite proxy: `/api/visits`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `POST` | `/api/visits` | Request a future visit date/time on an `AVAILABLE` property | Yes | `CUSTOMER` |
| `GET` | `/api/visits/my` | List customer's scheduled visits | Yes | `CUSTOMER` |
| `PUT` | `/api/visits/{id}/cancel` | Cancel own visit (`CANCELLED`) & notify lister | Yes | `CUSTOMER` (Owner check) |
| `GET` | `/api/visits/received` | List visit requests for lister's properties | Yes | `AGENT`, `OWNER` |
| `PUT` | `/api/visits/{id}/status` | Set status to `APPROVED` (conflict-checked), `REJECTED`, or `COMPLETED` | Yes | `AGENT`, `OWNER` (Lister check) |
| `PUT` | `/api/visits/{id}/reschedule` | Move visit to a new future date/time (`APPROVED` if `approve=true`) | Yes | `AGENT`, `OWNER` (Lister check) |
| `GET` | `/api/visits/admin/stats` | Visit counts grouped by status | Yes | `ADMIN` |

### Examples

**`POST /api/visits`**
```json
// Request (ScheduleVisitRequest)
{
  "propertyId": 1,
  "visitDate": "2027-04-10",
  "visitTime": "16:30",
  "notes": "Visiting with family"
}
```

**`PUT /api/visits/{id}/status`**
```json
// Request (UpdateVisitStatusRequest)
{
  "status": "APPROVED",
  "listerNotes": "See you at the lobby at 4:30 PM"
}
```

**`PUT /api/visits/{id}/reschedule`**
```json
// Request (RescheduleVisitRequest)
{
  "visitDate": "2027-04-11",
  "visitTime": "11:00",
  "listerNotes": "Rescheduled to Sunday morning",
  "approve": true
}
```

---

## 7. NotificationService (`http://localhost:8087` — Vite proxy: `/api/notifications`)

| Method | Endpoint | Description | Auth Required | Allowed Role(s) |
|---|---|---|---|---|
| `GET` | `/api/notifications/my` | List notifications for logged-in user (newest first) | Yes | Any authenticated |
| `PUT` | `/api/notifications/{id}/read` | Mark a single notification as read | Yes | Owner of notification |
| `PUT` | `/api/notifications/read-all` | Mark all unread notifications for logged-in user as read | Yes | Any authenticated |
| `POST` | `/internal/notifications` | Create in-app notification | `X-Internal-Key` | Internal |

### Example
**`POST /internal/notifications`**
```json
{
  "userId": 7,
  "type": "VISIT_STATUS",
  "title": "Site Visit APPROVED",
  "message": "Your visit for \"2BHK Modern Apartment in Benz Circle\" on 2027-04-10 at 16:30 is now APPROVED.",
  "referenceId": 4
}
```
