# API – Applications and Validation (Member 3)

## Common error format

All errors in the project are returned in the same format:

```json
{
  "status": 422,
  "code": "REQUIREMENT_NOT_MET",
  "message": "Животното има нужда от двор.",
  "details": []
}
```

- `status` – the HTTP status code (400, 403, 404, 409, 422…).
- `code` – a short error code the frontend uses to know what happened.
- `message` – the text shown to the user, in Bulgarian.
- `details` – extra information, e.g. which fields are missing.

## 1. Submit an application

`POST /api/applications` · role: **APPLICANT**

### Request body

```json
{
  "animalId": 12,
  "answers": {
    "housingType": "HOUSE",
    "hasYard": true,
    "hasChildrenUnder6": false,
    "hasCats": false,
    "hasDogs": true,
    "hasExperience": true,
    "hoursAlonePerDay": 4,
    "motivation": "Искаме куче, което да ни придружава на разходки."
  },
  "address": {
    "street": "ул. Витоша 10",
    "city": "София",
    "municipality": "Столична"
  }
}
```

- `housingType`: `APARTMENT` | `HOUSE`
- `hasCats` / `hasDogs` – whether cats / dogs already live in the home (regardless of which animal is being adopted).
- `hoursAlonePerDay`: a whole number from 0 to 24.
- `motivation`: required, from 10 to 500 characters.

### Responses

| Status                     | When                                                                      | Body / code                                                                |
|----------------------------|---------------------------------------------------------------------------|----------------------------------------------------------------------------|
| `201 Created`              | All rules pass                                                            | `{ "id": 15, "status": "YOUR_TURN" }` (or `WAITING` if someone is ahead)   |
| `202 Accepted`             | Geocoding service is unavailable; the address check will be retried later | `{ "id": 15, "status": "SUBMITTED" }`                                      |
| `400 Bad Request`          | The questionnaire is incomplete                                           | `VALIDATION_ERROR`, `details` lists the missing fields                     |
| `401 Unauthorized`         | Not logged in                                                             | `UNAUTHORIZED`                                                             |
| `403 Forbidden`            | Not an applicant (e.g. staff)                                             | `FORBIDDEN`                                                                |
| `404 Not Found`            | The animal does not exist or is not available for adoption                | `ANIMAL_NOT_AVAILABLE`                                                     |
| `409 Conflict`             | There is already an active application for the same animal (also when two requests arrive at the same time) | `APPLICATION_DUPLICATE`                      |
| `422 Unprocessable Entity` | The applicant already has 3 active applications                           | `APPLICATION_LIMIT_REACHED`                                                |
| `422 Unprocessable Entity` | An answer conflicts with an animal requirement                            | `REQUIREMENT_NOT_MET`                                                      |
| `422 Unprocessable Entity` | The address could not be found on the map                                 | `ADDRESS_NOT_FOUND`                                                        |
| `422 Unprocessable Entity` | The address is too far and not in an allowed municipality                 | `TOO_FAR`                                                                  |

The queue position is not returned here – it comes from the queue module (Member 4).

Missing fields are all returned together in `details` (400). Business rules are checked in this order and only the first
failed rule is returned: duplicate → limit of 3 → animal requirements → distance.

When an application is refused by a rule, because the address is not found or because it is too far, nothing is saved
and the applicant gets an email with the reason. A problem with the email never hides the refusal itself.

Two requests for the same animal at the same time cannot both succeed: a partial unique index in the database allows
only one active application per applicant and animal, and the second request gets `409 APPLICATION_DUPLICATE`.

If the geocoding service is unavailable, the application is saved as `SUBMITTED` and answered with `202`. It does not
enter the queue yet. A scheduled job checks such applications again every 5 minutes, oldest first, and stops a run when
the service is still unavailable:

- address found and close enough (see the distance rule below): the coordinates and the distance are saved and the
  application enters the queue (`YOUR_TURN` or `WAITING`);
- address not found, or too far and not in an allowed municipality: the application becomes `REJECTED`, the reason is
  saved and the applicant gets an email with the reason.

### Geocoding

The address is searched as `street, city, България` with Nominatim (OpenStreetMap). A leading «ул.» in the street is
removed first, because the search finds the street only without it. The coordinates are saved with the application.
Results are cached by address, requests are limited to one per second and carry an identifying `User-Agent`, as the
Nominatim usage policy requires.

The real service is used only when `GEOCODING_PROVIDER=nominatim`. By default (`fake`) every non-blank address gets the
same coordinates (Sofia centre), so tests and local runs never call the internet.

### Distance rule

The distance is measured from the shelter to the address. The shelter, the maximum distance and the allowed
municipalities are the settings in section 3. The shelter visits the home after the adoption, so a far address is
accepted only from an allowed municipality.

