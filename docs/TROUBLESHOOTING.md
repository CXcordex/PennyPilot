# PennyPilot Troubleshooting Guide

## 1. Backend fails to start with Flyway or Hibernate schema validation error
- **Cause:** Local MySQL database already has old tables from another project or a mismatched column type.
- **Fix:** Ensure `DB_URL` points to a clean `pennypilot` database (`CREATE DATABASE pennypilot;`). Never point `local` and `prod` profiles at the wrong Flyway location (`db/migration/mysql` vs `db/migration/postgresql`).

## 2. Email reports fail on Render with connection timeout
- **Cause:** Render's free tier blocks outbound SMTP ports (`25`, `465`, `587`).
- **Fix:** Ensure `EMAIL_PROVIDER=brevo` in Render environment variables and configure `BREVO_API_KEY` and a verified `BREVO_SENDER_EMAIL`. Do not use `EMAIL_PROVIDER=smtp` on Render.

## 3. "Email delivery is disabled in this environment (EMAIL_PROVIDER=none)"
- **Cause:** Local development defaults to `EMAIL_PROVIDER=none` so the app runs without email credentials.
- **Fix:** To test emails locally, either configure Gmail App Password (`EMAIL_PROVIDER=smtp`, `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_USERNAME`, `MAIL_PASSWORD`) or Brevo (`EMAIL_PROVIDER=brevo`).

## 4. "Please verify your email address before sending financial reports by email"
- **Cause:** Email report delivery only sends to the authenticated user's verified email address.
- **Fix:** Click **Verify Email** on the **Profile** page or call `POST /api/v1/auth/verify-email` with the verification token sent to your inbox.

## 5. CORS errors between Netlify and Render
- **Cause:** `FRONTEND_URL` on Render does not match your Netlify origin (or has a trailing slash).
- **Fix:** Set `FRONTEND_URL=https://your-site.netlify.app` (no trailing slash) in Render environment variables and redeploy/restart.

## 6. Windows `npm run lint` / `npm run build` fails with `'MANAGEMENT\Desktop\...' is not recognized`
- **Cause:** `cmd.exe` splits paths containing `&` (e.g., `OneDrive - INSTITUTE OF ENGINEERING & MANAGEMENT`) when executing `.cmd` shims in `node_modules/.bin`.
- **Fix:** Run `node ./node_modules/eslint/bin/eslint.js .`, `node ./node_modules/vitest/vitest.mjs run`, and `node ./node_modules/vite/bin/vite.js build` directly, or move the folder to a path without `&`.

## 7. Render cold starts
- **Cause:** Render free web services spin down after 15 minutes of inactivity.
- **Fix:** The first API request after inactivity may take 30–50 seconds while the container wakes up.
