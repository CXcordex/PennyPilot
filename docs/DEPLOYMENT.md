# PennyPilot Deployment Guide (Local Docker & Free Cloud Stack)

This guide covers running PennyPilot locally with Docker Compose and deploying it 100% free using **Neon** (PostgreSQL), **Brevo** (Transactional Email API), **Render** (Backend Docker Web Service), and **Netlify** (Frontend SPA).

---

## 1. Local Docker Compose Setup

### Prerequisites
- Docker Desktop installed and running

### Start All Services
```powershell
copy .env.example .env
docker compose up --build -d
```

Services started:
- Frontend (Nginx + React): `http://localhost:3000`
- Backend API (Spring Boot): `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- MySQL 8 Database: `localhost:3306` (persisted in Docker volume `pennypilot_mysql_data`)

### Stop Without Deleting Database Data
```powershell
docker compose stop
```
Restart later without losing data:
```powershell
docker compose start
```
Only use `docker compose down -v` if you intentionally want to wipe the local MySQL volume.

---

## 2. Step-by-Step Free Cloud Deployment

### Step 1: Create Neon PostgreSQL Database (Free Tier)
1. Sign up at [neon.tech](https://neon.tech) and create a new project named `pennypilot`.
2. Select PostgreSQL 16 (free tier) and choose the region closest to your Render service (e.g., Singapore / US East).
3. Copy your connection details from the Neon Dashboard (`Host`, `Database name` e.g. `neondb`, `Role/User`, `Password`).
4. Construct your JDBC URL with SSL enabled:
   ```text
   jdbc:postgresql://<your-neon-host>:5432/<your-db-name>?sslmode=require
   ```
5. PennyPilot's `prod` profile automatically configures a small Hikari pool (`maximum-pool-size: 5`, `minimum-idle: 1`) and runs Flyway migrations from `db/migration/postgresql` on startup.

### Step 2: Configure Brevo Transactional Email (Free Tier)
1. Create a free account at [brevo.com](https://www.brevo.com).
2. Go to **Senders, Domains & Dedicated IPs -> Senders** and verify the sender email address you will use (e.g., your Gmail or domain email).
3. Go to **SMTP & API -> API Keys** and generate a new **API Key** (`xkeysib-...`).
4. PennyPilot sends transactional emails over HTTPS (`https://api.brevo.com/v3/smtp/email`), avoiding Render's blocked outbound SMTP ports.

### Step 3: Deploy Backend to Render (Free Docker Web Service)
1. Push your repository to GitHub (`CXcordex/PennyPilot`).
2. In [render.com](https://render.com), click **New -> Blueprint** (or **New -> Web Service**) and connect your `PennyPilot` GitHub repository.
3. Render automatically reads `render.yaml` (`pennypilot-api`, `runtime: docker`, `plan: free`, `rootDir: backend`, `healthCheckPath: /actuator/health`).
4. Set the required secret environment variables in Render:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_URL=jdbc:postgresql://<neon-host>:5432/<db>?sslmode=require`
   - `DB_USERNAME=<neon-user>`
   - `DB_PASSWORD=<neon-password>`
   - `JWT_SECRET=<generate-at-least-32-random-chars>`
   - `JWT_EXPIRATION_MS=86400000`
   - `FRONTEND_URL=https://<your-netlify-site>.netlify.app`
   - `EMAIL_PROVIDER=brevo`
   - `BREVO_API_KEY=<your-brevo-api-key>`
   - `BREVO_SENDER_EMAIL=<your-verified-brevo-sender>`
   - `BREVO_SENDER_NAME=PennyPilot`
5. Deploy and verify `https://<your-render-service>.onrender.com/actuator/health` returns `{"status":"UP"}`.

### Step 4: Deploy Frontend to Netlify (Free Plan)
1. Log in to [app.netlify.com](https://app.netlify.com) and click **Add new site -> Import an existing project**.
2. Connect your GitHub `PennyPilot` repository. Netlify automatically reads `netlify.toml` (`base = "frontend"`, `command = "npm run build"`, `publish = "dist"`, SPA redirect `/* -> /index.html`).
3. Under **Site configuration -> Environment variables**, add:
   - `VITE_API_BASE_URL=https://<your-render-service>.onrender.com/api/v1`
4. Trigger a deploy. Once live, update `FRONTEND_URL` on Render to match your exact `https://<site>.netlify.app` URL so CORS and verification links match!