- The driving distance comes from OSRM (`/route/v1/driving`, coordinates as `longitude,latitude`). If OSRM is
  unavailable or finds no route, the straight-line (Haversine) distance is used instead, so the check never blocks an
  application. A straight line is never longer than a road, so the fallback is slightly more lenient.
- The application is accepted when the distance is at most `maxDistanceKm` **or** its municipality is in
  `allowedMunicipalities` (compared without spaces around it and without regard to letter case). Otherwise the answer is
  `422 TOO_FAR` with an explanation, and nothing is saved.
- The distance is saved with the application (`distanceKm`, section 2).

The real OSRM service is used only when `ROUTING_PROVIDER=osrm`. By default (`fake`) there is no route, so the
straight-line distance is used and tests and local runs never call the internet. The address of OSRM is set with
`ROUTING_BASE_URL` (default: the public demo server `https://router.project-osrm.org`). The public server is meant for
light use and has no availability guarantee; for real use the shelter would run its own OSRM instance.

## 2. View an application (staff)

`GET /api/admin/applications/{id}` · role: **STAFF**, **ADMIN**

### Response `200 OK`

```json
{
  "id": 15,
  "applicant": {
    "id": 7,
    "fullName": "Мария Иванова",
    "email": "maria@example.com"
  },
  "animal": {
    "id": 12,
    "name": "Рекс"
  },
  "status": "WAITING",
  "submittedAt": "2026-11-12T10:15:00Z",
  "answers": {
    "housingType": "HOUSE",
    "hasYard": true,
    "hasChildrenUnder6": false,
    "hasCats": false,
    "hasDogs": true,
    "hasExperience": true,
    "hoursAlonePerDay": 4,
    "motivation": "Искаме куче, което да ни придружава на разходки."
  },
  "address": {
    "street": "ул. Витоша 10",
    "city": "София",
    "municipality": "Столична"
  },
  "distanceKm": 12.4,
  "rejectionReason": null
}
```

| Status        | When                           | Code                         |
|---------------|--------------------------------|------------------------------|
| `401` / `403` | Not logged in / not staff      | `UNAUTHORIZED` / `FORBIDDEN` |
| `404`         | The application does not exist | `APPLICATION_NOT_FOUND`      |

## 3. Distance settings

`GET /api/admin/geo-settings` and `PUT /api/admin/geo-settings` · role: **ADMIN**

```json
{
  "shelterLat": 42.6977,
  "shelterLon": 23.3219,
  "maxDistanceKm": 50,
  "allowedMunicipalities": [
    "Столична",
    "Божурище"
  ]
}
```

| Status        | When                                    | Code                         |
|---------------|-----------------------------------------|------------------------------|
| `200 OK`      | Read / saved                            | –                            |
| `400`         | Invalid values (e.g. negative distance) | `VALIDATION_ERROR`           |
| `401` / `403` | Not logged in / not admin               | `UNAUTHORIZED` / `FORBIDDEN` |

## 4. Map of adopted animals (sprint 5)

`GET /api/admin/adopted-map` · role: **STAFF**, **ADMIN**

```json
[
  {
    "animalId": 3,
    "animalName": "Бети",
    "lat": 42.70,
    "lon": 23.32
  }
]
```

Coordinates are rounded to 2 decimal places (about 1 km), so the adopter's exact address is not shown.

## Animal requirements rule

Each requirement of the animal is checked against exactly one questionnaire answer. An application is rejected with
`422 REQUIREMENT_NOT_MET` when an answer conflicts with a requirement. Only the first unmet requirement is returned, in
the order of the table.

| Animal requirement  | Meaning                           | Checked with        | Rejected when               | Message                                              |
|---------------------|-----------------------------------|---------------------|-----------------------------|------------------------------------------------------|
| `YARD`              | needs a yard                      | `hasYard`           | `hasYard` is false          | Животното има нужда от двор.                         |
| `NO_CATS`           | does not get along with cats      | `hasCats`           | `hasCats` is true           | Животното не е подходящо за дом с котки.             |
| `NO_DOGS`           | does not get along with dogs      | `hasDogs`           | `hasDogs` is true           | Животното не е подходящо за дом с кучета.            |
| `NO_SMALL_CHILDREN` | not suitable for children under 6 | `hasChildrenUnder6` | `hasChildrenUnder6` is true | Животното не е подходящо за дом с деца под 6 години. |
| `EXPERIENCE`        | requires an experienced owner     | `hasExperience`     | `hasExperience` is false    | Животното има нужда от опитен стопанин.              |

## Known limitations

- The municipality is typed by the applicant and is not checked against the address, so the "allowed municipality"
  exception depends on what the applicant writes.
- The limit of 3 active applications is checked in the code only. The database guarantees only one active application
  per applicant and animal.