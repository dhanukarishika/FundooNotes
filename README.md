# Fundoo Notes

Full-stack educational note-taking application using Spring Boot and React.

## Project overview
Fundoo Notes teaches backend and frontend development using three study modules: Spring Boot foundations, advanced backend patterns, and React integration. Features are implemented incrementally in use-case branches. This repository is still under development; planned features listed below are not all implemented.

## Branches
- `main`: Documentation only; contains this README.
- `develop`: Integrated and runnable source code; intentionally does not contain a README.
- `feature/UC1-ProjectSetup` and later `feature/UC*`: Individual use cases, each without a README.

## Technology stack
- Java 17, Spring Boot 3, Spring Web, Spring Data JPA, Hibernate, Bean Validation
- MySQL 8, Maven, JUnit 5 / Spring Boot Test
- Planned security: Spring Security, JWT, password encoding
- Planned advanced backend: JMS, RabbitMQ, Redis, Spring Batch/Excel, AOP, Spring Cloud
- Planned frontend: React, Vite, React Router, Axios

## Architecture
Frontend (React) -> REST Controller -> DTO validation -> Service -> Repository -> MySQL.

Cross-cutting concerns: configuration, authentication and authorization, exception handling, logging, caching, and messaging.

## Planned functionality
User registration and login, password reset, notes CRUD, pin/archive/trash/restore, labels, search, reminders and notifications, async jobs, caching, Excel bulk processing, and React dashboard.

## Local setup (once UC1 is integrated)
1. Install Java 17 and Maven.
2. Clone the source branch: `git clone -b develop https://github.com/dhanukarishika/FundooNotes.git`.
3. `cd FundooNotes/backend`
4. `mvn clean test`
5. `mvn spring-boot:run`
6. Open `http://localhost:8080/api/system/health`.

UC1's `local` profile runs without MySQL. A later use case will configure MySQL using environment variables for the `dev` profile.

## Configuration and security
Do not commit real database passwords, JWT secrets, tokens, `.env` files, or other credentials. The initial application uses YAML configuration and environment-based overrides. Database-backed and protected APIs will be added in later use cases.

## API status
UC1 implements `GET /api/system/health`, returning an UP status. Authentication, notes, and Swagger endpoints are planned and are not yet available.

## Testing
From `backend`, run `mvn clean test`. UC1 includes a Spring context test and health API test. Later UCs will add business, repository, security, and integration tests.

## Git workflow
Start each new `feature/UC*` branch from latest `develop`, commit one meaningful use case, verify tests, and merge into `develop`. Preserve feature branches for review. Commit messages use:
`[Rishika Dhanuka]: Implemented <use case>`.

## Current limitations
The project is in development. The `main` branch deliberately does not hold runnable source. MySQL integration, JWT, notes CRUD, advanced messaging, and the React frontend are not completed in UC1.
