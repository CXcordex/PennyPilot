# PennyPilot Testing & QA Guide

## Backend Automated Tests (JUnit 5 + Spring Boot Test + MockMvc + Mockito)

The backend test suite executes against an isolated in-memory H2 database configured in MySQL compatibility mode with **Flyway migrations** (`db/migration/mysql`) and **Hibernate schema validation** (`ddl-auto=validate`).

### Suites Included
1. `AuthAndSecurityIntegrationTest`:
   - User registration, default 16 category seeding, duplicate email (`409`), weak password (`400`)
   - Login, invalid password (`401`), unauthenticated access (`401`), expired/malformed JWT (`401`)
   - Email verification token flow
2. `FinanceCrudAndIsolationIntegrationTest`:
   - Category creation, duplicate rejection (`409`), cross-type assignment rejection (`400`), safe deletion with transaction reassignment
   - Income & Expense CRUD (create, read, update, delete)
   - Dashboard arithmetic (`totalBalance = totalIncome - totalExpense`)
   - Advanced transaction filtering, range validation, and pagination
   - Explicit **User Data Isolation** checks verifying User B cannot read, modify, or delete User A's records
3. `ReportAndProfileIntegrationTest`:
   - Apache POI XLSX generation & verification (`=cmd...` formula-injection neutralization)
   - Email report verification gate (`403` when unverified) and mocked email delivery verification
   - Profile photo magic-byte validation, PNG-to-JPEG compression, DB storage/retrieval, removal, profile name update, and password change

### Run Backend Tests
Windows PowerShell:
```powershell
cd backend
.\mvnw.cmd clean verify
```
Linux / macOS / CI:
```bash
cd backend
./mvnw clean verify
```

---

## Frontend Automated Tests (Vitest + React Testing Library + ESLint)

### Suites Included
1. `tests/AuthAndRouting.test.jsx`:
   - Login validation and API error banner rendering
   - Signup password strength validation
   - `ProtectedRoute` redirection for unauthenticated users
2. `tests/FinancePages.test.jsx`:
   - Dashboard rendering with mocked API summary data
   - Income/Expense modal form submission with category selection
   - Transaction filtering empty state and filter dispatch

### Run Frontend Checks
```bash
cd frontend
npm ci
npm run lint
npm run test
npm run build
```

> **Windows Note:** If your local workspace directory path contains an unquoted `&` character (such as a OneDrive organization folder), `cmd.exe`-based `npm run` shims may fail to resolve `.bin/*.cmd`. In that case, invoke the binaries directly via `node ./node_modules/eslint/bin/eslint.js .`, `node ./node_modules/vitest/vitest.mjs run`, and `node ./node_modules/vite/bin/vite.js build`.

---

## End-to-End Docker Smoke Test Checklist

1. Start the stack: `docker compose up --build -d`
2. Open `http://localhost:3000`
3. Register User A (`usera@example.com`), add income & expense entries, verify Dashboard charts & totals, download XLSX report.
4. Register User B (`userb@example.com`), confirm User B sees `₹0.00` balance and cannot access any of User A's records.
5. Run `docker compose stop && docker compose start` and confirm all User A & User B records persist across container restarts.
