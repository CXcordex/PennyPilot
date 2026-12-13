<p align="center">
  <img src="frontend/public/logo.svg" alt="PennyPilot Logo" width="240" />
</p>

<h1 align="center">PennyPilot</h1>
<p align="center"><strong>Navigate your finances with confidence.</strong></p>

PennyPilot is a full-stack personal finance management web application built with **Java 21 + Spring Boot 3.5** on the backend, **React 19 + Vite + Tailwind CSS + Recharts** on the frontend, **MySQL 8** for local development, and **PostgreSQL (Neon)** + **Brevo HTTPS Email API** + **Render** + **Netlify** for zero-cost cloud deployment.

---

## Key Features

- **Secure Authentication & Session Handling:** Registration with password strength enforcement, BCrypt hashing, short-lived JWT Bearer tokens, login/signup rate limiting, and email verification.
- **Personalized Financial Dashboard:** Live Available Balance (`Total Income - Total Expenditure`), summary cards, financial overview doughnut chart, monthly income vs. expenditure bar chart, 30-day income & expense trend lines, category breakdowns, and recent activity feeds.
- **Income & Expense Management:** Full CRUD (create, view details, edit, delete with confirmation dialog), category assignment with strict type validation (`INCOME` vs `EXPENSE`), search, filtering, sorting, and live analytics.
- **Custom Emoji Categories:** Auto-seeded 16 default categories on registration, custom category creation/editing with `emoji-picker-react`, duplicate prevention, and safe category deletion with transaction reassignment.
- **Advanced Transaction Filtering:** Unified ledger search across Income, Expenses, or All transactions with date range, category, keyword, min/max amount bounds, sorting, and pagination.
- **Excel Report Export (XLSX):** Real Apache POI workbooks for Income, Expense, and Combined reports with INR currency formatting, summary totals, auto-sized columns, and formula-injection sanitization.
- **Email Report Delivery:** Provider-abstracted email service supporting Brevo HTTPS API (`EMAIL_PROVIDER=brevo`) in production and optional SMTP (`EMAIL_PROVIDER=smtp`) locally, restricted strictly to the authenticated user's verified email address with per-user rate limiting.
- **User Profile Management:** Full name update, password change, and cross-database compressed JPEG profile avatar storage (magic-byte validated, resized to 200x200).
- **Strict User Data Isolation:** Every endpoint derives user identity exclusively from the authenticated `SecurityContext`.

---

## Technology Stack

### Backend
- Java 21 LTS, Spring Boot 3.5.14
- Spring Web, Spring Security, Spring Data JPA, Hibernate ORM, Jakarta Bean Validation
- JWT (`jjwt` 0.12.6), BCrypt
- Flyway Migrations (`mysql` and `postgresql` migration paths)
- MySQL Connector/J, PostgreSQL JDBC Driver, H2 (test scope)
- Apache POI (`poi-ooxml` 5.3.0)
- Spring Mail & Spring `RestClient` (Brevo HTTPS v3 API)
- Spring Boot Actuator, SpringDoc OpenAPI (`2.8.6`)
- JUnit 5, Mockito, Spring Boot Test

### Frontend
- React 19, Vite 6, JavaScript
- Tailwind CSS v4, React Router DOM v7
- Axios (centralized client with JWT & 401 interceptors)
- Recharts, Lucide React, React Hot Toast, Emoji Picker React
- ESLint, Vitest, React Testing Library

---

## Architecture

```mermaid
flowchart LR
    Browser["Browser (Desktop / Tablet / Mobile)"] -->|HTTPS| Frontend["React + Vite SPA (Netlify / Nginx)"]
    Frontend -->|REST JSON + Bearer JWT| Backend["Spring Boot 3.5 REST API (Render / Docker)"]
    Backend -->|JPA + Flyway| DB["MySQL 8 (Local) / Neon PostgreSQL (Prod)"]
    Backend -->|HTTPS API| Brevo["Brevo Transactional Email API"]
    Backend -->|Optional Local SMTP| Mail["SMTP Server"]
```

