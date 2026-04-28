# Campus Connect Backend

Spring Boot + PostgreSQL backend for the existing Campus Connect frontend.

## Included features

- Role-aware complaints API for `student`, `faculty`, `hod`, and `admin`
- Public vs private complaint visibility
- Complaint creator identity hidden from public feeds and visible to HOD/admin inbox views
- Complaint status updates by department HOD or admin
- Resolved complaints automatically archived after 24 hours
- Club creation by HOD/admin with president lookup by email or college ID
- Core-member management limited to club presidents
- Club notices and events posting by president and core members
- Email notifications for complaint and club actions

## Project structure

- `src/main/java/com/campusconnect/portal/controller` REST APIs
- `src/main/java/com/campusconnect/portal/service` business logic
- `src/main/java/com/campusconnect/portal/model` JPA entities and enums
- `src/main/java/com/campusconnect/portal/repository` database repositories
- `src/main/resources/application.properties` PostgreSQL and mail configuration

## Database setup

1. Install PostgreSQL.
2. Create a database named `campus_connect`.
3. Update credentials in `src/main/resources/application.properties`.

Example:

```sql
CREATE DATABASE campus_connect;
```

## Run

1. Install Maven if it is not already available.
2. From the `backend` folder run:

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080`.

## Main API endpoints

- `POST /api/complaints`
- `GET /api/complaints/public`
- `GET /api/complaints/mine?userId=1`
- `GET /api/complaints/inbox?actorUserId=4`
- `PATCH /api/complaints/{id}/status`
- `POST /api/clubs`
- `POST /api/clubs/{clubId}/members/core`
- `DELETE /api/clubs/{clubId}/members/core/{memberUserId}?actorUserId=2`
- `POST /api/clubs/{clubId}/posts`
- `GET /api/clubs/{clubId}/posts?type=NOTICE`
- `DELETE /api/clubs/posts/{postId}?actorUserId=2`

## Seed data

The app seeds a few sample users on first startup:

- `STU001` / `student1@griet.edu`
- `STU002` / `student2@griet.edu`
- `FAC001` / `faculty1@griet.edu`
- `HOD001` / `hod.cse@griet.edu`
- `ADM001` / `admin@griet.edu`
