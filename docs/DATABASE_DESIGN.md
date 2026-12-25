# Database Design — PropEase (PART 7)

This document describes the exact MySQL 8 database design implemented across the PropEase microservices using Spring Data JPA (`spring.jpa.hibernate.ddl-auto=update`).

---

## 1. Database-per-Service Architecture

PropEase uses **6 separate MySQL 8 databases** (one per stateful microservice) plus **1 stateless service** (`search-service`) that has **no database**.

| Microservice | Port | Database Name | Table(s) |
|---|---|---|---|
| `auth-service` | `8081` | `auth_db` | `auth_users` |
| `user-service` | `8082` | `user_db` | `user_profiles` |
| `property-service` | `8083` | `property_db` | `properties`, `property_images`, `deals` |
| `search-service` | `8084` | *(None)* | *(Stateless — reads from `PropertyService` via HTTP)* |
| `enquiry-service` | `8085` | `enquiry_db` | `enquiries` |
| `visit-service` | `8086` | `visit_db` | `site_visits` |
| `notification-service` | `8087` | `notification_db` | `notifications` |

### Why Separate Databases?
- **Loose Coupling**: No service can run SQL JOINs directly against another service's tables.
- **Logical References via IDs**: Instead of cross-database foreign keys (which MySQL microservices avoid), services store reference IDs and cached display fields (e.g., `owner_id` and `owner_name` in `properties`; `property_id`, `property_title`, `customer_id`, `customer_name`, `lister_id` in `enquiries` and `site_visits`).
- **True Foreign Key inside `property_db`**: Within the same database (`property_db`), `property_images.property_id` has a JPA `@ManyToOne` foreign key referencing `properties.id` with `CascadeType.ALL` and `orphanRemoval = true`.

---

## 2. Entity-Relationship (ER) Diagram

> Solid lines show actual SQL foreign keys (`property_images -> properties`); dashed/conceptual lines show cross-service logical ID references.

```mermaid
erDiagram
    AUTH_USERS {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
        BOOLEAN enabled
        DATETIME created_at
    }

    USER_PROFILES {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR full_name
        VARCHAR phone
        VARCHAR role
        VARCHAR agency_name
        VARCHAR city
        BOOLEAN enabled
        DATETIME created_at
        DATETIME updated_at
    }

    PROPERTIES {
        BIGINT id PK
        BIGINT owner_id
        VARCHAR owner_role
        VARCHAR owner_name
        VARCHAR owner_phone
        VARCHAR agency_name
        VARCHAR title
        TEXT description
        VARCHAR property_type
        VARCHAR listing_type
        INT bhk
        DOUBLE area_sqft
        DOUBLE price
        TEXT amenities
        VARCHAR status
        VARCHAR city
        VARCHAR locality
        VARCHAR address
        VARCHAR pincode
        DOUBLE latitude
        DOUBLE longitude
        DATETIME created_at
        DATETIME updated_at
    }

    PROPERTY_IMAGES {
        BIGINT id PK
        BIGINT property_id FK
        VARCHAR file_name
        VARCHAR image_url
        INT display_order
    }

    DEALS {
        BIGINT id PK
        BIGINT property_id
        VARCHAR property_title
        BIGINT lister_id
        BIGINT customer_id
        VARCHAR customer_name
        VARCHAR customer_email
        VARCHAR deal_type
        DOUBLE amount
        DATE deal_date
        DATE lease_start_date
        DATE lease_end_date
        VARCHAR notes
        DATETIME created_at
    }

    ENQUIRIES {
        BIGINT id PK
        BIGINT property_id
        VARCHAR property_title
        BIGINT customer_id
        VARCHAR customer_name
        VARCHAR customer_email
        BIGINT lister_id
        TEXT message
        TEXT reply
        VARCHAR status
        DATETIME created_at
        DATETIME replied_at
    }

    SITE_VISITS {
        BIGINT id PK
        BIGINT property_id
        VARCHAR property_title
        BIGINT customer_id
        VARCHAR customer_name
        VARCHAR customer_phone
        BIGINT lister_id
        DATE visit_date
        TIME visit_time
        VARCHAR notes
        VARCHAR lister_notes
        VARCHAR status
        DATETIME created_at
        DATETIME updated_at
    }

    NOTIFICATIONS {
        BIGINT id PK
        BIGINT user_id
        VARCHAR type
        VARCHAR title
        TEXT message
        BIGINT reference_id
        BOOLEAN is_read
        DATETIME created_at
    }

    AUTH_USERS ||--|| USER_PROFILES : "1:1 logical ID match"
    USER_PROFILES ||--o{ PROPERTIES : "1:N owner_id"
    PROPERTIES ||--o{ PROPERTY_IMAGES : "1:N FK property_id"
    PROPERTIES ||--o{ DEALS : "1:N property_id"
    PROPERTIES ||--o{ ENQUIRIES : "1:N property_id"
    PROPERTIES ||--o{ SITE_VISITS : "1:N property_id"
    USER_PROFILES ||--o{ NOTIFICATIONS : "1:N user_id"
```

