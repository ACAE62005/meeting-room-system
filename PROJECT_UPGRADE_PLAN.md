# PROJECT_UPGRADE_PLAN

## 1. Login & Register System

### 1.1 User Login
- Build a `/api/auth/login` endpoint to authenticate by `username/email + password`.
- Store passwords using `BCrypt` hash; never store plaintext passwords.
- Return JWT token and basic user profile after successful login.
- Frontend stores token in memory + persistent storage (with controlled lifecycle), and injects it into request headers.

### 1.2 User Registration
- Build a `/api/auth/register` endpoint for new user signup.
- Validate uniqueness for `username` and `email`.
- Enforce password policy (minimum length, complexity, and optional blacklist check).
- Assign default role `USER` after registration.

### 1.3 JWT Authentication
- Use `Spring Security + JWT` filter chain.
- Add access token validation on protected APIs.
- Suggested claims: `userId`, `username`, `role`, `exp`.
- Configure role-based route protection:
- `USER`: reservation and recommendation functions.
- `ADMIN`: dashboard and management functions.
- Add refresh-token mechanism (recommended) to improve user session experience.

## 2. Admin Dashboard

### 2.1 Meeting Room Management
- CRUD for meeting rooms.
- Manage room metadata: name, location, capacity, status.
- Configure room availability rules and operating time windows.

### 2.2 Equipment Management
- CRUD for equipment catalog (projector, whiteboard, video conference device, etc.).
- Bind room-equipment relationships.
- Support equipment status tracking: available, maintenance, unavailable.

### 2.3 Reservation Management
- View reservation list by date, room, user, and status.
- Approve/reject/cancel reservations with operation logs.
- Provide conflict markers and exception alerts.

### 2.4 User Management
- User list and search.
- Enable/disable users and reset passwords.
- Assign roles (`USER`, `ADMIN`) and audit role changes.

## 3. Reservation Conflict Detection

### 3.1 Prevent Overlapping Reservations
- Before inserting reservation data, run conflict query:
- Conflict condition: `newStart < existingEnd AND newEnd > existingStart`.
- Restrict within same room and active reservation statuses.
- Use transaction + row-level lock (or equivalent strategy) to avoid concurrent race conditions.

### 3.2 Validate Time Slots
- Validate `startTime < endTime`.
- Validate reservation is within allowed room schedule.
- Validate minimum reservation unit (for example, 30 minutes).
- Validate lead time and maximum advance booking period.
- Reject invalid input with clear error codes and messages.

## 4. Recommendation Algorithm Description

### 4.1 Capacity Score
- Goal: match room capacity with participant count while reducing waste.
- Suggested formula:
- `capacityScore = max(0, 1 - abs(roomCapacity - participantCount) / roomCapacity)`

### 4.2 Time Score
- Goal: prefer rooms with high historical availability in requested time slot.
- Suggested factors:
- Real-time availability (hard condition).
- Historical occupancy rate for similar time windows (soft score).
- Suggested normalized output range: `0.0 - 1.0`.

### 4.3 Equipment Score
- Goal: prioritize rooms meeting required equipment conditions.
- Suggested formula:
- `equipmentScore = matchedRequiredEquipment / totalRequiredEquipment`
- Optional bonus for extra preferred equipment.

### 4.4 Total Score Calculation
- Weighted sum model:
- `totalScore = w1 * capacityScore + w2 * timeScore + w3 * equipmentScore`
- Initial recommended weights:
- `w1 = 0.35`, `w2 = 0.30`, `w3 = 0.35`
- Sort by `totalScore` descending, then by nearest available start time.

## 5. Database ER Diagram Description

### 5.1 Core Entities
- `user`: user account and profile information.
- `role`: role definition.
- `user_role`: user-role mapping.
- `meeting_room`: room metadata.
- `equipment`: equipment metadata.
- `meeting_room_equipment`: room-equipment mapping.
- `reservation`: reservation records.
- `timeslot_rule`: bookable schedule rules.
- `operation_log`: management action audit records.

### 5.2 Main Relationships
- One `user` to many `reservation`.
- One `meeting_room` to many `reservation`.
- Many `meeting_room` to many `equipment` via `meeting_room_equipment`.
- Many `user` to many `role` via `user_role`.
- One `meeting_room` to many `timeslot_rule`.

### 5.3 ER Diagram (Text Form)
```mermaid
erDiagram
  USER ||--o{ RESERVATION : creates
  MEETING_ROOM ||--o{ RESERVATION : has
  USER ||--o{ USER_ROLE : maps
  ROLE ||--o{ USER_ROLE : maps
  MEETING_ROOM ||--o{ MEETING_ROOM_EQUIPMENT : contains
  EQUIPMENT ||--o{ MEETING_ROOM_EQUIPMENT : used_by
  MEETING_ROOM ||--o{ TIMESLOT_RULE : constrained_by
```

## 6. System Architecture

### 6.1 Frontend (Vue3 + Vite + Element Plus)
- SPA client with route-based modules: login, booking, recommendation, admin dashboard.
- Use Axios interceptors for token injection and unified error handling.
- Use role-based route guards for permission control.

### 6.2 Backend (Spring Boot + MyBatis-Plus)
- Layered architecture: `Controller -> Service -> Mapper -> MySQL`.
- Modules:
- `auth` for login/register/JWT.
- `reservation` for booking and conflict detection.
- `recommendation` for score calculation and ranking.
- `admin` for management APIs.
- Add global exception handling, audit logs, and API validation.

### 6.3 Database (MySQL)
- Core business tables for users, rooms, equipment, reservations, and rules.
- Add proper indexes:
- Reservation composite index: `(meeting_room_id, start_time, end_time, status)`.
- User unique indexes: `(username)`, `(email)`.
- Enforce data consistency through foreign keys and transactional operations.