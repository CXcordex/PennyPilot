# PennyPilot Architecture

> **Tagline:** Navigate your finances with confidence.

## High-Level System Architecture

PennyPilot uses a clean **layered modular monolith** architecture with a decoupled **React + Vite** Single Page Application (SPA) communicating over HTTPS/JSON with a **Spring Boot 3.5 (Java 21)** REST API.

```mermaid
flowchart LR
    User["User Browser (Desktop / Tablet / Mobile)"] -->|HTTPS| Netlify["Netlify / Nginx SPA (React + Vite + Tailwind + Recharts)"]
    Netlify -->|REST JSON + Bearer JWT| API["Render / Docker API (Spring Boot 3.5 + Spring Security)"]
    API -->|Spring Data JPA + Flyway| DB["MySQL 8 (Local) / Neon PostgreSQL (Prod)"]
    API -->|HTTPS RestClient| Brevo["Brevo Transactional Email API"]
    API -->|Optional Local SMTP| SMTP["Gmail / Local SMTP Server"]
```

## Backend Request Flow

```
HTTP Request
  -> CorsFilter / SecurityFilterChain
  -> JwtAuthenticationFilter (extracts & validates Bearer JWT, loads UserPrincipal)
  -> RestController (@Valid request DTO validation)
  -> Service Layer (@Transactional business logic, user ownership checks, rate limiting)
  -> Repository Layer (Spring Data JPA / Specifications scoped by userId)
  -> Database (MySQL 8 or PostgreSQL 16 via Flyway-managed schema)
```

## Key Architectural Decisions

1. **Strict User Data Isolation:** Every domain service derives the authenticated user ID from `SecurityUtils.getCurrentUserId()` (populated exclusively from the verified JWT's `UserPrincipal`). Client-supplied user IDs are never accepted or trusted.
2. **DTO Isolation:** JPA entities (`UserEntity`, `CategoryEntity`, `IncomeEntity`, `ExpenseEntity`) are never exposed directly from controllers; `EntityMapper` converts entities to immutable response DTOs.
3. **Cross-Database Flyway Migrations:**
   - `db/migration/mysql` runs under the `local` profile (MySQL 8).
   - `db/migration/postgresql` runs under the `prod` profile (Neon PostgreSQL).
   - Hibernate uses `ddl-auto: validate` in both profiles to catch any schema drift early without ever dropping production data.
4. **Stateless JWT & Storage Tradeoff:**
   - Short-lived HMAC-SHA256 JWTs (`JWT_EXPIRATION_MS=86400000` / 24h by default) are issued on `/auth/login` and `/auth/signup` and stored in `localStorage` under `pennypilot_token` for seamless cross-origin SPA requests between Netlify and Render.
   - Tradeoff: `localStorage` is readable by same-origin JavaScript if an XSS vulnerability existed, whereas `HttpOnly; SameSite=None` cookies complicate cross-domain deployments and require CSRF tokens. PennyPilot mitigates XSS by React's automatic output escaping, strict input validation, zero `dangerouslySetInnerHTML`, and short-lived tokens.
5. **Cross-Database Profile Photos:** Uploaded JPEG/PNG avatars are verified by magic-byte signature and `ImageIO` decoding, resized to max `200x200` compressed JPEG (`<= 38 KB`), and persisted directly in the database (`VARBINARY(40000)` / `BYTEA`), avoiding Render's ephemeral container filesystem.
6. **Production Email over HTTPS:** On Render's free tier, outbound SMTP ports (25/465/587) are blocked. PennyPilot abstracts email delivery behind `EmailDeliveryProvider`, using Brevo's HTTPS v3 API in production (`EMAIL_PROVIDER=brevo`) and optional Spring Mail SMTP locally (`EMAIL_PROVIDER=smtp` or `none`).
7. **Spreadsheet Formula Injection Protection:** `ExcelFormulaSanitizer` prefixes untrusted strings starting with `=`, `+`, `-`, `@`, `\t`, or `\r` with `'` before writing XLSX cells with Apache POI.
