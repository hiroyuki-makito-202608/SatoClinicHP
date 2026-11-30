# Backend development environment

This directory contains the runnable Spring Boot application, announcements, the contact form, and appointment booking.

For step-by-step manual checks, see [the Japanese testing guide](../docs/%E5%8B%95%E4%BD%9C%E7%A2%BA%E8%AA%8D%E3%83%9E%E3%83%8B%E3%83%A5%E3%82%A2%E3%83%AB.md).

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
ADMIN_USERNAME=admin
ADMIN_PASSWORD=replace-with-another-long-random-local-password
'@ | Set-Content -Encoding ascii .env
```

`.env` is ignored by Git. Do not put real credentials in source files. Spring Boot imports the local `.env` from the repository root when started from `backend/`, uses `POSTGRES_PASSWORD` for its database connection, and uses the admin credentials for HTTP Basic authentication.

## Start local dependencies

Run these commands from the repository root:

```powershell
docker compose up -d
Set-Location backend
./mvnw.cmd spring-boot:run
```

The application binds to `127.0.0.1:8081`, PostgreSQL to `127.0.0.1:5432`, Mailpit SMTP to `127.0.0.1:1025`, and the Mailpit inbox UI to `http://127.0.0.1:8025`.

The public announcement API is `GET http://127.0.0.1:8081/api/news`; it returns up to five published notices, newest announcement date first. The Basic-authenticated management page is `http://127.0.0.1:8081/admin/news.html`; use `ADMIN_USERNAME` and `ADMIN_PASSWORD` from `.env`. The management API is under `/api/admin/news`. The existing `index.html` and `news.html` read from this local API, so the backend must be running while viewing those pages.

The admin page supports creating, editing, archiving, restoring, and permanently deleting notices. The update date is set automatically on create/edit unless a manual date is entered. Restoring an archived notice may temporarily raise the published count above five; the next create operation archives the oldest published notices until the limit is available.

The appointment page is `../appointment.html`. It supports booking, lookup, rescheduling, and cancellation with the booking number and phone number. New bookings require one of four appointment types. Existing rows are migrated with the `INTERNAL_MEDICINE` default. The authenticated appointment list is `http://127.0.0.1:8081/admin/appointments.html`. Appointment availability is generated from `src/main/resources/appointment-schedule.json`; adjust weekly sessions or date overrides there and restart Spring Boot to apply changes. Startup validation checks all seven weekday keys, ISO date overrides, non-overlapping ordered sessions, and 20-minute boundaries and durations. Invalid schedules stop startup with a configuration error. Appointment notices go only to the fixed clinic address in the requirements and are captured locally by Mailpit. The patient does not receive email.

The contact form is on the home page and posts to `POST /api/contact`. Name, email address, and message are required; phone is optional. Requests are validated and sent to the recipient specified in `docs/要件定義書.md`; the submitted content is not stored and no automatic reply is sent. The SMTP host and port are fixed to `localhost:1025` in the application configuration so the application uses the local Mailpit service; real mail delivery is not configured. Render sets `RENDER=true`, which disables contact email and appointment notification sending even if a Mailpit or SMTP service is configured. The UI displays that email notifications are stopped on Render. View local captured messages at `http://127.0.0.1:8025`.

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

