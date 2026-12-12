# Architecture Guide — SMS Enterprise Modular Monolith

## 1. Module Dependency Graph (Enforced by Spring Modulith)
```text
fee ──► student ──► school ──► auth ──► shared (OPEN)
```
- **Rule:** Only classes in a module's root package (`com.sms.<module>.*`) are public.
- **No Cross-Module JPA Joins or SQL FKs:** `fee_ledgers.student_id` is a plain `BIGINT` column.
- **Microservice Extraction Ready:** To extract `fee` into an independent microservice later, replace the in-memory `StudentInternalApi` bean with an HTTP/gRPC client and move `com.sms.fee` to its own Spring Boot project.

## 2. Multi-Tenancy Model
- Single PostgreSQL database (`sms_enterprise_db`) with **Schema-per-Tenant**.
- `public` schema: `schools`, `users`, `refresh_tokens`, `user_devices`, `idempotency_keys`, `tenant_migration_status`, `event_publication`.
- `tenant_<school_code>` schema: `academic_years`, `notices`, `students`, `fee_structures`, `fee_ledgers`, `payments`.
- Tenant resolution is **100% JWT-driven** (`JwtAuthFilter`). `X-School-Code` headers are ignored.

## 3. Adding a New Tenant Migration
1. Add a new SQL file in `src/main/resources/db/migration/tenant/V{N}__description.sql`.
2. On startup, `TenantMigrationRunner` automatically applies it to all active schools and records status in `public.tenant_migration_status`.
