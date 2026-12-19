# Demo scenario (С1–С5)

Steps for showing the five main scenarios in the Docker environment. Each scenario says who logs in, what to click and what should happen.

## 1. Start the demo environment

From a clean clone:

    cp .env.example .env

`.env.example` already has `SPRING_PROFILES_ACTIVE=dev,demo`: `dev` sends the emails to Mailpit, `demo` creates the demo accounts, animals and applications. An older `.env` may have only `dev`, so check this line. Then:

    docker compose up --build

- Site: http://localhost
- Emails: http://localhost:8025 (Mailpit)

The backend log shows lines `Demo data: created ...` on the first start. On later starts nothing is created again.

To start over with fresh data: `docker compose down -v`, then `docker compose up --build` again.

## 2. Demo accounts

| Role | Email | Password |
|---|---|---|
| Admin | admin@example.com | Admin1234 |
| Staff | staff@example.com | Staff1234 |
| Applicant | maria@example.com | Maria1234 |
| Applicant | georgi@example.com | Georgi1234 |
| Applicant | elena@example.com | Elena1234 |

Мария and Елена live in Sofia (Столична), Георги in Божурище.

## 3. Demo data

27 animals, each with a photo, so the catalog has two pages. Мишо is a draft and is not in the catalog. Бауи is reserved, Пухчо is adopted.

Applications at the start:

| Animal | Applicant | Status |
|---|---|---|
| Мира | Мария | Your turn (48 hours to book a walk) |
| Мира | Георги | Waiting, 2nd |
| Мира | Елена | Waiting, 3rd |
| Скуби | Георги | Walk booked for the next working day at 11:00 |
| Скуби | Елена | Waiting, 2nd |
| Бауи | Мария | Approved |
| Пухчо | Елена | Completed |
| Луна | Георги | Rejected |
| Луна | Мария | Withdrawn |
| Белинда | Елена | Expired |

Shelter settings: walks on weekdays 09:00–17:00, 60-minute slots, 2 staff members. Applications are accepted up to 50 km from the shelter or from the allowed municipalities.

`.env.example` uses the real services (`GEOCODING_PROVIDER=nominatim`, `ROUTING_PROVIDER=osrm`, needs internet), so the distance rule is shown with real distances: an address far from Sofia is rejected, an address near the shelter is accepted. Without internet set both to `fake` in `.env`; then every address is placed in the centre of Sofia and passes the distance rule. An older `.env` may still have `fake`, so check these two lines.

## С1. Catalog and animal details

Who: a visitor, no login.

1. Open http://localhost/animals.
2. Filter by species (dog / cat), age and size. The list changes with every filter.
3. Open an animal, for example Мира.
4. The page shows the photos, age, size, vaccination and neutering, medical notes and the home requirements (yard, experience and so on).

Expected: the catalog shows only animals that can be adopted. Мишо (draft), Бауи (reserved) and Пухчо (adopted) are not in the list. The details of Бауи and Пухчо still open by address, for example http://localhost/animals/7.

## С2. Submitting an application

Who: Мария (maria@example.com).

1. Log in and open Чарли (no special requirements).
2. Click "Кандидатствай за осиновяване" and fill in the address and the questionnaire.
3. Submit.

Expected:
- The application is accepted. Nobody else waits for Чарли, so it is 1st and goes straight to "Ваш ред е".
- An email with the application number and position arrives in Mailpit.
- The application is in "Моите заявления" (http://localhost/applications/my).

Rejections to show (each gives a clear reason):
- Мария applies for Мира again: she already has an active application for this animal.
- Мария now has 3 active applications (Мира, Бауи, Чарли). A 4th one, for Тигра, is refused because of the limit of 3.
- Елена applies for Рекс (needs a yard and experience) with "apartment" and "no experience" in the questionnaire: refused because the requirements are not met.

## С3. "Your turn" and booking a walk

Who: Мария.

1. Open "Моите заявления". The application for Мира is "Ваш ред е" with the deadline (48 hours).
2. Open the walk calendar (http://localhost/walks/book). Free slots for the next 14 days are shown.
3. Pick a slot and book it.

Expected:
- The application becomes "Записана среща" and the walk is in "Моите разходки" (http://localhost/walks/my).
- A confirmation email arrives in Mailpit.
- Log in as Георги: he is 2nd for Мира and cannot book a walk for her.

## С4. The next candidate moves up

Who: Мария, then Георги.

**Withdrawal**
1. As Мария, open "Моите заявления" and click "Оттегли заявката" on Мира.
2. Her walk is cancelled and the slot is free again.
3. Log in as Георги: his application for Мира is now "Ваш ред е" and he has an email in Mailpit. Елена moved to 2nd.

**Rejection by staff** works the same way: staff rejects the first candidate with a reason (see С5) and the next one moves up.

**48-hour expiry.** To avoid waiting 48 hours, move the deadline to now:

    docker compose exec db psql -U happytails -d happytails -c "UPDATE applications SET turn_deadline = now() WHERE status = 'YOUR_TURN';"

Within a minute the application becomes "Изтекло", the applicant gets an email and the next candidate gets "Ваш ред е".

## С5. Staff decision and handover

Who: staff (staff@example.com).

1. Log in. The admin start page lists what waits for the staff: Георги's application is under "След разходка".
2. Click "Виж данните" to read the application, or open "Заявления" and choose Скуби to see the whole queue.
3. After the walk, click "Одобри кандидата" on Георги's application (on the start page or in "Заявления").
4. Expected: the application is "Одобрено", Скуби becomes reserved, Георги gets an email.
5. When the animal is handed over, click "Потвърди предаването".
6. Expected: the application is "Приключено", Скуби is adopted and appears on the "Карта" (map of adopted animals) in the admin panel.

To reject instead: click "Откажи" and enter a reason. The applicant sees the reason in "Моите заявления" and gets an email.

## Other things to show

- Admin (admin@example.com): "Служители" to create a staff account, "Настройки" for walk hours, slot length, staff count and the distance rule.
- Staff: "Разходки" shows the walks for the day.
- Roles: an applicant who opens http://localhost/admin is not let in; the API answers 403 (see the Postman collection in `postman/`).