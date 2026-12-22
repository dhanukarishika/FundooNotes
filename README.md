# Fundoo Notes

A full-stack educational note-taking application built with **Java 17, Spring Boot 3.5, React and Vite**.

> **Source code lives on the `develop` branch.** The `main` branch deliberately contains only this README. Individual use cases are retained on `feature/UC*-*` branches.

## Features implemented

- Registration, password hashing, JWT login and authenticated user profile
- Create, read, update, search and delete notes (soft delete to Trash)
- Pinning, archive/unarchive, trash/restore, permanent deletion
- User-owned labels and note-label associations
- Future reminder scheduling and reminder lists
- Excel export and validated import
- Structured HTTP logging, request tracing, Swagger/OpenAPI
- Optional JMS/Artemis and RabbitMQ messaging
- Optional Redis cache with invalidation
- Spring Batch audit example, Spring AOP and Spring Cloud resilience example
- React authentication, notes dashboard, search and organization screens
- JUnit/MockMvc integration tests, Vitest unit tests and GitHub Actions

**Status:** Feature code for UC1–UC26 has been developed. UC24–UC26 are being verified before final promotion to `develop`. A successful CI run and browser acceptance check are required before this project is considered complete.

## Branch policy

| Branch | Purpose |
| --- | --- |
| `main` | Documentation only (this README) |
| `develop` | Last verified integrated source |
| `feature/UC1-ProjectSetup` … `feature/UC26-FinalIntegration` | Individual use-case history and review |

Feature branches do not contain a README. Commit messages use `[Rishika Dhanuka]: ...`.

## Local setup

```bash
git clone -b develop https://github.com/dhanukarishika/FundooNotes.git
cd FundooNotes/backend
mvn clean test
export FUNDOO_JWT_ENABLED=true
export FUNDOO_JWT_SECRET_BASE64="$(openssl rand -base64 48)"
mvn spring-boot:run
```

In another terminal:

```bash
cd FundooNotes/frontend
npm install --legacy-peer-deps
npm test
npm run build
npm run dev
```

Open **http://localhost:5173** to use the React application. During development, Vite proxies `/api` requests to the backend at `http://localhost:8080`. The backend health route is `http://localhost:8080/api/system/health` and API documentation is available at `http://localhost:8080/swagger-ui.html`.

JWT tokens remain **in memory** in the browser. Refreshing the page ends the session; sign in again. Do not commit actual signing secrets, database passwords or credentials.

The newest in-progress code can be inspected on `feature/UC26-FinalIntegration` while final integration checks are running.

## Testing

```bash
cd backend && mvn clean test
cd ../frontend && npm install --legacy-peer-deps && npm test && npm run build
```

Final acceptance includes two-account isolation; note CRUD; search, pin, archive, trash and restore; label association; reminder scheduling; frontend sign-in/out and protected routes.

Full developer instructions, optional environment variables and a manual acceptance checklist are in `docs/DEVELOPER_GUIDE.md` **on the UC26 branch** (and later on `develop` once verified).

## Limits and deployment cautions

This is a **learning/reference application**, not a production-ready hosted service. Redis, RabbitMQ and JMS are disabled by default and require real external services if enabled. Reminder records are stored, but background scheduling and user-facing email/push delivery are not fully integrated. Production deployment requires HTTPS, rate limiting, secret management, database migrations, back-ups and security review.

The source uses React's native `fetch` interface rather than Axios.
