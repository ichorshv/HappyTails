<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo-dark.svg">
    <img src="docs/images/logo.svg" alt="Happy Tails logo" width="110">
  </picture>
</p>

<h1 align="center">Happy Tails</h1>

<p align="center">
  A web system for adopting cats and dogs from a shelter.<br>
  Choose an animal, apply, wait in a fair queue and meet your future pet on a walk.
</p>

<p align="center">
  <img alt="React 19" src="https://img.shields.io/badge/React-19-269f91?style=flat-square&logo=react&logoColor=white&labelColor=013740">
  <img alt="Vite 8" src="https://img.shields.io/badge/Vite-8-3fa585?style=flat-square&logo=vite&logoColor=white&labelColor=013740">
  <img alt="Tailwind CSS 4" src="https://img.shields.io/badge/Tailwind_CSS-4-269f91?style=flat-square&logo=tailwindcss&logoColor=white&labelColor=013740">
  <img alt="Spring Boot 4" src="https://img.shields.io/badge/Spring_Boot-4-3fa585?style=flat-square&logo=springboot&logoColor=white&labelColor=013740">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-f06c6c?style=flat-square&logo=openjdk&logoColor=white&labelColor=013740">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-database-269f91?style=flat-square&logo=postgresql&logoColor=white&labelColor=013740">
  <img alt="Docker Compose" src="https://img.shields.io/badge/Docker-Compose-3fa585?style=flat-square&logo=docker&logoColor=white&labelColor=013740">
</p>

<p align="center">
  <img src="docs/images/divider.svg" alt="" width="100%" height="6">
</p>

## Contents

