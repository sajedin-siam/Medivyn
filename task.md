# Tasks

## Not built yet

Also listed at the top of the README.

- **Payments:** card and bKash mark a bill paid instantly, as a sandbox; there's no real SSLCommerz or bKash checkout yet. Cash still waits for staff to mark it paid.
- **AI:** Google Gemini is connected but off by default (`AI_MODE=mock` gives sample answers). Set `AI_MODE=gemini` and `GEMINI_API_KEY` to turn it on. Crisis messages always get the safety reply, whatever the AI service. Personal details are not yet stripped before data goes to Google.
- **Blood donor matching:** donors are matched by blood-group compatibility only, not by distance, because a request only names the hospital, not its location.
- **Infrastructure:** no Kafka, Temporal, Redis, S3 storage, SMS/email/push notifications or HL7 FHIR. Uploaded reports are encrypted and stored on local disk instead of S3, and notifications appear only in the app's bell.

## Before you deploy

- **Google sign-in** won't work until you set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`; the README explains the Google setup.
- **Secrets:** the database password, the API's Keycloak secret and the report encryption key all have development defaults. Set real values outside your machine.
- **Login security:** the email and password form sends the password straight from your page to Keycloak, which bypasses any two-factor login you add in Keycloak later.
- **Spring Boot version:** I used 4.2 instead of the 3.x in the old README badge, and updated the badge.
- **Database tables** are created automatically on startup, with no migration scripts.

## To run it

1. `docker compose up -d` starts PostgreSQL and Keycloak (port 8180).
2. `cd backend && ./mvnw spring-boot:run` starts the API on port 8080.
3. In `frontend/.env`, set `VITE_API_MODE=live`, then `npm run dev`.