---

## 3. Detailed Table Schemas (Identified from JPA Entities)

### 3.1 `auth_db.auth_users` (`AuthUser.java`)
| Column | Java Type | SQL Type (Hibernate MySQL 8) | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Generated on registration/seeding |
| `email` | `String` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | Lowercased email |
| `password_hash` | `String` | `VARCHAR(255)` | `NOT NULL` | BCrypt hash |
| `role` | `Role` (enum) | `VARCHAR(255)` | `NOT NULL` | `CUSTOMER`, `AGENT`, `OWNER`, `ADMIN` |
| `enabled` | `boolean` | `BIT(1)` / `BOOLEAN` | `NOT NULL` | Synced with `UserService` |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Creation timestamp |

### 3.2 `user_db.user_profiles` (`UserProfile.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT` | `PRIMARY KEY` | **Not** auto-increment; matches `auth_users.id` |
| `email` | `String` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | User email |
| `full_name` | `String` | `VARCHAR(255)` | `NOT NULL` | Display name |
| `phone` | `String` | `VARCHAR(255)` | Nullable | Contact number |
| `role` | `String` | `VARCHAR(255)` | `NOT NULL` | Role string |
| `agency_name` | `String` | `VARCHAR(255)` | Nullable | Used when `role = AGENT` |
| `city` | `String` | `VARCHAR(255)` | Nullable | User city |
| `enabled` | `boolean` | `BIT(1)` / `BOOLEAN` | `NOT NULL` | Admin enable/disable flag |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Creation timestamp |
| `updated_at` | `LocalDateTime` | `DATETIME(6)` | Nullable | Last update timestamp |

### 3.3 `property_db.properties` (`Property.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Property ID |
| `owner_id` | `Long` | `BIGINT` | `NOT NULL` | Logical reference to `user_profiles.id` |
| `owner_role` | `String` | `VARCHAR(255)` | `NOT NULL` | `AGENT` or `OWNER` |
| `owner_name` | `String` | `VARCHAR(255)` | Nullable | Fetched from `UserService` |
| `owner_phone` | `String` | `VARCHAR(255)` | Nullable | Fetched from `UserService` |
| `agency_name` | `String` | `VARCHAR(255)` | Nullable | Fetched from `UserService` |
| `title` | `String` | `VARCHAR(255)` | `NOT NULL` | Listing title |
| `description` | `String` | `TEXT` | Nullable | Detailed description |
| `property_type` | `PropertyType` | `VARCHAR(255)` | `NOT NULL` | `APARTMENT`, `HOUSE`, `VILLA`, `PLOT` |
| `listing_type` | `ListingType` | `VARCHAR(255)` | `NOT NULL` | `SALE`, `RENT` |
| `bhk` | `Integer` | `INT` | Nullable | Bedrooms (`0` for plots) |
| `area_sqft` | `Double` | `DOUBLE` | `NOT NULL` | Area in square feet |
| `price` | `Double` | `DOUBLE` | `NOT NULL` | Total price (`SALE`) or monthly rent (`RENT`) |
| `amenities` | `String` | `TEXT` | Nullable | Comma-separated amenities |
| `status` | `PropertyStatus` | `VARCHAR(255)` | `NOT NULL` | `AVAILABLE`, `RESERVED`, `SOLD`, `RENTED` |
| `city` | `String` | `VARCHAR(255)` | `NOT NULL` | City name |
| `locality` | `String` | `VARCHAR(255)` | `NOT NULL` | Neighborhood / area |
| `address` | `String` | `VARCHAR(255)` | `NOT NULL` | Street address |
| `pincode` | `String` | `VARCHAR(255)` | `NOT NULL` | Postal code |
| `latitude` | `Double` | `DOUBLE` | Nullable | Map latitude (defaults to `16.5062`) |
| `longitude` | `Double` | `DOUBLE` | Nullable | Map longitude (defaults to `80.6480`) |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Creation timestamp |
| `updated_at` | `LocalDateTime` | `DATETIME(6)` | Nullable | Update timestamp |