- [What it does](#what-it-does)
- [Tech stack](#tech-stack)
- [Requirements](#requirements)
- [Running everything in Docker](#running-everything-in-docker)
- [Demo accounts](#demo-accounts)
- [Running for development](#running-for-development)
- [Environment variables](#environment-variables)
- [Project structure](#project-structure)
- Modules
  - [Users, login and roles](#users-login-and-roles)
  - [Animals, catalog and Facebook](#animals-catalog-and-facebook)
  - [Application queue and status management](#application-queue-and-status-management)
  - [Applications, address check and distance](#applications-address-check-and-distance)
  - [Walks and notifications](#walks-and-notifications)

## What it does

<img alt="For people who want to adopt" src="https://img.shields.io/badge/FOR_PEOPLE_WHO_WANT_TO_ADOPT-3fa585?style=for-the-badge&labelColor=013740">

- A public catalog of the animals that look for a home, with filters by species, age and size.
- A page for every animal: photos, sex, age, size, health, the home it needs and how many people already wait for it.
- An application with a short questionnaire. The system checks the address and the distance to the shelter and tells at once why an application is refused.
- A fair queue for every animal. The first applicant has 48 hours to book an introductory walk, then the next one is called.
- Emails for every important step, and a page with all your applications.

<img alt="For the shelter staff" src="https://img.shields.io/badge/FOR_THE_SHELTER_STAFF-f06c6c?style=for-the-badge&labelColor=013740">

- An admin panel with what needs an action today, the queue of every animal and the schedule of walks.
- Animals: create a draft, add photos, publish it to the catalog, hide it again or delete a draft.
- A Facebook post is published for every new animal, changed when it is reserved or adopted and deleted when it is hidden from the catalog.
- Settings for the working hours, the length of a walk, the maximum distance and the staff accounts.

## Tech stack

| Part | Technologies |
|---|---|
| Frontend | React 19, Vite, Tailwind CSS 4, React Router, Axios |
| Backend | Java 21, Spring Boot 4, Spring Security (session and CSRF), Spring Data JPA, Flyway, Maven |
| Database | PostgreSQL |
| Services | Nominatim (address), OSRM (distance by road), Facebook Graph API, Brevo or Mailpit (email) |
| Platform | Docker Compose, Nginx, GitHub Actions |

## Requirements

Java 21, Maven, Node 20+, Docker Desktop.

## Running everything in Docker

    cp .env.example .env
    docker compose up --build

- Site: http://localhost (Nginx serves the frontend and sends `/api` to the backend)
- Emails: http://localhost:8025 (Mailpit)

> [!NOTE]
> The first build downloads Maven and npm packages and takes a few minutes.

## Demo accounts

With the `demo` profile (on by default in `.env.example`) the backend creates these accounts, a few more animals with photos and applications in every status. The steps for the demo are in `docs/demo-scenario.md`.

| Role | Email | Password |
|---|---|---|
| <img alt="Admin" src="https://img.shields.io/badge/Admin-f06c6c?style=flat-square&labelColor=013740"> | admin@example.com | Admin1234 |
| <img alt="Staff" src="https://img.shields.io/badge/Staff-269f91?style=flat-square&labelColor=013740"> | staff@example.com | Staff1234 |
| <img alt="Applicant" src="https://img.shields.io/badge/Applicant-3fa585?style=flat-square&labelColor=013740"> | maria@example.com | Maria1234 |
| <img alt="Applicant" src="https://img.shields.io/badge/Applicant-3fa585?style=flat-square&labelColor=013740"> | georgi@example.com | Georgi1234 |
| <img alt="Applicant" src="https://img.shields.io/badge/Applicant-3fa585?style=flat-square&labelColor=013740"> | elena@example.com | Elena1234 |

> [!WARNING]
> These passwords are public, so never use the `demo` profile on a real server.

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
| SOCIAL_PROVIDER | `facebook` posts the published animals on the shelter Facebook page; `fake` only writes the post in the log | fake |
| FACEBOOK_PAGE_ID | id of the Facebook page, only for `facebook` | empty |
| FACEBOOK_PAGE_ACCESS_TOKEN | page access token with `pages_manage_posts`, only for `facebook`; never commit it | empty |

> [!TIP]
> `.env.example` uses the real services (`nominatim` and `osrm`), so it needs internet. For work without internet set both `GEOCODING_PROVIDER` and `ROUTING_PROVIDER` to `fake` in your `.env`. An existing `.env` is not changed.

> [!IMPORTANT]
> The `.env` file is not committed to Git. Use `.env.example` as a template.

## Project structure

    backend/     Spring Boot application (controllers, services, repositories, migrations)
    frontend/    React application (public site and admin panel)
    docs/        API descriptions (api/), diagrams (diagrams/), decisions (adr/), demo scenario
    postman/     Postman collection with the access checks for every role
    docker-compose.yml, .env.example

More: `docs/api/` describes every endpoint, `docs/diagrams/` has the PlantUML diagrams, `docs/demo-scenario.md` has the steps for the demo.

## Users, login and roles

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

## Animals, catalog and Facebook

### What it does

- Public catalog of the animals that look for a home, with filters by species, age and size and 12 animals per page.
- Details page for every animal: photos, description, medical status (vaccinated, neutered, medical notes) and home requirements (yard, no cats, no dogs, no small children, experience).
- Staff screens in the admin panel (`/admin/animals`): list of all animals with a status filter, form to create and edit an animal, photo upload and delete, and publishing.
- Animal statuses: `DRAFT` → `AVAILABLE` → `RESERVED` → `ADOPTED` (and `RESERVED` → `AVAILABLE` when an approved adoption falls through). Staff can also hide an `AVAILABLE` animal (back to `DRAFT`) while no application for it is in progress, and delete a `DRAFT` that never had an application. Every other change is refused. Only staff publish; `RESERVED` and `ADOPTED` are set by the queue (Member 4) through `AnimalStatusService`.
- Photos are stored on disk (`PHOTOS_DIR`), only the file name is in the database. JPEG, PNG and WebP, up to 5 MB each and 10 per animal; the type is checked by the first bytes of the file.
- Facebook: when an animal is published, a post with its first photo and a link to its page goes to the shelter page. When the animal is reserved or adopted, the same post is updated ("Резервирано", "Намери дом!"); when it is hidden from the catalog, the post is deleted. The post is sent after the status is saved, so a Facebook error never stops the status change; failed posts are retried every minute with a growing delay, up to 5 attempts.
- With `SOCIAL_PROVIDER=fake` (the default) nothing is sent to Facebook. The real page needs `SOCIAL_PROVIDER=facebook`, `FACEBOOK_PAGE_ID` and `FACEBOOK_PAGE_ACCESS_TOKEN` (permission `pages_manage_posts`), set only in `.env`.

### Endpoints

| Method and address | Role | Purpose |
|---|---|---|
| `GET /api/animals` | everyone | catalog: `AVAILABLE` animals, filters `species`, `age`, `size`, `page` |
| `GET /api/animals/{id}` | everyone | animal details (not for `DRAFT`) |
| `GET /api/animals/{id}/photos/{photoId}` | everyone | the photo file |
| `GET /api/admin/animals` | STAFF, ADMIN | all animals, filter `status` |
| `GET /api/admin/animals/{id}` | STAFF, ADMIN | one animal in any status |
| `POST /api/admin/animals` | STAFF, ADMIN | create an animal (always `DRAFT`) |
| `PUT /api/admin/animals/{id}` | STAFF, ADMIN | edit an animal |
| `POST /api/admin/animals/{id}/publish` | STAFF, ADMIN | `DRAFT` → `AVAILABLE` and Facebook post |
| `POST /api/admin/animals/{id}/unpublish` | STAFF, ADMIN | hide from the catalog: `AVAILABLE` → `DRAFT` (not while applications are in progress) |
| `DELETE /api/admin/animals/{id}` | STAFF, ADMIN | delete a `DRAFT` with its photos (not if it has applications) |
| `POST /api/admin/animals/{id}/photos` | STAFF, ADMIN | upload photos (`multipart/form-data`, field `files`) |
| `DELETE /api/admin/animals/{id}/photos/{photoId}` | STAFF, ADMIN | delete a photo |

Request and response details and error codes: `docs/api/animals.md`. Diagrams: `docs/diagrams/animal-status.puml` and `docs/diagrams/facebook-post-sequence.puml`.

### How it is tested

- `AnimalControllerTest`, `AnimalDetailsControllerTest`, `AdminAnimalControllerTest`, `AnimalPhotoControllerTest`: catalog filters and pages, details, the staff endpoints with their roles, validation and errors.
- `AnimalCatalogQueryTest`, `AnimalRepositoryTest`: the catalog queries against PostgreSQL.
- `AnimalStatusTest`, `AnimalStatusServiceTest`: allowed and refused status changes and the `AnimalStatusChanged` event.
- `PhotoTypeTest`: photo type check by the first bytes of the file.
- `SocialPostServiceTest`, `SocialPostIntegrationTest`, `SocialPostFailureTest`: the post on publish, its update on reserve and adoption, its deletion when the animal is hidden, the retries after an error (with the fake publisher).
- `FacebookSocialPublisherTest`: the Graph API requests with `MockRestServiceServer`, no real Facebook.
- By hand (with the `demo` profile): open `/animals`, try the filters and a details page; log in as staff, create an animal, add photos, publish it and check that it appears in the catalog. The fake publisher writes the post text in the backend log.

Run the backend tests:

    cd backend
    ./mvnw verify

## Application Queue and Status Management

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

## Applications, address check and distance

### What it does

- An applicant fills in the application form with a questionnaire (housing, children, other pets, experience, hours alone, motivation) and the address.
- The server checks the application in a fixed order and returns only the first failed rule: the same animal twice, more than 3 active applications, the requirements of the animal, and then the distance from the shelter.
- The address is found with Nominatim (OpenStreetMap). The distance by road comes from OSRM. When OSRM is unavailable or has no route, the straight-line distance is used, so a routing problem never blocks an application.
- An address is accepted when it is at most `maxDistanceKm` away (50 km by default) or its municipality is in the list of allowed municipalities. The shelter visits the home after the adoption.
- When the address cannot be checked because Nominatim is unavailable, the application is saved as `SUBMITTED` (answer `202`) and a scheduled job checks it again every 5 minutes.
- A refused application is not saved. The applicant gets the reason on the screen and by email.
- Two requests for the same animal at the same time cannot create two active applications: a partial unique index in the database stops the second one, and the answer is `APPLICATION_DUPLICATE`.
- Staff open an application with the questionnaire answers and the distance. The admin sets the shelter location, the maximum distance and the allowed municipalities. The admin panel shows a map of the adopted animals with coordinates rounded to about 1 km.

### Endpoints

| Method and address | Role | Purpose |
|---|---|---|
| `POST /api/applications` | APPLICANT | submit an application |
| `GET /api/admin/applications/{id}` | STAFF / ADMIN | one application with the answers and the distance |
| `GET /api/admin/geo-settings` | ADMIN | read the settings of the distance rule |
| `PUT /api/admin/geo-settings` | ADMIN | change the settings of the distance rule |
| `GET /api/admin/adopted-map` | STAFF / ADMIN | points for the map of adopted animals |

Request, response and error details: `docs/api/applications.md`. Diagrams: `docs/diagrams/application-submission-sequence.puml` and `docs/diagrams/pending-address-check-sequence.puml`.

### Implementation

- `ApplicationSubmissionService` – the whole submission: rules, address, distance, saving and the queue entry.
- `DuplicateApplicationRule`, `ApplicationLimitRule`, `AnimalRequirementsRule` – the rules behind the `ValidationRule` interface, run in this order (`@Order`).
- `GeocodingService` – interface with `NominatimGeocodingService`, `CachingGeocodingService` (cache by address), `FakeGeocodingService`. Requests to Nominatim are limited to one per second (`MinIntervalLimiter`) and carry an identifying `User-Agent`.
- `RoutingService` – interface with `OsrmRoutingService` and `FakeRoutingService`. `DistanceService` falls back to the straight-line distance (`Haversine`).
- `DistanceCheckService` – the distance rule with the settings from the database.
- `PendingAddressCheckJob` and `PendingAddressCheckService` – check again the applications that stayed `SUBMITTED`.
- `ApplicationRefusalNotifier` – the email for an application that was refused while being submitted.

The real services are used only with `GEOCODING_PROVIDER=nominatim` and `ROUTING_PROVIDER=osrm` (see the environment variables above).

### Known limitations

- The municipality is typed by the applicant and is not checked against the address.
- The limit of 3 active applications is checked in the code only. The database guards only the same animal twice.

### How it is tested

- Unit tests of every rule, of the submission, of the distance rule and of the pending address check.
- WireMock tests (`NominatimWireMockTest`, `OsrmWireMockTest`, `GeoRuleWireMockTest`) run the real HTTP clients against a fake server, including unavailable service and unknown address.
- Controller and integration tests with PostgreSQL: the answers and the access rules of every endpoint, and the pending address check.

Run the backend tests:

    cd backend
    ./mvnw verify

By hand (with the `demo` profile and the real services): log in as a demo applicant and apply for an available animal with an address in Sofia (accepted). Then apply with an address far from Sofia and a municipality that is not in the list (refused, and the email with the reason is in Mailpit).

## Walks and Notifications

### What it does

- An applicant whose application is first in the queue (`YOUR_TURN`) books an introductory walk with the animal. The system offers the free slots for the next 14 days (weekends are skipped).
- A slot is free when it is inside the working hours and in the future, the animal has no other walk at that time, and the number of walks at that time is less than the number of staff.
- Booking is atomic. The database has unique indexes (animal and start time, applicant and start time, one booked walk per application), so when two applicants take the same slot at the same moment only one succeeds and the other gets `WALK_SLOT_TAKEN`.
- After a successful booking the application becomes `WALK_SCHEDULED`. Cancelling a walk frees the slot at once and returns the application to `YOUR_TURN`. A walk is also cancelled automatically when its application is rejected, withdrawn or expired.
- Staff see the daily schedule of walks in the admin panel. The admin sets the working hours, the length of a walk and the number of staff (Settings page). Changes apply to the next bookings; walks that are already booked do not change.
- Emails are never sent inside the request. A listener saves the email in the `email_outbox` table after the walk is committed. `OutboxProcessor` sends it every 30 seconds through Brevo (or Mailpit in development) and retries a failed email up to 5 times, waiting 30 s, 60 s, 120 s and 240 s. A failed email never undoes a booking.
- Every module that sends an email (walks, queue, applications, registration) uses the same `NotificationService`.
- Times in the API are in UTC; the working hours are local shelter time (Europe/Sofia).

### Endpoints

| Method and address | Role | Purpose |
|---|---|---|
| `GET /api/walks/slots?animalId=` | APPLICANT | free slots for the next 14 days |
| `POST /api/walks` | APPLICANT | book a walk |
| `GET /api/walks/my` | APPLICANT | my walks |
| `DELETE /api/walks/{id}` | APPLICANT | cancel a walk |
| `GET /api/admin/walks?date=` | STAFF / ADMIN | daily schedule of booked walks |
| `GET /api/admin/walk-settings` | ADMIN | read the walk settings |
| `PUT /api/admin/walk-settings` | ADMIN | change the walk settings |

Request and response details and all error codes (`WALK_...`): `docs/api/walks.md`.

### Emails

| Template | When |
|---|---|
| `WALK_BOOKED` | a walk is booked |
| `WALK_CANCELLED` | a walk is cancelled by the applicant |

Email statuses in the outbox: `PENDING`, `SENT`, `FAILED`. Which sender is used depends on `SPRING_PROFILES_ACTIVE` (see Environment variables): `dev` sends to Mailpit (http://localhost:8025), `brevo` sends real emails through the Brevo API and needs `BREVO_API_KEY`. The key is set only in `.env`, never in the code.

### Implementation

The main backend components are:

- `WalkController`, `AdminWalkController`, `AdminWalkSettingsController` - the REST endpoints.
- `WalkBookingService` - booking and cancelling, all checks in one transaction.
- `WalkSlotService` and `SlotCalculator` - free slots; `SlotCalculator` has no database access and gets the clock from outside, so it is easy to test.
- `WalkReleaseListener` - cancels the booked walk when its application is rejected, withdrawn or expired.
- `WalkEmailListener` - after the commit, asks `NotificationService` to send the walk emails.
- `OutboxNotificationService`, `OutboxProcessor`, `EmailOutbox` - the outbox and the retries.
- `BrevoNotificationService`, `SmtpNotificationService`, `EmailTemplateRenderer` - sending and the email texts.

Diagrams in `docs/diagrams/`: `walk-booking-sequence.puml` (booking), `walks-components.puml` (components), `walk-status.puml` (walk statuses), `email-outbox-status.puml` (outbox statuses and retries).

### How it is tested

Backend tests can be run with:

    cd backend
    ./mvnw test

The tests that use the database need Docker Desktop running (`docker compose up -d db`).

- `SlotCalculatorTest`, `WalkSlotServiceTest`: free slots, weekends, working hours, staff limit.
- `WalkBookingServiceTest`, `WalkBookingConcurrencyTest`: every booking error, and two applicants booking the same slot at once.
- `WalkControllerTest`, `StaffWalkQueryServiceTest`, `AdminWalkSettingsControllerTest`, `AccessRulesTest`: the endpoints and who may call them.
- `WalkReleaseListenerTest`, `WalkEmailListenerTest`, `EmailUnavailableBookingTest`: automatic cancelling, and a booking that still succeeds when email is down.
- `OutboxNotificationServiceTest`, `OutboxProcessorTest`, `BrevoNotificationServiceTest`, `EmailTemplateRendererTest`: the outbox, the retries and Brevo.

Manual verification:

1. Log in as an applicant whose application is `YOUR_TURN` and open the walk calendar: only free hours of the next 14 days are offered.
2. Book a slot and check the confirmation email in Mailpit (http://localhost:8025).
3. Log in as staff and open the schedule in the admin panel: the walk is listed on its day.
4. Cancel the walk: the slot is free again and the application is `YOUR_TURN`.
5. As admin change the slot length in Settings: the calendar shows the new slots; booked walks stay as they are.

