# Tasks

## Done

- **Frontend:** patient, doctor, donor and hospital-admin portals, with a demo (mock) mode that needs no backend.
- **Backend:** Spring Boot 4.2 API in `backend/` with every endpoint the frontend uses, PostgreSQL, and the demo data.
- **Sign-in:** Keycloak with email and password; new accounts are created by the API; doctors need admin approval.
- **AI:** Google Gemini (`gemini-flash-lite-latest`) writes report summaries and wellbeing chat replies, in English or Bangla. Crisis messages always get the fixed safety reply and never reach the AI. When Gemini is busy (503, 429 or 500) the call is retried twice, 1 s then 2 s apart, before the patient sees "the assistant is unavailable".
- **Bangla:** every page is translated; the header button switches language and the choice is saved. Page text uses the English sentence as its key, so a sentence missing from `frontend/src/i18n/bn.json` shows in English. Server-written text (notifications, most error messages, AI replies, demo data) stays English unless its exact sentence is in `bn.json`.
- **Report storage:** reports are encrypted, then stored on local disk or in an S3-compatible bucket (`REPORTS_STORE=s3`).
- **Notifications:** in the app's bell, and also by email and SMS once configured (`EMAIL_ENABLED`, `SMS_ENABLED`; see `backend/.env.example`). Users can give a mobile number when they sign up.
- **Blood donor matching:** compatible donors within 15 km of the hospital (`BLOOD_MAX_DISTANCE_KM`), exact group first, then nearest first. Donors share their location from the donor page; it is never returned by the API.
- **Tests:** 36 backend tests and 31 frontend tests.

## Not built yet

Also listed at the top of the README.

- **Payments:** card and bKash mark a bill paid instantly, as a sandbox; there's no real SSLCommerz or bKash checkout yet. Cash still waits for staff to mark it paid.
- **AI privacy:** chat messages have the patient's name, emails and phone or ID numbers replaced before they go to Google (`ai/Redactor`), but uploaded report files still go as they are, since a PDF or photo needs OCR to redact.
- **Infrastructure:** no Kafka, Temporal, Redis, push notifications or HL7 FHIR.
- **Notifications:** email and SMS are sent straight from the request on a background thread, so a message is lost if sending fails or the app stops first (no outbox or retry). SMS sends a generic JSON request; adapt `SmsChannel.request()` to the gateway you sign up with.
- **Donor distance:** works when the request's hospital is a known hospital with coordinates and the donor shared a location; donors without a location are still alerted, after the nearby ones. Hospitals created outside the demo data have no coordinates yet (there's no admin screen to set them).

## Before you deploy

Step-by-step hosting on a free Oracle Cloud server: [DEPLOY.md](DEPLOY.md). The production setup is in `deploy/`.

- **Google sign-in** won't work until you set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`; the README explains the Google setup.
- **Secrets:** the database password, the API's Keycloak secret and the report encryption key all have development defaults. Set real values outside your machine.
- **Gemini data terms:** check Google's terms before real patient data goes to Gemini (on the free tier Google may use it to improve its products).
- **Login security:** the email and password form sends the password straight from your page to Keycloak, which bypasses any two-factor login you add in Keycloak later.
- **Database changes:** Flyway applies `backend/src/main/resources/db/migration` on startup and Hibernate only validates. When an entity changes, add a new `V<n>__<what>.sql`; never edit an applied one. Tests use H2 with Flyway off, so try a new migration against PostgreSQL before committing.

## To run it

1. From the project root: `DB_PORT=5433 docker compose up -d` starts PostgreSQL (port 5433) and Keycloak (port 8180).
2. `cd backend && ./mvnw spring-boot:run` starts the API on port 8080. It reads `backend/.env` (Gemini key, AI mode, database address).
3. `cd frontend && npm run dev`, then open http://localhost:5173. `frontend/.env` already sets `VITE_API_MODE=live`.

Demo logins: `patient@demo.test`, `doctor@demo.test`, `donor@demo.test`, `admin@demo.test`, password `demo1234`.

To stop: stop the API and frontend (Ctrl+C), then `docker compose down`.
