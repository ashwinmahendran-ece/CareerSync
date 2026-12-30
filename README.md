# PlaceTrack — Dual Login Placement Tracker

A production-ready full-stack campus placement tracking system with separate **Student** and **Admin (TPO)** portals, built with **Spring Boot 3.2 (Java 17)**, **MySQL / H2**, **Spring Security + JWT**, and **React + TypeScript + Vite**.

---

## Architecture Overview

```mermaid
flowchart LR
    Client["React + TypeScript SPA<br/>(Student & Admin Portals)"] -->|HTTPS / REST + Bearer JWT| RL["RateLimitingFilter<br/>(Sliding Window IP+Route)"]
    RL --> JWT["JwtAuthenticationFilter<br/>(Stateless SessionCreationPolicy.STATELESS)"]
    JWT --> Sec["SecurityConfig + @PreAuthorize<br/>(ROLE_STUDENT / ROLE_ADMIN)"]
    Sec --> Ctrl["Spring MVC Controllers<br/>(Auth, Student, Admin, Document, Public)"]
    Ctrl --> Svc["Service Layer + BoundedLruCacheManager<br/>(LRU + TTL Eviction & @CacheEvict)"]
    Svc --> Repo["Spring Data JPA Repositories<br/>(@EntityGraph + Batch Counts)"]
    Repo --> DB[("MySQL / H2 Database")]
    Svc --> Store["Local Document Storage<br/>(Authenticated Download)"]
    Svc --> Mail["Async EmailService<br/>(SMTP)"]
```

- **Backend (`src/main/java/com/placement/tracker`)**:
  - **Authentication & Security**: Stateless short-lived JWT access tokens (`15m` default) + SHA-256 hashed refresh tokens with rotation and reuse detection. Password reset and email verification tokens are also SHA-256 hashed with expiration. Rate limiting protects `/auth/*` endpoints.
  - **Role-Based Access Control**: `ROLE_STUDENT`, `ROLE_ADMIN`, `ROLE_SUPER_ADMIN` enforced at both `SecurityConfig` and `@PreAuthorize` method level, plus service-layer ownership checks.
  - **Standardized API Envelope**: All JSON endpoints return `ApiResponse<T>` (`success`, `message`, `data`, `meta`, `timestamp`), with centralized error handling in `GlobalExceptionHandler`.
  - **Core Modules**: Student Profiles & Document Verification, Company & Recruiter Verification, Placement Drives & Eligibility, Applications with `ApplicationStatusHistory` audit trail, Multi-round Interview Schedules, Offers & Configurable Placement Rules (`system_settings`), Notifications & Async Email, Excel/PDF Reports, and OpenAPI/Swagger UI.
- **Frontend (`frontend/`)**:
  - React 18 + TypeScript + Vite SPA with Dual Login (`Student Login` / `Admin Login`), automatic JWT refresh on 401, role-protected routes, Student Portal, and Admin Dashboard.

---

## Environment Variables

Copy `.env.example` to `.env` (or export variables in your shell/deployment environment):

| Variable | Default (Dev) | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `DB_URL` | `jdbc:mysql://localhost:3306/placement_tracker?...` | JDBC URL |
| `DB_USERNAME` | `root` | Database username |
| `DB_PASSWORD` | _(empty)_ | Database password |
| `JWT_SECRET` | _(dev placeholder)_ | **Required in prod**: >= 32-char HMAC-SHA256 secret |
| `JWT_EXPIRATION_MS` | `900000` | Access token TTL (15 min) |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` | Refresh token TTL (7 days) |
| `ADMIN_REGISTRATION_SECRET` | _(empty)_ | Optional secret to register additional admins |
| `RATE_LIMIT_ENABLED` | `true` | Enable sliding-window rate limiter on `/auth/*` |
| `FRONTEND_URL` | `http://localhost:5147,http://localhost:5173` | Allowed CORS origins (comma-separated) |
| `UPLOAD_DIR` | `uploads` | Directory for student resumes and documents |
| `SEED_ENABLED` | `true` | Seed demo admin, student, companies, drives, and rules |

---

## Local Development Setup

### 1. Database Setup (MySQL)

```sql
CREATE DATABASE IF NOT EXISTS placement_tracker;
```

Tables are automatically created/updated by Hibernate (`spring.jpa.hibernate.ddl-auto=update`) and seeded by `DataSeeder` on startup when `SEED_ENABLED=true`:
- **Admin**: `admin@placementtracker.com` / `Admin@1234`
- **Student**: `student@placementtracker.com` / `Student@1234`

### 2. Run Backend

```powershell
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

Backend API base URL: `http://localhost:8080/api`  
Swagger UI: `http://localhost:8080/api/swagger-ui.html`

### 3. Run Frontend

```powershell
cd frontend
npm install
npm run dev
```

Frontend URL: `http://localhost:5147` (proxies `/api` to `http://localhost:8080`).

---

## Testing & Build Commands

### Backend Integration Tests (H2 in-memory `test` profile)

```powershell
mvn test
mvn package -DskipTests
```

### Frontend Tests & Production Build

```powershell
cd frontend
npm test
npm run build
```

---

## Key API Endpoints

- **Auth (`/api/auth`)**: `POST /login`, `POST /register`, `POST /register/admin`, `POST /refresh`, `POST /logout`, `POST /forgot-password`, `POST /reset-password`, `GET /verify-email`
- **Student (`/api/student`)**: `GET/PUT /profile`, `GET /dashboard`, `POST /resume`, `GET/POST /documents`, `DELETE /documents/{id}`, `GET /drives/eligible`, `POST /drives/{id}/apply`, `GET /applications`, `GET /applications/{id}/history`, `DELETE /applications/{id}`, `GET /interviews`, `GET /offers`, `POST /offers/{id}/respond`, `GET /notifications`
- **Admin (`/api/admin`)**: `GET /dashboard`, `GET /students` (search/filter/sort/paginate), `PUT /students/{id}/eligibility`, `PUT /students/{id}/placed`, `GET /documents`, `PUT /documents/{id}/verify`, `GET/POST /companies`, `PUT /companies/{id}/verify`, `GET/POST/PUT/DELETE /drives`, `GET /drives/{id}/applications`, `PUT /applications/{id}/status`, `POST/PUT /interviews`, `GET/POST /offers`, `PUT /offers/{id}/revoke`, `GET/PUT /settings/{key}`, `GET /reports/students/excel`, `GET /reports/placement/pdf`
- **Documents (`/api/documents`)**: `GET /{id}/download` (authenticated owner or admin only)
