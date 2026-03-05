# Database Design

## 1. Design Overview

The database of the Meeting Room Intelligent Scheduling Recommendation System is designed around five core entities:

- `user`
- `meeting_room`
- `equipment`
- `time_slot`
- `reservation`

The schema uses MySQL InnoDB, foreign key constraints, and state fields to ensure data consistency for booking, cancellation, and recommendation workflows.

## 2. Table Design

## 2.1 `user` Table

### Fields

| Field | Type | Constraints | Description |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | User primary key |
| `username` | VARCHAR(64) | NOT NULL, UNIQUE | Login username |
| `password` | VARCHAR(255) | NOT NULL | Encrypted password |
| `role` | ENUM('ADMIN','USER') | NOT NULL, DEFAULT 'USER' | User role |
| `create_time` | DATETIME | NOT NULL, DEFAULT CURRENT_TIMESTAMP | User creation time |

### Description

Stores account credentials and role information for authentication and authorization.

### Relationships

- One `user` can have multiple `reservation` records (1:N).
- Referenced by `reservation.user_id`.

## 2.2 `meeting_room` Table

### Fields

| Field | Type | Constraints | Description |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Meeting room primary key |
| `name` | VARCHAR(100) | NOT NULL | Room name |
| `capacity` | INT | NOT NULL | Room capacity |
| `location` | VARCHAR(200) | NOT NULL | Physical location |
| `status` | ENUM('AVAILABLE','UNAVAILABLE','MAINTENANCE') | NOT NULL, DEFAULT 'AVAILABLE' | Room availability state |

### Description

Stores static and operational attributes of meeting rooms for filtering and recommendation.

### Relationships

- One `meeting_room` can have multiple `equipment` records (1:N).
- One `meeting_room` can have multiple `time_slot` records (1:N).
- One `meeting_room` can have multiple `reservation` records (1:N).
- Referenced by `equipment.room_id`, `time_slot.room_id`, and `reservation.room_id`.

## 2.3 `equipment` Table

### Fields

| Field | Type | Constraints | Description |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Equipment record primary key |
| `room_id` | BIGINT UNSIGNED | NOT NULL, FK -> `meeting_room.id` | Related room ID |
| `equipment_name` | VARCHAR(100) | NOT NULL | Equipment name |

### Description

Stores room-equipment mapping to support equipment-based recommendation matching.

### Relationships

- Many `equipment` records belong to one `meeting_room` (N:1).
- `ON DELETE CASCADE`: deleting a room removes its equipment records.

## 2.4 `time_slot` Table

### Fields

| Field | Type | Constraints | Description |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Time slot primary key |
| `room_id` | BIGINT UNSIGNED | NOT NULL, FK -> `meeting_room.id` | Related room ID |
| `start_time` | DATETIME | NOT NULL | Slot start time |
| `end_time` | DATETIME | NOT NULL, CHECK(`end_time` > `start_time`) | Slot end time |
| `status` | ENUM('FREE','BOOKED','LOCKED') | NOT NULL, DEFAULT 'FREE' | Slot status |

Additional constraints:

- UNIQUE(`room_id`, `start_time`, `end_time`) to prevent duplicated slot definitions in the same room.

### Description

Represents schedulable time resources for each room and supports conflict control in reservation logic.

### Relationships

- Many `time_slot` records belong to one `meeting_room` (N:1).
- One `time_slot` can be associated with at most one `reservation` because `reservation.time_slot_id` is UNIQUE.

## 2.5 `reservation` Table

### Fields

| Field | Type | Constraints | Description |
| --- | --- | --- | --- |
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Reservation primary key |
| `user_id` | BIGINT UNSIGNED | NOT NULL, FK -> `user.id` | Booking user ID |
| `room_id` | BIGINT UNSIGNED | NOT NULL, FK -> `meeting_room.id` | Reserved room ID |
| `time_slot_id` | BIGINT UNSIGNED | NOT NULL, FK -> `time_slot.id`, UNIQUE | Reserved slot ID |
| `create_time` | DATETIME | NOT NULL, DEFAULT CURRENT_TIMESTAMP | Reservation creation time |
| `status` | ENUM('PENDING','CONFIRMED','CANCELLED') | NOT NULL, DEFAULT 'PENDING' | Reservation state |

### Description

Stores booking transactions and status transitions. It is the core table that connects users, rooms, and time slots.

### Relationships

- Many `reservation` records belong to one `user` (N:1).
- Many `reservation` records belong to one `meeting_room` (N:1).
- One `reservation` maps to exactly one `time_slot`; each `time_slot` can appear in at most one reservation due to UNIQUE constraint.

## 3. ER Diagram Description

The ER model is centered on `reservation` as the transactional hub:

- `user` and `meeting_room` are master entities.
- `equipment` and `time_slot` are dependent entities of `meeting_room`.
- `reservation` references `user`, `meeting_room`, and `time_slot` simultaneously.
- The `time_slot` to `reservation` relationship is effectively 1:0..1 at the data-constraint level (one slot may be unreserved, but cannot be reserved by multiple reservations).

This structure ensures clear ownership boundaries, referential integrity, and strong support for scheduling conflict prevention.

### Mermaid ER Diagram

```mermaid
erDiagram
    USER ||--o{ RESERVATION : places
    MEETING_ROOM ||--o{ EQUIPMENT : has
    MEETING_ROOM ||--o{ TIME_SLOT : defines
    MEETING_ROOM ||--o{ RESERVATION : booked_for
    TIME_SLOT ||--o| RESERVATION : allocated_to

    USER {
        BIGINT id PK
        VARCHAR username
        VARCHAR password
        ENUM role
        DATETIME create_time
    }

    MEETING_ROOM {
        BIGINT id PK
        VARCHAR name
        INT capacity
        VARCHAR location
        ENUM status
    }

    EQUIPMENT {
        BIGINT id PK
        BIGINT room_id FK
        VARCHAR equipment_name
    }

    TIME_SLOT {
        BIGINT id PK
        BIGINT room_id FK
        DATETIME start_time
        DATETIME end_time
        ENUM status
    }

    RESERVATION {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT room_id FK
        BIGINT time_slot_id FK
        DATETIME create_time
        ENUM status
    }
```