### 3.4 `property_db.property_images` (`PropertyImage.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Image ID |
| `property_id` | `Property` | `BIGINT` | `NOT NULL, FOREIGN KEY -> properties(id)` | `@ManyToOne` |
| `file_name` | `String` | `VARCHAR(255)` | `NOT NULL` | UUID filename or seed PNG name |
| `image_url` | `String` | `VARCHAR(255)` | `NOT NULL` | e.g. `/uploads/1/uuid.jpg` or `/uploads/seed/prop_1_1.png` |
| `display_order` | `Integer` | `INT` | Nullable | Ordering in gallery (`1..5`) |

### 3.5 `property_db.deals` (`Deal.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Deal ID |
| `property_id` | `Long` | `BIGINT` | `NOT NULL` | Logical reference to `properties.id` |
| `property_title` | `String` | `VARCHAR(255)` | Nullable | Snapshot of property title |
| `lister_id` | `Long` | `BIGINT` | `NOT NULL` | Agent or Owner ID |
| `customer_id` | `Long` | `BIGINT` | Nullable | Matched from `UserService` by email |
| `customer_name` | `String` | `VARCHAR(255)` | `NOT NULL` | Customer name |
| `customer_email` | `String` | `VARCHAR(255)` | `NOT NULL` | Customer email |
| `deal_type` | `ListingType` | `VARCHAR(255)` | `NOT NULL` | `SALE` or `RENT` |
| `amount` | `Double` | `DOUBLE` | `NOT NULL` | Final sale price or monthly rent |
| `deal_date` | `LocalDate` | `DATE` | `NOT NULL` | Closing date |
| `lease_start_date` | `LocalDate` | `DATE` | Nullable | Required when `deal_type = RENT` |
| `lease_end_date` | `LocalDate` | `DATE` | Nullable | Required when `deal_type = RENT` |
| `notes` | `String` | `VARCHAR(255)` | Nullable | Deal notes |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Timestamp |

### 3.6 `enquiry_db.enquiries` (`Enquiry.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Enquiry ID |
| `property_id` | `Long` | `BIGINT` | `NOT NULL` | Target property ID |
| `property_title` | `String` | `VARCHAR(255)` | Nullable | Snapshot of property title |
| `customer_id` | `Long` | `BIGINT` | `NOT NULL` | Enquiring customer ID |
| `customer_name` | `String` | `VARCHAR(255)` | Nullable | Snapshot from `UserService` |
| `customer_email` | `String` | `VARCHAR(255)` | Nullable | Snapshot from `UserService` |
| `lister_id` | `Long` | `BIGINT` | `NOT NULL` | Property owner/agent ID |
| `message` | `String` | `TEXT` | `NOT NULL` | Customer question |
| `reply` | `String` | `TEXT` | Nullable | Lister reply |
| `status` | `EnquiryStatus` | `VARCHAR(255)` | `NOT NULL` | `NEW`, `RESPONDED`, `CLOSED` |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Created timestamp |
| `replied_at` | `LocalDateTime` | `DATETIME(6)` | Nullable | Reply timestamp |

### 3.7 `visit_db.site_visits` (`SiteVisit.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Visit ID |
| `property_id` | `Long` | `BIGINT` | `NOT NULL` | Target property ID |
| `property_title` | `String` | `VARCHAR(255)` | Nullable | Snapshot of title |
| `customer_id` | `Long` | `BIGINT` | `NOT NULL` | Requesting customer ID |
| `customer_name` | `String` | `VARCHAR(255)` | Nullable | Snapshot from `UserService` |
| `customer_phone` | `String` | `VARCHAR(255)` | Nullable | Snapshot from `UserService` |
| `lister_id` | `Long` | `BIGINT` | `NOT NULL` | Property owner/agent ID |
| `visit_date` | `LocalDate` | `DATE` | `NOT NULL` | Requested/rescheduled date |
| `visit_time` | `LocalTime` | `TIME(6)` | `NOT NULL` | Requested/rescheduled time |
| `notes` | `String` | `VARCHAR(255)` | Nullable | Customer notes |
| `lister_notes` | `String` | `VARCHAR(255)` | Nullable | Lister notes |
| `status` | `VisitStatus` | `VARCHAR(255)` | `NOT NULL` | `REQUESTED`, `APPROVED`, `REJECTED`, `CANCELLED`, `COMPLETED` |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Created timestamp |
| `updated_at` | `LocalDateTime` | `DATETIME(6)` | Nullable | Last status update |

