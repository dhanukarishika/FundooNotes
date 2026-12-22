# Fundoo Notes — Developer & Release Guide

## Project structure

- `backend/` — Java 17 / Spring Boot 3.5 REST API (Maven).
- `frontend/` — React / Vite browser application.
- `.github/workflows/` — independent backend and frontend CI checks.
- Branches: `main` contains the project README only; `develop` is the integrated source; `feature/UC*-*` preserves each use-case implementation.

## Local prerequisites

Java 17, Maven 3.9+, Node.js 22.12+ and npm. For persistent data use MySQL; local/test profiles use the project's configured embedded database settings. Brokers and Redis are optional.

## Backend

```bash
cd backend
mvn clean test
export FUNDOO_JWT_ENABLED=true
export FUNDOO_JWT_SECRET_BASE64="$(openssl rand -base64 48)"
mvn spring-boot:run
```

The generated JWT key is ephemeral and will invalidate previous tokens after a restart. Do not commit signing keys, passwords, user tokens, or `.env` files.

Useful URLs:

- Health: http://localhost:8080/api/system/health
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI: http://localhost:8080/v3/api-docs

Registration: `POST /api/users/register`. Login: `POST /api/auth/login`; send the JWT as `Authorization: Bearer <token>` for protected APIs. Database profile and environment configuration are in `backend/src/main/resources/`.

## Frontend

```bash
cd frontend
npm install --legacy-peer-deps
npm test
npm run build
npm run dev
```

Open http://localhost:5173. The development server proxies `/api` to http://localhost:8080. Start both services before trying to register or load notes. JWT credentials are held in memory only: refreshing the browser ends the session, by design; log in again. Browser refresh-token support has not been implemented.

## End-to-end acceptance checklist

1. Register an account and sign in with its credentials.
2. Create a note and verify it appears in the dashboard.
3. Edit the title or description, then search for the updated text.
4. Pin and unpin a note; archive it, then unarchive it.
5. Add a label and attach it to a note; remove and delete the label.
6. Set a future reminder and verify it appears in the Reminders page. Clear it.
7. Move a note to Trash; restore it, then move it to Trash again and permanently delete it.
8. Sign out. Attempt to open /notes: you should be sent to /login.
9. Sign in as another account: notes and labels from the first account must not be shown.

## Optional integrations and limitations

- Redis caching: off by default (`FUNDOO_REDIS_ENABLED=false`). Use a running Redis instance before enabling.
- RabbitMQ: off by default (`FUNDOO_RABBITMQ_ENABLED=false`); requires a running broker.
- Artemis JMS: off by default (`FUNDOO_JMS_ENABLED=false`); requires a broker.
- Reminder timestamps are persisted and events can be published, but a production scheduler and user-facing email/push delivery are **not** complete. Do not promise notifications are delivered.
- Spring Batch audit job is read-only and not automatically executed.
- The Cloud circuit breaker is an optional external dependency example.
- Authentication tokens are not persisted in the browser. Deployed frontend/backend origins require appropriate reverse-proxy or CORS setup.
- This is a learning/reference application, **not** production-hardened. Production rollout requires secret management, database migrations, HTTPS, rate limiting, monitoring, back-ups and real-broker integration tests.

## CI

Frontend CI uses `npm install --legacy-peer-deps` to work around an npm dependency-resolution bug. Backend CI uses Maven dependency caching and retries transient repository errors. A Maven Central HTTP 429 during a CI download is not evidence of a Java test failure.

Every feature branch should pass `mvn clean test`, `npm test`, and `npm run build` before merging to `develop`. Keep the README only on `main`.
