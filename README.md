# Dried Dust API

Spring Boot 3 / Java 21 API using PostgreSQL. This folder is an independent Git repository root for deploying the API to Render.

## Local development

Requirements: Java 21, Maven, Node.js, and a running PostgreSQL database. The default local URL is `jdbc:postgresql://localhost:5433/drieddust_local`; credentials and admin/JWT settings must be supplied through the process environment.

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5433/drieddust_local"
$env:DATABASE_USERNAME = "<your local PostgreSQL username>"
$env:DATABASE_PASSWORD = "<your local PostgreSQL password>"
$env:JWT_SECRET = (node -e "console.log(require('crypto').randomBytes(48).toString('base64'))")
$env:ADMIN_EMAIL = "admin@drieddust.in"
$env:ADMIN_PASSWORD = "<choose a local admin password>"
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. PostgreSQL schema initialization and sample powder data are supplied by the Spring SQL scripts. Set `MSG91_AUTHKEY` in the process environment to enable server-side OTP token verification; do not put it in the Angular app or commit it. The API intentionally has no built-in admin password or JWT signing key.

## Deploy to Render with Neon

1. Create a PostgreSQL database in Neon. Use its JDBC connection URL with SSL enabled (`sslmode=require`) as `DATABASE_URL`, and set the matching `DATABASE_USERNAME` and `DATABASE_PASSWORD`. Keep the credentials in Render, not in this repository.
2. Create a Render Web Service from the `dried-dust-api` repository, or deploy the included `render.yaml` as a Blueprint. The Dockerfile builds and runs the Spring Boot application. Render injects `PORT`; the `render` Spring profile uses it.
3. Set the required service variables:
   - `SPRING_PROFILES_ACTIVE=render`
   - `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`
   - `CORS_ORIGIN` and `FRONTEND_URL` to the exact Vercel production origin, without a trailing slash
   - `JWT_SECRET` to a new random secret (at least 32 bytes)
   - `ADMIN_EMAIL` and a strong `ADMIN_PASSWORD`
   - `MSG91_AUTHKEY` for server-side MSG91 verification
4. Deploy and confirm the Render health check at `/api/products`. Set the Vercel `API_BASE_URL` to the Render service URL ending in `/api`.

Generate a JWT secret locally with Node.js:

```powershell
node -e "console.log(require('crypto').randomBytes(48).toString('base64'))"
```

Email verification links, password resets, and order notifications use SMTP. MSG91 OTP sign-in is a separate flow and does not depend on SMTP. For Gmail, set `MAIL_ENABLED=true`, `SMTP_HOST=smtp.gmail.com`, and `SMTP_PORT=587`; use the sending account as `SMTP_USERNAME` and a Google App Password as `SMTP_PASSWORD`. Keep the account password/app password only in Render environment settings. Never commit production credentials or a populated `.env` file.

Uploaded product images are written to Render's ephemeral filesystem under `/tmp/dried-dust-uploads`. They can disappear on restart or redeploy; use durable object storage if uploaded images need to persist.

The Blueprint selects Render's free web-service plan. Free services can spin down when idle, so the first request after inactivity may take longer.
