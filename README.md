# SMR / SMS Enterprise ERP — Backend

Production-grade **Multi-Tenant Student & Institute Management ERP** built with **Java 21**, **Spring Boot 3.4.2**, **Spring Modulith 1.3.2**, **PostgreSQL (Schema-per-Tenant)**, **Flyway**, **Spring Security (JWT)**, and **Bucket4j**.

## Key Architecture & Features
- **10 Modular Monolith Domains (`Spring Modulith`):** `shared`, `auth`, `school`, `student`, `session`, `fee`, `staff`, `academic`, `notification`, `dashboard` (verified by `ModularityTests`).
- **Schema-per-Tenant Multi-Tenancy:** Isolated `tenant_<school_code>` PostgreSQL schemas resolved strictly from JWT claims via `ThreadLocal` (`TenantContext`) + `SchemaMultiTenantConnectionProvider`.
- **Dual Flyway Migrations:** `public` (`V1`–`V3`) and `tenant` (`V1`–`V7`) auto-applied across all active schools on startup.
- **Student 360° Lifecycle & Smart Attendance:** Validated profile photos & document vault (`StorageService`), multiple parent contacts with consent flags, immutable activity timeline, dynamic classes (1–12 seeder), monthly reports, low-attendance alerts, and `StudentAbsentEvent` alerts.
- **Sessions & Timetable:** Conflict-free scheduling with 3-way overlap checks (teacher, classroom, class/section) and audit-safe rescheduling/cancellation.
- **Enterprise Fees & Financial Integrity:** `Idempotency-Key` (SHA-256) payments, `@Version` optimistic locking, immutable reversals, discounts, late charges, **OpenPDF** receipts, defaulter/monthly reports, and daily automated `FeeReminderScheduler`.
- **Centralized Notifications:** Pluggable WhatsApp/SMS/Email/In-App providers with safe unconfigured degradation, templates, `dedup_key` deduplication, and exponential-backoff retry scheduler.
- **Executive Dashboard & Exports:** Unified `/api/v1/dashboard/analytics` + downloadable **PDF (OpenPDF)** & **Excel `.xlsx` (Apache POI)** reports.

## Local Quick Start
```bash
# 1. Start PostgreSQL (or use docker-compose up -d db)
# 2. Run unit & Spring Modulith boundary tests
mvn clean test

# 3. Start the application (dev profile active by default)
mvn spring-boot:run
```
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Default Super Admin:** `superadmin@sms.local` / `SuperAdmin@123`

## Production Deployment (Render + Neon PostgreSQL)
1. Create a free PostgreSQL database on **Neon.tech** (or Supabase).
2. Create a **Web Service** on **Render.com** using the included `Dockerfile`.
3. Set environment variables:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<host>/<db>?sslmode=require`
   - `SPRING_DATASOURCE_USERNAME=<user>`
   - `SPRING_DATASOURCE_PASSWORD=<password>`
   - `JWT_SECRET=<64-char-random-secret>`
