# Operations Runbook

## 1. Failed Tenant Migration (`503 TENANT_UNAVAILABLE`)
1. Check `SELECT * FROM public.tenant_migration_status WHERE status = 'UNAVAILABLE';`.
2. Fix the underlying schema issue in `tenant_<school_code>`.
3. Restart the application — `TenantMigrationRunner` will re-run Flyway and mark the tenant `HEALTHY`.

## 2. Rotating `JWT_SECRET`
1. Generate a new 64-byte random secret (`openssl rand -base64 48`).
2. Update `JWT_SECRET` in environment variables and restart the container.
3. Existing access tokens expire within 15 minutes; clients silently refresh via `/api/v1/auth/refresh`.

## 3. Single-Tenant Backup & Restore
```bash
# Backup one school
pg_dump -U postgres -d sms_enterprise_db -n tenant_dps_noida > dps_noida.sql

# Restore one school
psql -U postgres -d sms_enterprise_db < dps_noida.sql
```
