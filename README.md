# Healthcare Revenue Cycle Management & Intelligent Claims Processing System

A production-structured **Java 17 + Spring Boot 3.3.5 + MySQL** backend for end-to-end healthcare Revenue Cycle Management (RCM), integrated via REST API with an external **Python FastAPI AI Healthcare Claims Denial Analyzer**.

---

## Problem Statement
Healthcare providers lose significant revenue to billing errors, double-booked appointments, duplicate payments, and preventable insurance claim denials. This system centralizes the core operational workflow—patient registration, appointments, insurance policies, invoicing, claims tracking, payments, and analytics—in a strongly typed Spring Boot backend while delegating AI-driven denial root-cause analysis and appeal-letter generation to a dedicated Python FastAPI microservice.

---

## Key Features
- **Authentication & RBAC:** JWT Bearer authentication, BCrypt password hashing, audit logging, and 4 roles (`ADMIN`, `DOCTOR`, `BILLING_STAFF`, `INSURANCE_STAFF`).
- **Patient & Doctor Management:** Auto-generated codes (`PAT-*`, `DOC-*`), search, pagination, specialization filtering, and validation.
- **Appointment Scheduling:** Future-date validation, double-booking conflict prevention (`409 Conflict`), status tracking, and cancellation.
- **Insurance Management:** Insurance providers, patient policy linking, coverage/deductible validation, and active date range checks.
- **Billing & Invoices:** Multi-item invoices with automatic line/invoice total calculation and `PENDING`, `PARTIALLY_PAID`, `PAID`, and `OVERDUE` tracking.
- **Claims Lifecycle:** Unique claim IDs (`CLM-*`), policy/invoice ownership validation, status lifecycle (`SUBMITTED → UNDER_REVIEW → APPROVED / DENIED → PAID`), and timestamped status history.
- **Python AI Integration:** Connects via `RestClient` to `POST /analyze-denial` and `GET /health` on [healthcare-claims-denial-analyzer](https://github.com/rakesh-45-mi/healthcare-claims-denial-analyzer) with configurable URL, timeouts, saved analysis history, and graceful fallback when the Python service is offline.
- **Payments & Receipts:** Idempotency-key duplicate payment protection (`409 Conflict`), overpayment guard, automatic invoice/claim status updates, and receipt generation (`RCP-*`).
- **Reports & Analytics:** Real-time KPI summary (patients, claims, approval percentage, billing, collections) and monthly financial rollups.
- **Interactive API Docs:** OpenAPI 3 / Swagger UI with Bearer JWT authorization.

---

## Architecture

```mermaid
flowchart LR
    Client["Swagger UI / Postman / React Frontend"] -->|HTTPS + JWT| API["Spring Boot 3.3.5 REST API (Java 17)"]
    subgraph JavaBackend["Java RCM Backend (Clean Layered Architecture)"]
        API --> Sec["Spring Security + JWT Filter + RBAC"]
        Sec --> Ctrl["Controllers (DTO Validation)"]
        Ctrl --> Svc["Business Services + AuditService"]
        Svc --> Repo["Spring Data JPA Repositories"]
    end
    Repo --> DB[("MySQL 8 / TiDB Cloud (Flyway Migrations)")]
    Svc -->|HTTP POST /analyze-denial| PyAPI["Python FastAPI Claims Denial Analyzer"]
    PyAPI --> RAG["Policy PDF RAG + LLM Appeal Engine"]
```

---

## Technology Stack
| Layer | Technology |
| --- | --- |
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Hibernate, Spring Security, Bean Validation, Actuator |
| Auth | JJWT 0.12.6 (HMAC-SHA256 Bearer JWT), BCrypt |
| Database | MySQL 8+, MySQL Connector/J, Flyway (`V1__init_schema.sql`, `V2__seed_roles.sql`) |
| AI Integration | Spring `RestClient` → Python FastAPI (`POST /analyze-denial`, `GET /health`) |
| Docs & Testing | SpringDoc OpenAPI / Swagger UI 2.6.0, JUnit 5, Mockito, MockMvc, MockRestServiceServer, H2 (test profile) |
| DevOps | Maven, Multi-stage Dockerfile (Temurin 17 JRE Alpine), GitHub |

---

## Database Schema
Flyway automatically creates and versions all 13 relational tables in `src/main/resources/db/migration/V1__init_schema.sql`:
- **Auth & Audit:** `roles`, `users`, `user_roles`, `audit_logs`
- **Clinical:** `patients`, `doctors`, `appointments`
- **Insurance:** `insurance_providers`, `insurance_policies`
- **Revenue Cycle:** `invoices`, `invoice_items`, `claims`, `claim_analysis`, `payments`

*Demo Policy: Never store real Protected Health Information (PHI). Use synthetic sample data only.*

---

## API Documentation
When running locally, open Swagger UI in your browser:
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Health Check:** `http://localhost:8080/api/v1/health` and `http://localhost:8080/actuator/health`

| Module | Base Path |
| --- | --- |
| Auth | `/api/v1/auth` (`/register`, `/login`, `/me`, `/admin-check`) |
| Patients | `/api/v1/patients` |
| Doctors | `/api/v1/doctors` |
| Appointments | `/api/v1/appointments` |
| Insurance | `/api/v1/insurance/providers`, `/api/v1/insurance/policies` |
| Invoices | `/api/v1/invoices` |
| Claims & AI | `/api/v1/claims`, `/api/v1/claims/{id}/analyze`, `/api/v1/claims/analyzer/health` |
| Payments | `/api/v1/payments`, `/api/v1/payments/{id}/receipt` |
| Reports | `/api/v1/reports/summary`, `/api/v1/reports/monthly` |

---

## Environment Variables
Copy `.env.example` to `.env` (never commit `.env` to GitHub):

| Variable | Required in Prod | Description |
| --- | --- | --- |
| `PORT` | Optional (default `8080`) | HTTP server port |
| `SPRING_PROFILES_ACTIVE` | Yes (`prod`) | Active Spring profile |
| `DB_URL` | Yes | MySQL / TiDB JDBC connection URL |
| `DB_USERNAME` | Yes | Database username |
| `DB_PASSWORD` | Yes | Database password |
| `JWT_SECRET` | Yes | Random secret key (minimum 32 characters) |
| `JWT_EXPIRATION_MS` | Optional (`86400000`) | JWT validity in milliseconds (24h default) |
| `PYTHON_ANALYZER_URL` | Optional | Base URL of Python FastAPI service (e.g., `http://127.0.0.1:8000`) |
| `PYTHON_ANALYZER_TIMEOUT_MS` | Optional (`5000`) | HTTP timeout in milliseconds |

---

## Local Setup & Testing (Windows 11 PowerShell)

### 1. Run Automated Tests (No MySQL Required)
Tests run against an in-memory H2 database in MySQL compatibility mode and mock the Python FastAPI server:
```powershell
cd C:\Projects\healthcare-rcm-backend
mvn clean test
```

### 2. Build the Production JAR
```powershell
mvn clean package
```

### 3. Run Locally with MySQL
Ensure MySQL 8 is running locally (or run `docker compose up -d`), set your environment variables in PowerShell, and start Spring Boot:
```powershell
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace_with_a_strong_random_secret_at_least_32_chars"
$env:PYTHON_ANALYZER_URL="http://127.0.0.1:8000"
mvn spring-boot:run
```

### 4. Connect Your Local Python AI Service (Optional Second Terminal)
In your `healthcare-claims-denial-analyzer` folder:
```powershell
.venv\Scripts\python.exe -m uvicorn app.api:app --reload --port 8000
```
Then call `GET http://localhost:8080/api/v1/claims/analyzer/health` or `POST http://localhost:8080/api/v1/claims/{id}/analyze` in Swagger UI!

---

## Cloud Deployment Guide (Free-Tier Evaluation — December 2026)

| Component | Recommended Free Provider | Free-Tier Limits & Trade-offs |
| --- | --- | --- |
| **Spring Boot API** | **Render** (Docker Web Service) | 750 free instance hours/month, HTTPS included, no credit card required. Spins down after 15 minutes of inactivity (~60s cold start). |
| **Managed MySQL DB** | **TiDB Cloud Starter** (MySQL-compatible) | 5 GiB row storage + 50M Request Units/month, no credit card required, TLS required on port `4000`, scales to zero when idle. *(Note: Aiven retired its free MySQL tier in late 2026.)* |
| **Alternative All-in-One** | **Railway** | $5 one-time 30-day trial + $1/month ongoing free credit; convenient for Spring Boot + MySQL in one project, but a 24/7 JVM can exhaust $1/mo quickly. |

### Step-by-Step Deployment (Render + TiDB Cloud Starter)
1. **Push to GitHub:** Create a new GitHub repo (e.g. `healthcare-rcm-claims-system`) and push this folder.
2. **Create Free Database on TiDB Cloud:**
   - Sign up at `tidbcloud.com` → Create a **Starter** cluster → create database `healthcare_rcm` → copy the JDBC URL (uses port `4000` with `sslMode=VERIFY_IDENTITY` or `useSSL=true`).
3. **Deploy on Render:**
   - Sign in at `render.com` with GitHub → **New + → Web Service** → select your repository.
   - Runtime: **Docker** (uses the included `Dockerfile`).
   - Instance Type: **Free**.
   - Health Check Path: `/api/v1/health`.
   - Add Environment Variables: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and (if deployed) `PYTHON_ANALYZER_URL`.
   - Click **Deploy Web Service**.
4. **Verify Live Deployment:**
   - Open `https://<your-render-app>.onrender.com/api/v1/health`
   - Open `https://<your-render-app>.onrender.com/swagger-ui.html`
   - Test `POST /api/v1/auth/register`, copy the JWT token, click **Authorize** in Swagger UI, and test Patients, Invoices, Claims, Payments, and Reports.

---

## Screenshots
*(Add screenshots of Swagger UI, Postman test runs, and Render live health check here after deploying.)*

## Future Enhancements
- React + TypeScript operational dashboard consuming these REST APIs.
- Automated PDF invoice & payment receipt generation.
- Role-specific audit log viewer and CSV export for monthly financial reports.
