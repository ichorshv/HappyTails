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
| GEOCODING_PROVIDER | `nominatim` finds addresses on the real map; `fake` gives every address the same point | fake |
| ROUTING_PROVIDER | `osrm` measures the driving distance to the shelter; `fake` uses the straight-line distance | fake |
| PHOTOS_DIR | folder for uploaded animal photos (Docker uses a volume) | uploads/animal-photos |
| ROUTING_BASE_URL | address of the OSRM service | https://router.project-osrm.org |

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
