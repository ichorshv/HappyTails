# Happy Tails

Web system for adopting cats and dogs from a shelter.

## Tech stack

React + Vite + Tailwind, Spring Boot (Java 21, Maven), PostgreSQL, Docker Compose.

## Requirements

Java 21, Maven, Node 20+, Docker Desktop.

## Running everything in Docker

    cp .env.example .env
    docker compose up --build

- Site: http://localhost (Nginx serves the frontend and sends `/api` to the backend)
- Emails: http://localhost:8025 (Mailpit)

The first build downloads Maven and npm packages and takes a few minutes.

## Demo accounts

With the `demo` profile (on by default in `.env.example`) the backend creates these accounts, a few more animals with photos and applications in every status. The steps for the demo are in `docs/demo-scenario.md`.

| Role | Email | Password |
|---|---|---|
| Admin | admin@example.com | Admin1234 |
| Staff | staff@example.com | Staff1234 |
| Applicant | maria@example.com | Maria1234 |
| Applicant | georgi@example.com | Georgi1234 |
| Applicant | elena@example.com | Elena1234 |

These passwords are public, so never use the `demo` profile on a real server.

## Running for development

1. Set up environment variables:

        cp .env.example .env

2. Start the database and Mailpit:

        docker compose up -d db mailpit

3. Start the backend (http://localhost:8080):

        cd backend
        ./mvnw spring-boot:run

4. Start the frontend (http://localhost:5173):

        cd frontend
        npm install
        npm run dev

## Stopping

`docker compose down`. The database and the uploaded animal photos are kept in Docker volumes. To delete them as well: `docker compose down -v`.

## Environment variables

| Name | Purpose | Default |
|---|---|---|
| POSTGRES_DB | database name | happytails |
| POSTGRES_USER | database user | happytails |
| POSTGRES_PASSWORD | database password | required, set in .env |
| POSTGRES_PORT | database port on the host | 5432 |
| POSTGRES_HOST | database host (Docker sets `db`) | localhost |
| FRONTEND_PORT | site port in Docker | 80 |
| SPRING_PROFILES_ACTIVE | `dev` = emails to Mailpit, `brevo` = real emails, empty = emails only logged; add `demo` for the demo data | dev,demo in `.env.example` |
| MAIL_SENDER_EMAIL | sender address of the emails | no-reply@example.com |
| BREVO_API_KEY | Brevo key, only for the `brevo` profile | empty |
| MAILPIT_SMTP_PORT / MAILPIT_UI_PORT | Mailpit ports on the host | 1025 / 8025 |
| GEOCODING_PROVIDER | `nominatim` finds addresses on the real map; `fake` gives every address the same point | fake (`nominatim` in `.env.example`) |
| ROUTING_PROVIDER | `osrm` measures the driving distance to the shelter; `fake` uses the straight-line distance | fake (`osrm` in `.env.example`) |
| PHOTOS_DIR | folder for uploaded animal photos (Docker uses a volume) | uploads/animal-photos |
| ROUTING_BASE_URL | address of the OSRM service | https://router.project-osrm.org |

`.env.example` uses the real services (`nominatim` and `osrm`), so it needs internet. For work without internet set both `GEOCODING_PROVIDER` and `ROUTING_PROVIDER` to `fake` in your `.env`. An existing `.env` is not changed.

The `.env` file is not committed to Git. Use `.env.example` as a template.

## Users, login and roles (Member 1)

### What it does

- Registration and login for applicants. Staff accounts are created by the admin.
- Three roles: `APPLICANT`, `STAFF`, `ADMIN`. Every address under `/api` is checked against the role in `SecurityConfig`; an applicant sees only their own applications.
- Login keeps a server session (HttpOnly cookie `JSESSIONID`, 30 minutes without activity) instead of JWT, see `docs/adr/0003-session-vs-jwt.md`. Requests that change data also need the CSRF token from the `XSRF-TOKEN` cookie.
- Passwords are stored only as BCrypt hashes.
- One error format for the whole API: `status`, `code`, `message`, `details`.
- In the frontend: login and registration screens, `AuthContext`, protected routes and the admin panel frame.

### Endpoints

| Method and address | Role | Purpose |
|---|---|---|
| `POST /api/auth/register` | everyone | create an applicant account |
| `POST /api/auth/login` | everyone | log in |
| `POST /api/auth/logout` | logged in | log out |
| `GET /api/auth/me` | logged in | the current user |
| `GET /api/admin/users` | ADMIN | list staff accounts |
| `POST /api/admin/users` | ADMIN | create a staff account |
| `PUT /api/admin/users/{id}/active` | ADMIN | deactivate or activate an account |

Request and response details: `docs/api/auth.md`. Diagrams: `docs/diagrams/login-sequence.puml` and `docs/diagrams/deployment.puml`.

### How it is tested

- `SecurityIntegrationTest`: real login and session against PostgreSQL, every role against the protected addresses, 403 for someone else's application.
- `AuthControllerTest`, `AdminUserControllerTest`: registration, login, staff accounts and their errors.
- Postman collection in `postman/` with 403 checks for every role (how to run it: `postman/README.md`). With the `demo` profile you can use the demo admin account.
- By hand: log in with the demo accounts and open `/admin` as an applicant: access is refused.

Run the backend tests:

    cd backend
    ./mvnw verify

## Application Queue and Status Management (Member 4)

### What it does

- Each animal has a separate adoption application queue, ordered by submission time.
- Queue positions are calculated dynamically and updated when applicants leave the queue.
- Only the first eligible applicant can schedule an introductory walk.
- When an applicant reaches the front of the queue, they receive a 48-hour deadline to book a walk.
- A scheduled task checks for expired deadlines every 60 seconds. If the deadline expires without a booking, the application becomes `EXPIRED` and the queue advances.
- When an applicant withdraws or is rejected, the next waiting applicant is automatically promoted to `YOUR_TURN`.
- Cancelling a booked walk returns the application to `YOUR_TURN` without resetting the original deadline.
- Application status transitions are validated to prevent invalid changes.
- Status changes publish events used by queue advancement and email notification components.

### Application statuses

| Status | Description |
|---|---|
| `SUBMITTED` | Application submitted for initial validation. |
| `WAITING` | Applicant is waiting in the animal's queue. |
| `YOUR_TURN` | Applicant can book a walk within 48 hours. |
| `WALK_SCHEDULED` | An introductory walk has been booked. |
| `APPROVED` | Application approved by shelter staff. |
| `COMPLETED` | Adoption completed and animal handed over. |
| `REJECTED` | Application rejected. |
| `WITHDRAWN` | Application withdrawn by the applicant. |
| `EXPIRED` | Booking deadline expired. |

### Main endpoints

| Method and address | Role | Purpose |
|---|---|---|
| `GET /api/applications/{id}/status` | Authorized user | Get application status and queue information. |
| `GET /api/applications/my` | APPLICANT | View the current applicant's applications. |
| `POST /api/staff/applications/{id}/decision` | STAFF / ADMIN | Approve or reject an application. |
| `POST /api/staff/applications/{id}/complete` | STAFF / ADMIN | Complete an approved adoption. |

Additional queue and walk booking API details are documented in `docs/api/queue.md`.

### Implementation

The main backend components are:

- `QueueService` and `QueueServiceImpl` – queue positions and eligibility checks.
- `StatusTransitionService` – application status changes and event publishing.
- `ApplicationStatusTransitionValidator` – allowed status transitions.
- `QueueAdvancementService` – automatic queue advancement.
- `QueueExpirationScheduler` – automatic expiration of 48-hour booking deadlines.
- `ApplicationStatusChangedListener` – triggers queue advancement after relevant status changes.

Status transitions use database locking to coordinate concurrent operations on applications for the same animal.

### How it is tested

Backend tests can be run with:

    cd backend
    ./mvnw test

Manual verification includes:

1. Submit multiple applications for the same animal and verify their queue positions.
2. Confirm that only the first eligible applicant can book a walk.
3. Withdraw or reject the first applicant and verify that the next applicant becomes `YOUR_TURN`.
4. Verify that the new first applicant receives a 48-hour booking deadline.
5. Verify that an expired deadline changes the application status to `EXPIRED` and advances the queue.
6. Cancel a booked walk and verify that the original deadline is preserved.
7. Approve an application and verify that the animal becomes `RESERVED`.
8. Complete the adoption and verify that the application becomes `COMPLETED` and the animal becomes `ADOPTED`.

Detailed status transitions and business rules are documented in `docs/diagrams/application-status-transitions.md`.

The PlantUML state diagram is available in `docs/diagrams/application-status.puml`.