For full details, see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Database Schema (ER Diagram)

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ INCOMES : records
    USERS ||--o{ EXPENSES : records
    CATEGORIES ||--o{ INCOMES : classifies
    CATEGORIES ||--o{ EXPENSES : classifies
```

For full column definitions, indexes, and Flyway details, see [docs/DATABASE.md](docs/DATABASE.md).

---

## Project Structure

```text
PennyPilot/
├── backend/
│   ├── .mvn/
│   ├── src/main/java/com/cxcordex/pennypilot/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/{request,response}/
│   │   ├── entity/
│   │   ├── enums/
│   │   ├── exception/
│   │   ├── mapper/
│   │   ├── repository/
│   │   ├── security/
│   │   ├── service/
│   │   └── util/
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-local.yml
│   │   ├── application-prod.yml
│   │   └── db/migration/{mysql,postgresql}/
│   ├── src/test/
│   ├── Dockerfile
│   ├── mvnw / mvnw.cmd
│   └── pom.xml
├── frontend/
│   ├── public/{favicon.svg,logo.svg}
│   ├── src/{components,context,hooks,pages,routes,services,utils,constants}/
│   ├── tests/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── package.json
├── .github/workflows/ci.yml
├── docs/{ARCHITECTURE,API,DATABASE,DEPLOYMENT,TESTING,TROUBLESHOOTING}.md
├── docker-compose.yml
├── render.yaml
├── netlify.toml
├── .env.example
└── THIRD_PARTY_NOTICES.md
```

---

## Quick Start (Local Development)

### Option A: Docker Compose (Recommended)
1. Copy `.env.example` to `.env` and adjust passwords/secrets if desired:
   ```powershell
   copy .env.example .env
   ```
2. Build and start MySQL 8, Spring Boot backend, and React/Nginx frontend:
   ```powershell
   docker compose up --build -d
   ```
3. Access PennyPilot:
   - Web App: `http://localhost:3000`
   - Backend API: `http://localhost:8080/api/v1`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - Health Check: `http://localhost:8080/actuator/health`
4. Stop without deleting your local database volume:
   ```powershell
   docker compose stop
   ```

### Option B: Manual Local Setup (Windows PowerShell)
Prerequisites: **Java 21+**, **Node.js 20+**, **MySQL 8**.

1. Create local MySQL database:
   ```sql
   CREATE DATABASE pennypilot;
   ```
2. Run backend (`local` profile):
   ```powershell
   cd backend
   $env:DB_URL="jdbc:mysql://localhost:3306/pennypilot?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   $env:JWT_SECRET="replace-with-a-strong-32-char-random-secret"
   .\mvnw.cmd spring-boot:run
   ```
3. Run frontend:
   ```powershell
   cd frontend
   copy .env.example .env
   npm ci
   npm run dev
   ```
   Open `http://localhost:5173`.

---

## Testing

Backend integration tests (JUnit 5 + MockMvc + Flyway + H2 MySQL mode):
```powershell
cd backend
.\mvnw.cmd clean verify
```

Frontend lint, unit/component tests, and production build:
```powershell
cd frontend
npm ci
npm run lint
npm run test
npm run build
```

See [docs/TESTING.md](docs/TESTING.md) for detailed test coverage and smoke test steps.

---

## Free Cloud Deployment

PennyPilot is pre-configured for zero-cost cloud hosting via `render.yaml` and `netlify.toml`:
- **Database:** Neon Free PostgreSQL (`prod` Spring profile + Flyway `postgresql` migrations)
- **Backend:** Render Free Docker Web Service (`pennypilot-api`)
- **Frontend:** Netlify Free Plan (`frontend/dist` with SPA fallback)
- **Email:** Brevo Free Transactional Email API over HTTPS

Follow the beginner-friendly step-by-step guide in [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

---

## Documentation Index

- [Architecture & Security Tradeoffs](docs/ARCHITECTURE.md)
- [REST API Reference](docs/API.md)
- [Database Schema & Migrations](docs/DATABASE.md)
- [Deployment Guide (Docker & Free Cloud)](docs/DEPLOYMENT.md)
- [Testing Guide](docs/TESTING.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)

---

## Attribution & License

- Functional inspiration reference: [`priyanshukrr/moneymanager`](https://github.com/priyanshukrr/moneymanager). Because the reference repository did not publish an open-source license file, PennyPilot was independently implemented from scratch with no copied source code. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- Built by **CXcordex**.
