# Chapter 4 System Design

## 1. System Overview

The project "Meeting Room Intelligent Scheduling Recommendation System" aims to solve low scheduling efficiency, fragmented room information, and weak decision support in traditional meeting room booking. The system targets enterprise and campus office scenarios and provides unified capabilities including meeting room query, time-slot query, reservation/cancellation, and intelligent recommendation.

From a business perspective, the system supports two core user roles: ordinary users and administrators. Ordinary users complete registration/login, room browsing, available time-slot selection, and reservation submission. Administrators are responsible for room, equipment, slot, reservation, and user data governance. From a technical perspective, the system adopts a front-end/back-end separated architecture, uses JWT for stateless authentication, and ensures booking consistency with transactional operations.

The current implementation in this project has completed the core end-to-end loop of "query -> recommendation -> reservation -> cancellation" and provides the basis for later expansion into personalized and data-driven recommendation strategies.

## 2. System Architecture

### 2.1 Overall Architecture

The system follows a Browser/Server model and a front-end/back-end separated pattern. The frontend is responsible for interaction and state presentation, while the backend provides RESTful APIs, domain services, and data persistence.

```mermaid
graph LR
  U[User/Admin] --> FE[Vue3 + Element Plus Frontend]
  FE --> API[Spring Boot REST API]
  API --> SVC[Service Layer\nRecommendation/Reservation/Auth]
  SVC --> ORM[MyBatis-Plus Mapper]
  ORM --> DB[(MySQL meeting_room)]
```

### 2.2 Backend Layered Design

The backend uses a typical four-layer structure:

- Controller layer: Handles HTTP requests, parameter validation, and unified response wrapping (`ApiResponse`).
- Service layer: Implements core business logic such as authentication, recommendation scoring, reservation transaction, and slot occupancy/release.
- Mapper layer: Uses MyBatis-Plus to perform object-relational mapping and SQL execution.
- Entity/DTO layer: Defines persistent objects and request data transfer objects.

### 2.3 Security and Access Control

The system uses JWT-based stateless authentication:

- Open endpoints: `/api/auth/**`.
- Protected endpoints: Other `/api/**` endpoints are intercepted by `JwtAuthInterceptor`.
- Password security: `BCryptPasswordEncoder` for encrypted storage and verification.

This design reduces server session pressure and supports horizontal scaling.

## 3. Database Design

### 3.1 Design Principles

The database design follows normalization and consistency principles:

- Separate core objects into dedicated tables (`meeting_room`, `time_slot`, `reservation`, etc.).
- Enforce relational integrity through foreign keys.
- Use unique constraints and status fields to prevent duplicate bookings and support business state transitions.
- Add indexes for high-frequency query fields.

### 3.2 Core Table Design

#### (1) `user` table

| Field | Type | Constraint | Description |
| --- | --- | --- | --- |
| id | BIGINT UNSIGNED | PK, AUTO_INCREMENT | User ID |
| username | VARCHAR(64) | UNIQUE, NOT NULL | Login name |
| password | VARCHAR(255) | NOT NULL | Encrypted password |
| role | ENUM('ADMIN','USER') | NOT NULL | User role |
| create_time | DATETIME | NOT NULL | Registration time |

#### (2) `meeting_room` table

| Field | Type | Constraint | Description |
| --- | --- | --- | --- |
| id | BIGINT UNSIGNED | PK | Room ID |
| name | VARCHAR(100) | NOT NULL | Room name |
| capacity | INT | NOT NULL | Capacity |
| location | VARCHAR(200) | NOT NULL | Location |
| status | ENUM('AVAILABLE','UNAVAILABLE','MAINTENANCE') | NOT NULL | Room state |

#### (3) `equipment` table

| Field | Type | Constraint | Description |
| --- | --- | --- | --- |
| id | BIGINT UNSIGNED | PK | Equipment record ID |
| room_id | BIGINT UNSIGNED | FK -> meeting_room.id | Associated room |
| equipment_name | VARCHAR(100) | NOT NULL | Equipment name |

#### (4) `time_slot` table

| Field | Type | Constraint | Description |
| --- | --- | --- | --- |
| id | BIGINT UNSIGNED | PK | Slot ID |
| room_id | BIGINT UNSIGNED | FK -> meeting_room.id | Associated room |
| start_time | DATETIME | NOT NULL | Slot start |
| end_time | DATETIME | NOT NULL, CHECK end > start | Slot end |
| status | ENUM('FREE','BOOKED','LOCKED') | NOT NULL | Slot state |

Unique constraint: `(room_id, start_time, end_time)` ensures no duplicate slot definitions.

#### (5) `reservation` table

| Field | Type | Constraint | Description |
| --- | --- | --- | --- |
| id | BIGINT UNSIGNED | PK | Reservation ID |
| user_id | BIGINT UNSIGNED | FK -> user.id | Booking user |
| room_id | BIGINT UNSIGNED | FK -> meeting_room.id | Target room |
| time_slot_id | BIGINT UNSIGNED | FK -> time_slot.id, UNIQUE | Target slot |
| create_time | DATETIME | NOT NULL | Created time |
| status | ENUM('PENDING','CONFIRMED','CANCELLED') | NOT NULL | Reservation state |

### 3.3 Entity Relationship Description

- One room can have multiple equipment records (1:N).
- One room can have multiple time slots (1:N).
- One user can have multiple reservations (1:N).
- One slot can map to at most one active reservation through unique constraint and status control.

## 4. Functional Modules

### 4.1 User and Authentication Module

