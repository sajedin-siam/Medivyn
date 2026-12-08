<p align="center">
  <img src="assets/banners/mediconnect/clinical-minimal-animated-1280x400.svg" alt="MediConnect EHMS: AI-assisted e-healthcare management system" width="100%">
</p>

**AI-Assisted E-Healthcare Management System with Referral Coordination, Blood Donor Finder and Mental Wellbeing Support**

<p align="center">
  <img src="https://img.shields.io/badge/status-in%20development-F2B705?style=for-the-badge" alt="Status: in development">
  <img src="https://img.shields.io/badge/license-academic-0F6E56?style=for-the-badge" alt="License: academic">
  <img src="https://img.shields.io/badge/AI-assistive%20only-534AB7?style=for-the-badge" alt="AI: assistive only">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17+">
  <img src="https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot 4.2">
  <img src="https://img.shields.io/badge/Spring%20Security-OAuth2-6DB33F?style=flat-square&logo=springsecurity&logoColor=white" alt="Spring Security OAuth2">
  <img src="https://img.shields.io/badge/Maven-3.9%2B-C71A36?style=flat-square&logo=apachemaven&logoColor=white" alt="Maven 3.9+">
  <img src="https://img.shields.io/badge/PostgreSQL-16%20%2B%20PostGIS-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL 16 with PostGIS">
  <img src="https://img.shields.io/badge/Redis-cache-DC382D?style=flat-square&logo=redis&logoColor=white" alt="Redis">
  <img src="https://img.shields.io/badge/Apache%20Kafka-events-231F20?style=flat-square&logo=apachekafka&logoColor=white" alt="Apache Kafka">
  <img src="https://img.shields.io/badge/Temporal-workflows-000000?style=flat-square&logo=temporal&logoColor=white" alt="Temporal">
  <img src="https://img.shields.io/badge/Keycloak-identity%20%2B%20MFA-4D4D4D?style=flat-square&logo=keycloak&logoColor=white" alt="Keycloak">
  <img src="https://img.shields.io/badge/Docker-compose-2496ED?style=flat-square&logo=docker&logoColor=white" alt="Docker Compose">
  <img src="https://img.shields.io/badge/HL7-FHIR-E8412A?style=flat-square" alt="HL7 FHIR">
  <img src="https://img.shields.io/badge/React-19-61DAFB?style=flat-square&logo=react&logoColor=black" alt="React 19">
  <img src="https://img.shields.io/badge/TypeScript-7-3178C6?style=flat-square&logo=typescript&logoColor=white" alt="TypeScript 7">
  <img src="https://img.shields.io/badge/Vite-8-646CFF?style=flat-square&logo=vite&logoColor=white" alt="Vite 8">
  <img src="https://img.shields.io/badge/Tailwind%20CSS-4-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white" alt="Tailwind CSS 4">
  <img src="https://img.shields.io/badge/JUnit-5-25A162?style=flat-square&logo=junit5&logoColor=white" alt="JUnit 5">
</p>

MediConnect is a web and mobile platform that manages the daily work of a hospital or clinic online. Patients book appointments, doctors record diagnoses and prescriptions, and hospital admins manage doctors, bills and reports. Beyond the core hospital workflow, the system:

- **coordinates referrals between hospitals** and automatically transfers the patient's medical reports when a referral is accepted,
- **finds nearby blood donors quickly** while keeping every donor's location private, and
- **supports mental wellbeing** with a private journal, mood trends and an AI chatbot.

> **Current state of this repository:** it holds the **web frontend** (React, in `frontend/`), a static landing page and the **Spring Boot backend** (a modular monolith in `backend/`), with Docker Compose for PostgreSQL and Keycloak. The frontend also runs on its own in **mock mode**, where an in-browser fake API with the same demo data stands in for the backend. Not built yet: Kafka, Temporal, Redis, real SSLCommerz/bKash checkout, push notifications and HL7 FHIR exchange. Reports go to local disk or an S3-compatible bucket, notifications can also go by email and SMS, and donors are matched by distance from the hospital. Payments run as an instant sandbox behind their interface. The AI features use Google Gemini when a key is set, and sample answers otherwise. The SRS document is not committed yet.

---

## Table of Contents

