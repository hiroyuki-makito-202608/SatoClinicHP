# Backend development environment

This directory contains only the runnable Spring Boot skeleton. Business APIs and screens are intentionally not implemented.

## Requirements

- JDK 21
- Docker Desktop with the Linux container engine running
- Windows PowerShell (commands below use PowerShell syntax)

Maven Wrapper downloads Maven 3.9.11 on first use. Dependencies are resolved from Maven Central.

## Local environment variables

From the repository root, create an untracked `.env` file with local-only credentials:

```powershell
@'
POSTGRES_DB=satoclinic
POSTGRES_USER=satoclinic
POSTGRES_PASSWORD=replace-with-a-long-random-local-password
'@ | Set-Content -Encoding ascii .env
```

`.env` is ignored by Git. Do not put real credentials in source files. Spring Boot imports the local `.env` from the repository root when started from `backend/` and uses `POSTGRES_PASSWORD` for its database connection.

## Start local dependencies

Run these commands from the repository root:

```powershell
docker compose up -d
Set-Location backend
./mvnw.cmd spring-boot:run
```

The application binds to `127.0.0.1:8081`, PostgreSQL to `127.0.0.1:5432`, Mailpit SMTP to `127.0.0.1:1025`, and the Mailpit inbox UI to `http://127.0.0.1:8025`.

Mailpit is the only configured mail endpoint for local development; no real mail server is configured. No mail feature is implemented in this skeleton.

## Build and test

From `backend/`:

```powershell
./mvnw.cmd test
```

## Stop local dependencies

From the repository root:

```powershell
docker compose down
```

To also delete the local PostgreSQL data volume, run `docker compose down -v`.

## Local-only scope

All published ports and the Spring Boot server bind explicitly to loopback. This environment is for local learning and testing only; it is not configured for external access or real patient data.