### 3.8 `notification_db.notifications` (`Notification.java`)
| Column | Java Type | SQL Type | Constraints | Notes |
|---|---|---|---|---|
| `id` | `Long` | `BIGINT AUTO_INCREMENT` | `PRIMARY KEY` | Notification ID |
| `user_id` | `Long` | `BIGINT` | `NOT NULL` | Recipient user ID |
| `type` | `String` | `VARCHAR(255)` | `NOT NULL` | `NEW_ENQUIRY`, `ENQUIRY_REPLY`, `VISIT_REQUEST`, `VISIT_STATUS` |
| `title` | `String` | `VARCHAR(255)` | `NOT NULL` | Notification heading |
| `message` | `String` | `TEXT` | `NOT NULL` | Detailed message |
| `reference_id` | `Long` | `BIGINT` | Nullable | Enquiry ID or Visit ID |
| `is_read` | `boolean` | `BIT(1)` / `BOOLEAN` | `NOT NULL` | Read flag (`false` initially) |
| `created_at` | `LocalDateTime` | `DATETIME(6)` | `NOT NULL` | Timestamp |

---

## 4. Relationship Summary
- **One-to-One (Logical across services)**: `auth_users.id` ↔ `user_profiles.id` (same numeric ID assigned when registering or seeding).
- **One-to-Many (Physical SQL FK)**: `properties` (1) → `property_images` (N) via `property_images.property_id` (`@OneToMany` in `Property.java`, `@ManyToOne` in `PropertyImage.java`).
- **One-to-Many (Logical across services)**:
  - `user_profiles` (1) → `properties` (N) via `owner_id`
  - `properties` (1) → `deals` (N), `enquiries` (N), `site_visits` (N) via `property_id`
  - `user_profiles` (1) → `notifications` (N) via `user_id`
- **Many-to-Many**: None present in the current schema.

---

## 5. How Data Flows from Frontend to Database
1. User fills a React form (e.g., Add Property or Schedule Visit) and submits.
2. Axios (`axiosClient.js`) attaches `Authorization: Bearer <JWT>` and sends JSON to Vite (`localhost:5173/api/...`).
3. Vite forwards the request to the matching microservice (`8081`–`8087`).
4. `JwtAuthFilter` parses the token and stores `userId` + `ROLE_<role>` in `SecurityContextHolder`.
5. The Spring `@RestController` validates the DTO with `@Valid` and calls the `@Service`.
6. The `@Service` runs business rules (ownership check, future date check, conflict check, etc.) and calls `JpaRepository.save(...)`.
7. Hibernate executes parameterized JDBC `INSERT`/`UPDATE` statements against that service's MySQL 8 database.

---

## 6. Equivalent SQL Table Reference
*(Auto-generated at runtime by Hibernate `ddl-auto=update`; database creation script is at `scripts/init-databases.sql`.)*

```sql
-- Database creation (scripts/init-databases.sql)
CREATE DATABASE IF NOT EXISTS auth_db;
CREATE DATABASE IF NOT EXISTS user_db;
CREATE DATABASE IF NOT EXISTS property_db;
CREATE DATABASE IF NOT EXISTS enquiry_db;
CREATE DATABASE IF NOT EXISTS visit_db;
CREATE DATABASE IF NOT EXISTS notification_db;

-- Key tables (matching JPA @Entity definitions)
-- auth_db.auth_users
CREATE TABLE IF NOT EXISTS auth_db.auth_users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    enabled BIT(1) NOT NULL,
    created_at DATETIME(6) NOT NULL
);

-- property_db.properties & property_images (showing physical FK)
CREATE TABLE IF NOT EXISTS property_db.property_images (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    property_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    image_url VARCHAR(255) NOT NULL,
    display_order INT,
    CONSTRAINT fk_property_images_property
        FOREIGN KEY (property_id) REFERENCES property_db.properties(id)
);
```