- [Features](#features)
- [User Roles](#user-roles)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Configuration](#configuration)
- [Running Tests](#running-tests)
- [OOP Design Highlights](#oop-design-highlights)
- [Security and Privacy](#security-and-privacy)
- [Documentation](#documentation)
- [Screenshots](#screenshots)
- [Contributing](#contributing)
- [Author](#author)
- [License](#license)

---

## Features

### Accounts and access
- Registration for patients, donors, doctors and hospitals
- Doctor accounts stay **Pending** until a hospital admin approves them
- Role-based login and role-based menus; access is checked on the server for every request

### Appointments and clinical records
- Search doctors by name, specialty or department
- Book in-person appointments or online sessions (meeting link attached to the appointment); only the doctor's free, future time slots can be booked, and a slot cannot be booked twice
- Doctors record diagnoses and prescriptions, which are stored in the patient's medical history
- Medical history is visible only to the patient and the treating doctor

### Billing and payments
- Hospital admins create bills for appointments
- Patients view and pay bills (cash, card through SSLCommerz, mobile payment through bKash)
- Card and bKash bills are marked paid only when the payment gateway confirms; cash bills stay unpaid until staff mark them paid at the counter
- New payment methods plug in through a common `PaymentMethod` interface

### Medical reports
- Upload digital copies (PDF, JPG, PNG) of physical reports
- AI-generated short summary of the key findings, shown with the report
- Reports are still stored and shown when the AI summary is unavailable
- Automatic transfer of reports to the receiving hospital (over HL7 FHIR) when a referral is accepted, or manual sending by the patient at any time

### Hospital referral coordination
- Hospitals maintain their services, capacity status (**Available / Limited / Unconfirmed**) and whether they accept referrals
- Doctors search hospitals by location and required service and send referral requests
- Referral tracking: **Pending, Accepted, Declined, More Information Needed**
- Alternative hospitals suggested (by service, capacity and distance) when a referral is not accepted

### Blood donor finder
- Patients and hospital admins post blood requests (blood group, units, location)
- Matching by availability, blood group compatibility, distance and recovery period
- Ranked donors are notified by push, SMS and email; automatic reminders (configurable count and window) stop when a donor accepts
- **Donor locations are never shown to any user**
- Donors set themselves Active or Inactive; they become Inactive automatically after a confirmed donation until the recovery period ends

### Mental wellbeing support
- Private daily journal with a 1 to 5 mood scale
- Patients choose which entries to share with which doctor
- Mood trend chart of the shared entries for the doctor
- AI chatbot for talking about feelings, common questions and general health tips, which encourages contacting a doctor or helpline when it detects signs of serious distress
- Online sessions with mental health doctors

### Administration and audit
- Manage doctors and departments (a doctor with booked appointments cannot be removed until those are moved or cancelled)
- Summary dashboard for appointments, billing, referrals and blood requests, computed from live data
- Insert-only audit history of who changed what and when

### Accessibility and usability
Built for people who may be unwell, older, anxious or on a phone:

- **Atkinson Hyperlegible Next**, a typeface drawn for low-vision readers, with Anek Bangla for Bangla; no text smaller than 14px for body content
- Every status (Booked, Paid, Pending, Declined and so on) shows an **icon and a word**, never colour alone
- Required fields are marked, errors appear next to the field with an icon, and buttons are at least 44px tall on touch screens
- Full keyboard use with visible focus; dialogs use the native `<dialog>`; motion is turned off for users who ask for reduced motion
- Patients and donors always see an **"Emergency? Call 999"** link in the menu
- Dates near today read "Today, 15:00" or "Tomorrow, 12:00"; dashboard figures link to the page where you act on them
- Menus are grouped (Care, Records and bills, Wellbeing, Administration), and lists stack cleanly on phones
- Confirmation steps use the app's own dialog instead of the browser's pop-up

### AI assistance (assistive only)
AI is used for exactly four functions: **report summaries, donor ranking, mood trend analysis and the chatbot**. It never makes a diagnosis or a medical decision, and the system keeps working when the AI service is unavailable.

---

## User Roles

| Role | Main actions |
|------|--------------|
| **Patient** | Book appointments and online sessions, view medical history and bills, pay bills, upload and send reports, post blood requests, write a journal, chat with the chatbot |
| **Donor** | Receive and answer blood requests, set Active or Inactive status |
| **Doctor** | View appointments, record diagnoses and prescriptions, view reports, send referrals, view shared journal entries, conduct online sessions |
| **Hospital Admin** | Approve doctors, manage doctors and departments, create bills, maintain services and capacity, respond to referrals, post blood requests, confirm donations, view reports and audit history |

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 17+ |
| Backend | Spring Boot, Spring Web (REST) |
| Persistence | Spring Data JPA, Hibernate |
| Identity and security | Keycloak (OIDC, MFA), Spring Security OAuth2 resource server |
| Edge | CDN, WAF, API gateway (TLS, rate limits, token checks) |
| Validation | Jakarta Bean Validation |
| Messaging | Apache Kafka (transactional outbox, retries, dead-letter queue) |
| Workflows | Temporal (blood alerts, referrals, timers) |
| Notifications | Push, SMS (local aggregator), Spring Mail |
| AI integration | AI gateway service (redaction, OCR) behind the `AiService` interface |
| Payments | SSLCommerz, bKash |
| Interoperability | HL7 FHIR (report exchange with other hospitals) |
| Web frontend | React 19, TypeScript 7, Vite 8, React Router |
| UI components | Tailwind CSS 4 with small in-house accessible components (native `<dialog>`, labelled fields), lucide icons, sonner toasts, Atkinson Hyperlegible Next |
| Frontend data and forms | TanStack Query (server state), React Hook Form + Zod (validation) |
| Frontend features | Recharts (mood trend, reports), oidc-client-ts (Keycloak login), react-i18next (English and Bangla) |
| Frontend testing | Vitest, React Testing Library, oxlint; GitHub Actions CI |
| Mobile app | Patients and donors, push notifications, device location |
| Database | PostgreSQL 16 with PostGIS, read replicas |
| Cache | Redis (cache, live donor location) |
| File storage | S3-compatible object storage (encrypted reports) |
| Audit | Append-only audit store |
| Build and local infra | Maven, Docker Compose (PostgreSQL and Keycloak today) |
| Testing | JUnit 5, Mockito, Spring Boot Test |

---

## Architecture

![MediConnect production architecture](mediconnect_production_architecture.svg)

Web portals and the mobile app reach the system through a CDN, WAF and API gateway, with Keycloak handling identity and MFA. A core **modular monolith** (accounts, appointments, clinical, billing, referrals, wellbeing) runs alongside four extracted services: donor geo matching, notifications, the AI gateway and documents. Kafka carries events, and Temporal runs long-lived workflows such as blood alerts, referrals and timers. Data lives in PostgreSQL with PostGIS, Redis, encrypted object storage and an append-only audit store. External providers are an SMS gateway, payments (SSLCommerz, bKash), an LLM provider and other hospitals over HL7 FHIR.

Inside the core, each layer only calls the layer below it, and controllers never access repositories directly.

---

## Project Structure

```
mediconnect-ehms/
├── .github/workflows/
│   └── frontend.yml             # CI: typecheck, tests, lint and build for the frontend
├── docs/
│   ├── screenshots/             # screenshots used in this README
│   └── SRS_E-Healthcare_Management_System_v1.1.docx   # (not committed yet)
├── frontend/                    # React + TypeScript web portals (Vite)
│   ├── index.html               # static landing page at "/"
│   ├── app.html                 # entry for the React app (every other route)
│   ├── public/assets/           # the landing page's design kit (CSS, scripts, UI fragments)
│   ├── src/
│   │   ├── app/                 # router, providers, query client
│   │   ├── api/                 # API client and TypeScript types mirroring the Java DTOs
│   │   ├── auth/                # Keycloak login, demo login and role-based route guard
│   │   ├── components/          # shared UI components (button, dialog, form, badge, table) and page blocks
│   │   ├── features/            # one folder per module: account, appointments, clinical, billing,
│   │   │                        #   reports, referrals, blood, wellbeing, notifications, admin
│   │   ├── hooks/               # useAction (mutation + toast), useConfirm (confirmation dialog)
│   │   ├── layouts/             # app shell with grouped, role-based navigation
│   │   ├── lib/                 # date, money and mood helpers
│   │   ├── mock/                # in-browser fake API and demo data (also the REST contract and its tests)
│   │   ├── i18n/                # English and Bangla translations
│   │   └── main.tsx
│   ├── .env.example             # VITE_API_MODE=mock | live, Keycloak settings
│   ├── package.json
│   └── vite.config.ts           # dev proxy: /api → http://localhost:8080
├── backend/                     # Spring Boot backend (Java)
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/mediconnect/
│   │   │   │   ├── config/          # security, demo data, test-only reset endpoint
│   │   │   │   ├── common/          # base entity and error responses
│   │   │   │   ├── account/         # users, registration, approval, login
│   │   │   │   ├── appointment/     # appointments and online sessions
│   │   │   │   ├── clinical/        # diagnoses, prescriptions, medical history
│   │   │   │   ├── billing/         # bills, payments, PaymentMethod implementations
│   │   │   │   ├── report/          # medical reports, report transfers
│   │   │   │   ├── referral/        # hospital services, capacity, referrals
│   │   │   │   ├── blood/           # donors, blood requests, matching, reminders
│   │   │   │   ├── wellbeing/       # journal, sharing, chatbot, mood trend
│   │   │   │   ├── admin/           # departments, summary reports
│   │   │   │   ├── notification/    # shared notification service and channels
│   │   │   │   ├── audit/           # shared audit service
│   │   │   │   └── ai/              # AiService interface and implementations
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/java/com/mediconnect/
│   ├── mvnw, .mvn/              # Maven wrapper
│   └── pom.xml
├── keycloak/
│   └── mediconnect-realm.json   # realm, roles, web and API clients, demo users, Google sign-in
├── .gitignore
├── docker-compose.yml           # PostgreSQL and Keycloak for local development
├── mediconnect_production_architecture.svg
└── README.md
```

The backend is Java and Spring Boot; the frontend is a separate React app that talks to it only through the REST API (JSON over HTTPS). Each backend module contains its own `controller`, `service`, `repository`, `entity` and `dto` classes. The `blood` (donor geo matching), `notification`, `ai` and `report` (documents) modules are the ones deployed as separate services in production; they talk to the core through Kafka events and Temporal workflows.

---

## Getting Started

### Prerequisites

- JDK 17 or newer
- Maven 3.9+ (or use the included Maven wrapper `backend/mvnw`)
- Node.js 22 LTS or newer, with npm (for the React frontend; CI uses Node 26)
- Docker and Docker Compose (runs PostgreSQL and Keycloak locally)
- Git

### 1. Clone the repository

```bash
git clone https://github.com/sajedin-siam/Medivyn.git
cd mediconnect-ehms
```

### 2. Set environment variables

Secrets are read from environment variables and are never committed. Every variable has a development default, so you can skip this step locally; set all of them anywhere else.

```bash
export DB_USERNAME=mediconnect
export DB_PASSWORD=change-me
export KEYCLOAK_BACKEND_SECRET=change-me      # the API's Keycloak service-account secret
export REPORTS_ENCRYPTION_KEY=$(openssl rand -base64 32)   # encrypts uploaded reports
export AI_MODE=gemini                          # optional: real AI answers (default "mock")
export GEMINI_API_KEY=your-gemini-api-key      # from https://aistudio.google.com/apikey
export GOOGLE_CLIENT_ID=your-google-client-id          # optional: "Continue with Google"
export GOOGLE_CLIENT_SECRET=your-google-client-secret
```

Instead of exporting them, you can put the backend's variables in `backend/.env` (copy `backend/.env.example`); the API reads that file on start, and git ignores it.

For Google sign-in, create an OAuth client in Google Cloud Console with the redirect URI `http://localhost:8180/realms/mediconnect/broker/google/endpoint`.

On Windows PowerShell use `$env:DB_USERNAME="mediconnect"` and so on.

### 3. Start the infrastructure

```bash
docker compose up -d
```

This starts PostgreSQL on port 5432 and Keycloak on **http://localhost:8180** (admin console login `admin` / `admin`). Keycloak imports `keycloak/mediconnect-realm.json` on first start, including the demo users (every demo password is `demo1234`).

If another PostgreSQL already uses port 5432, start it on another port and point the API at it:

```bash
DB_PORT=5433 docker compose up -d
export DB_URL=jdbc:postgresql://localhost:5433/mediconnect
```

### 4. Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

The REST API runs on **http://localhost:8080/api**. On first start it creates the tables and loads the same demo data as the frontend's mock mode (turn that off with `DEMO_DATA=false`).

### 5. Run the frontend

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Then open **http://localhost:5173** in your browser.

The frontend has two modes, set with `VITE_API_MODE` in `frontend/.env` (copy it from `.env.example`):

- **`mock`** (default): the whole UI runs on built-in sample data with a demo login for each role (patient, doctor, donor, hospital admin). No backend, database or Keycloak is needed, so you can start the frontend on its own (skip steps 3 and 4). Demo data is kept in the browser's local storage; clear site data to start fresh.
- **`live`**: requests go to the Spring Boot API, and users sign in through Keycloak. The Vite dev server forwards `/api` to the backend on port 8080, so no CORS setup is needed during development.

The REST endpoints the backend must provide are listed in `frontend/src/mock/server.ts`.

For production, `npm run build` creates static files in `frontend/dist/`, which are served from the CDN in front of the API gateway. The host must serve `index.html` (the landing page) at `/` and **`app.html` for every other path that is not a file**, so links such as `/patient/bills` open the app directly.

To put the whole system online on one free Oracle Cloud server (Docker, HTTPS, backups), follow **[DEPLOY.md](DEPLOY.md)**.

---

## Configuration

Configurable values live in `backend/src/main/resources/application.properties`, not in the code. The `app.*` keys below are the project's own settings. Values written `${NAME:default}` come from the environment variable `NAME`.

```properties
# The frontend calls /api/... (the Vite dev server proxies it here)
server.servlet.context-path=/api
server.port=8080

# Database
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/mediconnect}
spring.datasource.username=${DB_USERNAME:mediconnect}
spring.datasource.password=${DB_PASSWORD:mediconnect}
# Flyway builds the schema from db/migration; Hibernate only checks that the entities match it
spring.jpa.hibernate.ddl-auto=validate
# a database made earlier by ddl-auto=update already has the V1 tables, so it starts at V1 instead of failing
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=1
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.auto_quote_keyword=true

# Identity (Keycloak): tokens are checked against this issuer
spring.security.oauth2.resourceserver.jwt.issuer-uri=${KEYCLOAK_URL:http://localhost:8180}/realms/mediconnect
# The service account the backend uses to create accounts and grant roles
app.keycloak.url=${KEYCLOAK_URL:http://localhost:8180}
app.keycloak.realm=mediconnect
app.keycloak.client-id=mediconnect-backend
app.keycloak.client-secret=${KEYCLOAK_BACKEND_SECRET:dev-backend-secret}

# Bookable hours, dates and the admin summary use this time zone
app.zone=Asia/Dhaka
# Hospital given to doctors who register themselves
app.default-hospital-name=MediConnect General Hospital
# Load the demo patients, doctors and records into an empty database
app.demo-data=${DEMO_DATA:true}

# File uploads (encrypted on disk)
spring.servlet.multipart.max-file-size=10MB
spring.servlet.multipart.max-request-size=10MB
app.reports.storage-dir=${REPORTS_DIR:./data/reports}
app.reports.allowed-types=application/pdf,image/jpeg,image/png
# 32 random bytes, base64. The default is for local development only: set REPORTS_ENCRYPTION_KEY everywhere else.
app.reports.encryption-key=${REPORTS_ENCRYPTION_KEY:ZGV2LW9ubHktcmVwb3J0LWtleS0zMi1ieXRlcyEhISE=}

# AI service: "mock" returns sample answers (no key needed), "gemini" calls Google Gemini
app.ai.mode=${AI_MODE:mock}
app.ai.gemini.api-key=${GEMINI_API_KEY:}
# "gemini-flash-lite-latest" always points at Google's current Flash-Lite model (fast and cheap); pin a version for stable output
app.ai.gemini.model=${GEMINI_MODEL:gemini-flash-lite-latest}
app.ai.gemini.url=https://generativelanguage.googleapis.com/v1beta
app.ai.timeout-seconds=20

# Blood donor finder
app.blood.reminder.max-count=4
app.blood.reminder.window-minutes=20
app.blood.recovery-period-days=90
```

> **AI mode:** keep `AI_MODE=mock` for development and demos so the app never depends on an external API or sends patient data out. With `AI_MODE=gemini`, chat messages are sent to Google. Report summaries are off by default. Enable `REPORTS_EXTERNAL_SUMMARIES=true` only when sending original report files to Gemini is approved for the deployment.

> **Recovery period:** the value above is a placeholder. Set it according to hospital policy.

---

## Running Tests

```bash
cd backend
./mvnw test
```

The tests run on an in-memory H2 database with Keycloak mocked, so they need neither Docker nor a network. They cover:

- blood group compatibility, donor eligibility and the recovery period
- reminder spacing and limits, and stopping reminders on acceptance
- preventing double booking of a doctor, and booking only offered times
- bill status after cash, card and mobile payment
- role-based access and ownership of bills, reports, appointments, records and journal entries
- registration through Keycloak, doctor approval, and the first visit of a Google sign-in

Frontend checks (the same ones CI runs on every pull request):

```bash
cd frontend
npm test            # Vitest: components, forms, role-based routes, date helpers and the API business rules
npm run typecheck
npm run lint
npm run build
```

The API business-rule tests in `src/mock/server.test.ts` (ownership checks, no double booking, one answer per donor, cash bills, booking rules) run against the mock by default. To check the real backend against the same rules, start it with the `test` profile, which adds `POST /api/test/reset` to reload the demo data:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=test
```

Then get an access token for each demo user from Keycloak (password grant on the `mediconnect-web` client, password `demo1234`) and run:

```bash
API_URL=http://localhost:8080/api API_TOKENS='{"p1":"<token>","p2":"<token>","d1":"<token>","n1":"<token>","a1":"<token>"}' npx vitest run src/mock/server.test.ts
```

The `d9` test needs a second doctor account that only exists in that test, so it fails against the real backend unless you add a `d9` user to Keycloak; the Java suite covers the same rule.

---

## OOP Design Highlights

| Concept | Where it is used |
|---------|------------------|
| **Abstraction and inheritance** | Abstract `User` → `Patient`, `Doctor`, `Donor`, `HospitalAdmin`; `Appointment` → `OnlineSession` |
| **Interfaces (Strategy pattern)** | `PaymentMethod` (Cash, Card, Mobile), `MatchingStrategy` (donor matching), `AiService` (AI provider), `NotificationChannel` (in-app, push, SMS, email) |
| **Encapsulation** | Donor latitude and longitude are private and used only for matching |
| **Composition** | `Bill` → `Payment`, `MedicalRecord` → `Prescription`, `BloodRequest` → `DonorResponse` |
| **Aggregation** | `Hospital` → `Department`, `Doctor`, `HospitalAdmin` |
| **Open/closed principle** | New payment methods, matching rules, AI providers and notification channels are added without changing existing code |

---

## Security and Privacy

- Login, passwords and MFA handled by Keycloak; the application never stores passwords
- Role-based access control enforced on the server for every request, using Keycloak tokens checked at the API gateway and in each service
- TLS at the edge, with a WAF and rate limits in front of the API gateway
- API responses use DTOs, so **donor locations, private journal entries and other users' reports are never returned**
- Live donor locations are kept only in Redis for matching and are never exposed through any API
- Medical reports are encrypted in object storage and accessible only to the patient, the treating doctor and the receiving hospital
- Audit history is written to an append-only audit store
- Access tokens are short-lived and sessions expire after inactivity
- Input validation and parameterized queries against injection
- The AI gateway redacts personal data before anything reaches the LLM provider, which is used under no-training terms

---

## Documentation

The full **Software Requirements Specification (v1.1)** is in [`docs/`](docs/). It contains the functional and non-functional requirements, use case, activity and sequence diagrams, the class diagram, the ER design, the system architecture and the design assumptions.

---

## Screenshots

Taken in mock mode with the built-in demo data (all names are fictional).

**Patient dashboard** — key figures link to where you act on them; the emergency line stays in the menu.

![Patient dashboard](docs/screenshots/patient-dashboard.png)

**Doctor's appointments** — today and upcoming visits with history, referral and diagnosis actions.

![Doctor appointments](docs/screenshots/doctor-appointments.png)

**Hospital overview** — appointments, revenue, open blood requests and referral status for the admin.

![Admin dashboard](docs/screenshots/admin-dashboard.png)

**Mood journal** — private entries on a 1 to 5 scale, shared only with the doctors the patient picks.

![Mood journal](docs/screenshots/patient-journal.png)

**On a phone** — appointment cards stack, with large buttons.

<img src="docs/screenshots/patient-appointments-mobile.png" alt="Patient appointments on a phone" width="320">

---

## Contributing

1. Create a feature branch: `git checkout -b feature/blood-reminders`
2. Commit small, focused changes with clear messages
3. In `backend/` run `./mvnw test`, and in `frontend/` run `npm test`, `npm run typecheck` and `npm run lint` before pushing (CI runs the frontend checks on every pull request)
4. Open a pull request against `main`

---

## Author

**Sajedin Siam**

**Co-author:** Masud Ibn Musa

Daffodil International University

---

## License

Released for academic purposes. Add a license (for example MIT) if you plan to make the code reusable.