- User registration (`/api/auth/register`, `/api/user/register`).
- User login (`/api/auth/login`, `/api/user/login`).
- JWT issuance and validation, user identity parsing, and role information carrying.

### 4.2 Meeting Room Query Module

- Room list retrieval by required capacity (`/api/rooms`).
- Room detail retrieval (`/api/rooms/{id}`).
- Availability filtering by room status.

### 4.3 Time-Slot Management Module

- Query free slots by room and optional time range (`/api/timeslots/{roomId}`).
- Slot status transitions (`FREE -> BOOKED -> FREE`) through reservation and cancellation actions.

### 4.4 Reservation Management Module

- Create reservation (`/api/reservations`).
- Cancel reservation (`/api/reservations/{id}`).
- Transactional consistency: reservation insert and slot occupancy update are committed/rolled back together.

### 4.5 Intelligent Recommendation Module

- Build candidate set from available rooms.
- Compute weighted score by capacity fit, temporal fit, and equipment match.
- Return Top-N recommendation results (current implementation: Top 3).

### 4.6 Management and Expansion Module

Frontend already reserves admin pages and API interfaces for room/equipment/reservation/user management, providing extension entry points for full administrative governance.

## 5. Recommendation Algorithm Design

### 5.1 Problem Modeling

Given user request constraints:

- Required capacity `C_req`
- Time interval `[T_start, T_end]`
- Required equipment set `E_req`

For each candidate room `r`, compute total score:

`Score(r) = S_capacity(r) + S_time(r) + S_equipment(r)`

Then sort descending and output Top 3.

### 5.2 Candidate Filtering

Initial candidate rooms satisfy:

- Room status is `AVAILABLE`.

For each candidate room, the algorithm loads:

- Room equipment set from `equipment` table.
- Free slot list (`status = FREE`) from `time_slot` table.

### 5.3 Scoring Strategy

#### (1) Capacity score `S_capacity` (weight 40)

Let `diff = C_room - C_req`:

- If `diff >= 0`: `S_capacity = max(0, 40 - 2 * diff)`.
- If `diff < 0`: `S_capacity = max(0, 40 + 4 * diff)`.

Interpretation: oversize rooms are penalized mildly; undersized rooms are penalized more heavily.

#### (2) Time score `S_time` (weight 40)

For request interval and each free slot of a room, compute interval gap in minutes. If overlap exists, gap is 0. Let minimum gap be `g_min`:

`S_time = max(0, 40 - floor(g_min / 15))`

Interpretation: rooms with free slots closer to the requested time gain higher score.

#### (3) Equipment score `S_equipment` (weight 20)

If required equipment is non-empty:

`S_equipment = round(20 * |E_req ∩ E_room| / |E_req|)`

Equipment names are normalized by trim + lowercase before matching.

### 5.4 Algorithm Complexity

Assume:

- Number of candidate rooms: `R`
- Average free slots per room: `S`
- Required equipment count: `K`

Main complexity is approximately `O(R * (S + K))`, suitable for medium-scale internal scheduling scenarios.

### 5.5 Optimization Directions

- Dynamic weight tuning based on booking feedback.
- User preference modeling (historical room choice, department habits).
- Multi-objective optimization (distance, cost, energy usage).
- Caching hot query results and precomputing slot features.

## 6. System Workflow

### 6.1 Login and Authentication Workflow

1. User submits username/password.
2. Backend verifies credentials and returns JWT.
3. Frontend stores token and attaches `Authorization: Bearer <token>` in subsequent calls.
4. Interceptor validates token and injects current user context.

### 6.2 Recommendation and Booking Workflow

```mermaid
sequenceDiagram
  participant U as User
  participant FE as Frontend
  participant API as Backend API
  participant REC as Recommendation Service
  participant DB as MySQL

  U->>FE: Input capacity/time/equipment conditions
  FE->>API: Request room list and slot data
  API->>REC: Execute recommendation scoring
  REC->>DB: Query rooms/equipment/free slots
  DB-->>REC: Return candidate data
  REC-->>API: Return Top 3 rooms
  API-->>FE: Return recommendation result
  U->>FE: Select room and slot, submit reservation
  FE->>API: POST /api/reservations
  API->>DB: Insert reservation + update slot status (transaction)
  DB-->>API: Commit
  API-->>FE: Reservation success
```

### 6.3 Cancellation Workflow

1. User initiates cancellation.
2. Backend updates reservation status to `CANCELLED`.
3. Backend restores slot status to `FREE`.
4. Transaction ensures state consistency.

### 6.4 Exception Handling Workflow

Unified exception handling component converts validation/auth/business exceptions into standard API response format, improving frontend integration consistency and fault diagnosis efficiency.

## 7. Technology Stack

### 7.1 Backend Stack

- Java 17
- Spring Boot 3.3.2
- MyBatis-Plus 3.5.7
- MySQL 8.x (driver: `mysql-connector-j`)
- JWT (`jjwt` 0.12.6)
- BCrypt password hashing (`spring-security-crypto`)

### 7.2 Frontend Stack

- Vue 3.5.13
- Vue Router 4.5.0
- Pinia 2.3.0
- Element Plus 2.9.0
- Axios 1.7.7
- Vite 6.2.0

### 7.3 Engineering and Runtime Configuration

- Backend default port: `8080`
- Database: `meeting_room`
- Timezone setting: `Asia/Shanghai`
- MyBatis-Plus camel-case mapping and SQL log output enabled

The above technology combination provides good balance among development efficiency, maintainability, and extensibility, and supports subsequent iterations toward more advanced intelligent scheduling capabilities.
