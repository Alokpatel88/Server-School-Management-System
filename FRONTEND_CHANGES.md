# Frontend (Angular 18) & Mobile App API Contract

## Breaking Changes from Old Microservices Gateway
1. **Base Path:** All APIs are now versioned under `/api/v1/...`.
2. **Remove `X-School-Code` Header:** The backend resolves tenant strictly from the JWT access token.
3. **Stateless Auth Payload:** `POST /api/v1/auth/login` now requires `deviceId` and `platform` (`WEB`, `ANDROID`, `IOS`), and returns JSON `{ accessToken, refreshToken, expiresInMs, ... }`.
4. **Payment Idempotency:** `POST /api/v1/payments` requires an `Idempotency-Key: <uuid>` header on every request (reuse the same UUID on retry).
5. **Rate Limiting:** Handle HTTP `429 Too Many Requests` on `/login` and `/refresh` using the `Retry-After` header.
6. **Single-JAR Production Deploy:** In Angular `environment.prod.ts`, set `apiBaseUrl: '/api/v1'` (relative path, zero CORS).

## Mobile-Specific Endpoints
- `GET /api/v1/public/app-config` — Force-update version check & maintenance flag.
- `POST /api/v1/auth/device-token` — Register Firebase FCM push token.
- `GET /api/v1/students/{id}/overview` — Single-call home screen payload (student + pending dues + latest 5 notices).
