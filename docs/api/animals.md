# API – Animals and Catalog (Member 2)

Errors use the common format described in `docs/api/applications.md` (`status`, `code`, `message`, `details`). Error codes of this area start with `ANIMAL_`.

## Values

| Field | Values |
|---|---|
| `species` | `DOG`, `CAT` |
| `sex` | `MALE`, `FEMALE` (can be `null` when unknown) |
| `size` | `SMALL`, `MEDIUM`, `LARGE` |
| `status` | `DRAFT`, `AVAILABLE`, `RESERVED`, `ADOPTED` |
| `requirements` | `YARD`, `NO_CATS`, `NO_DOGS`, `NO_SMALL_CHILDREN`, `EXPERIENCE` |
| `age` (catalog filter only) | `PUPPY` (0–11 months), `YOUNG` (12–35 months), `ADULT` (36+ months) |

The frontend translates these codes into Bulgarian labels.

A new animal is always `DRAFT`. It becomes `AVAILABLE` when staff publish it, and staff can hide it again (back to `DRAFT`) while nobody is applying for it. `RESERVED` and `ADOPTED` are set only by the queue service (Member 4) through `AnimalStatusService` – there is no REST endpoint for them.

## 1. Catalog

`GET /api/animals?species=DOG&age=PUPPY&size=SMALL&page=0` · role: **everyone** (no login)

Returns only animals with status `AVAILABLE`, newest first. All filters are optional and can be combined. Pages start at `0` and always have 12 animals (the page size is fixed, because `size` is the animal size filter).



### Response `200 OK`

```json
{
  "content": [
    {
      "id": 6,
      "name": "Базил",
      "species": "DOG",
      "sex": "MALE",
      "ageMonths": 4,
      "size": "SMALL",
      "vaccinated": true,
      "neutered": false,
      "photoUrl": null
    }
  ],
  "page": 0,
  "totalElements": 7,
  "totalPages": 1
}
```

- `photoUrl` – the first photo of the animal, or `null` if it has none (see section 8).

| Status | When | Code |
|---|---|---|
| `200 OK` | Animals returned (the list can be empty) | – |
| `400 Bad Request` | A filter has an unknown value or `page` is negative | `VALIDATION_ERROR` |

## 2. Animal details

`GET /api/animals/{id}` · role: **everyone** (no login)

Works for animals with status `AVAILABLE`, `RESERVED` and `ADOPTED`, so the link in the Facebook post keeps working after the animal finds a home. A `DRAFT` animal is not public and returns `404`.

### Response `200 OK`

```json
{
  "id": 5,
  "name": "Джак Спароу",
  "species": "DOG",
  "sex": "MALE",
  "ageMonths": 3,
  "size": "MEDIUM",
  "description": "Весело и любопитно кученце, което учи бързо.",
  "vaccinated": true,
  "neutered": false,
  "medicalNotes": "Липсва му едното око и има къса опашка.",
  "requirements": [],
  "status": "AVAILABLE",
  "photos": [],
  "queueSize": 2
}
```

- `sex` – can be `null`.
- `medicalNotes` – can be `null`.
- `photos` – list of photo URLs in display order (see section 8).
- `queueSize` – how many applicants hold a place in the queue of the animal (applications in status `WAITING`, `YOUR_TURN` or `WALK_SCHEDULED`).

| Status | When | Code |
|---|---|---|
| `200 OK` | The animal is public | – |
| `404 Not Found` | The animal does not exist or is a draft | `ANIMAL_NOT_FOUND` |

## 3. All animals (staff)

`GET /api/admin/animals?status=DRAFT&page=0` · role: **STAFF**, **ADMIN**

Returns animals with any status, newest first, 12 per page. `status` is optional.

### Response `200 OK`

Same structure as the catalog, with `status` added to every animal.

| Status | When | Code |
|---|---|---|
| `200 OK` | Animals returned | – |
| `400 Bad Request` | Unknown `status` or negative `page` | `VALIDATION_ERROR` |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |

## 4. One animal (staff)

`GET /api/admin/animals/{id}` · role: **STAFF**, **ADMIN**

Same response as the public details (section 2), but also works for `DRAFT`. Used by the edit form.

| Status | When | Code |
|---|---|---|
| `200 OK` | Animal returned | – |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |

## 5. Create an animal

`POST /api/admin/animals` · role: **STAFF**, **ADMIN**

### Request body

```json
{
  "name": "Рекс",
  "species": "DOG",
  "sex": "MALE",
  "ageMonths": 24,
  "size": "MEDIUM",
  "description": "Спокойно и дружелюбно куче.",
  "vaccinated": true,
  "neutered": true,
  "medicalNotes": null,
  "requirements": ["YARD", "NO_CATS"]
}
```

- `name` – required, up to 100 characters.
- `species`, `size` – required.
- `sex` – optional (`MALE` or `FEMALE`).
- `ageMonths` – required, 0 or more.
- `description` – required.
- `vaccinated`, `neutered` – required.
- `medicalNotes` – optional, up to 1000 characters.
- `requirements` – optional, empty list when the animal has none; each value at most once.

The status is not sent: a new animal is always `DRAFT` and is not shown in the catalog.

| Status | When | Body / code |
|---|---|---|
| `201 Created` | The animal is created | Same as the details (section 2), with `"status": "DRAFT"` |
| `400 Bad Request` | A required field is missing or a value is invalid | `VALIDATION_ERROR`, `details` lists the fields |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |

## 6. Edit an animal

`PUT /api/admin/animals/{id}` · role: **STAFF**, **ADMIN**

The request body and the validation are the same as in section 5. All fields are replaced. The status does not change.

| Status | When | Body / code |
|---|---|---|
| `200 OK` | The animal is updated | Same as the details (section 2) |
| `400 Bad Request` | A required field is missing or a value is invalid | `VALIDATION_ERROR` |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |

## 7. Publish an animal

`POST /api/admin/animals/{id}/publish` · role: **STAFF**, **ADMIN**

Changes the status from `DRAFT` to `AVAILABLE`. The animal appears in the catalog and the Facebook post is published (after the change is saved – if Facebook is unavailable, the status still changes and the post is retried later).

No request body.

| Status | When | Body / code |
|---|---|---|
| `200 OK` | The animal is published | Same as the details (section 2), with `"status": "AVAILABLE"` |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |
| `409 Conflict` | The animal is not a draft | `ANIMAL_NOT_DRAFT` |

### 7.1 Hide an animal from the catalog

`POST /api/admin/animals/{id}/unpublish` · role: **STAFF**, **ADMIN**

Changes the status from `AVAILABLE` back to `DRAFT`. The animal disappears from the catalog and its public page answers `404`; the data and the photos stay, and the animal can be published again. The Facebook post is deleted, so it does not lead to a page that is gone; publishing the animal again makes a new post (if Facebook is unavailable, the deletion is retried later). Hiding is refused while an application for the animal is in progress (`SUBMITTED`, `WAITING`, `YOUR_TURN`, `WALK_SCHEDULED` or `APPROVED`), so nobody waits in a queue of an animal they cannot see.

No request body.

| Status | When | Body / code |
|---|---|---|
| `200 OK` | The animal is hidden | Same as the details (section 2), with `"status": "DRAFT"` |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |
| `409 Conflict` | The animal is not `AVAILABLE` (a draft, reserved or adopted) | `ANIMAL_NOT_AVAILABLE` |
| `409 Conflict` | There are applications in progress | `ANIMAL_HAS_ACTIVE_APPLICATIONS` |

### 7.2 Delete a draft

`DELETE /api/admin/animals/{id}` · role: **STAFF**, **ADMIN**

Deletes a draft for good: the animal, its requirements and all its photos (the records and the files). Only a draft can be deleted: an animal in the catalog must be hidden first (section 7.1). An animal with any application, even a finished one, cannot be deleted, so the history of the applications stays. If the animal was published before, its Facebook post was already deleted when it was hidden.

No request body.

| Status | When | Body / code |
|---|---|---|
| `204 No Content` | The draft is deleted | – |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |
| `409 Conflict` | The animal is not a draft | `ANIMAL_NOT_DRAFT` |
| `409 Conflict` | There are applications for the animal | `ANIMAL_HAS_APPLICATIONS` |

## 8. Photos

The photo files are stored on disk in the folder `animals.photos.dir` (environment variable `PHOTOS_DIR`, default `uploads/animal-photos`). The database keeps only the file name. Allowed formats: JPEG, PNG and WebP – recognised by the first bytes of the file, not by its name. Up to 5 MB per photo and up to 10 photos per animal. The first photo is the main one: it is the `photoUrl` in the catalog.

### 8.1 Upload photos

`POST /api/admin/animals/{id}/photos` · role: **STAFF**, **ADMIN** · `multipart/form-data`

One or more files in the field `files`. All files are checked first: either all of them are saved or none.

Response `201 Created`:

```json
[
  { "id": 15, "url": "/api/animals/1/photos/15" }
]
```

| Status | When | Body / code |
|---|---|---|
| `201 Created` | The photos are saved | The list above |
| `400 Bad Request` | No files are sent | `VALIDATION_ERROR` |
| `400 Bad Request` | A file is larger than 5 MB | `ANIMAL_PHOTO_TOO_LARGE` |
| `400 Bad Request` | A file is not JPEG, PNG or WebP | `ANIMAL_PHOTO_INVALID_TYPE` |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | The animal does not exist | `ANIMAL_NOT_FOUND` |
| `422 Unprocessable Content` | The animal would have more than 10 photos | `ANIMAL_PHOTO_LIMIT_REACHED` |

### 8.2 Show a photo

`GET /api/animals/{id}/photos/{photoId}` · public

Returns the image itself (`image/jpeg`, `image/png` or `image/webp`), cached for 1 day. The frontend uses the URL directly: `<img src="/api/animals/1/photos/15">`.

| Status | When | Body / code |
|---|---|---|
| `200 OK` | The photo exists | The image |
| `404 Not Found` | No such photo for this animal | `ANIMAL_PHOTO_NOT_FOUND` |

### 8.3 Delete a photo

`DELETE /api/admin/animals/{id}/photos/{photoId}` · role: **STAFF**, **ADMIN**

Deletes the record and the file.

| Status | When | Body / code |
|---|---|---|
| `204 No Content` | The photo is deleted | – |
| `401` / `403` | Not logged in / not staff | `UNAUTHORIZED` / `FORBIDDEN` |
| `404 Not Found` | No such photo for this animal | `ANIMAL_PHOTO_NOT_FOUND` |

## Interfaces for other areas

These are Java classes in the package service (and the repository), not REST endpoints. The enums are in enums.

- `AnimalRepository` and `AnimalCatalogService` – read an animal's name, status and requirements. Used by Applications (Member 3, requirements rule), Queue (Member 4) and the adopted animals map.
- `AnimalStatusService` – `markReserved(animalId)`, `markAdopted(animalId)`, `markAvailable(animalId)` (when an approved adoption falls through). Used only by Queue (Member 4).
- `AnimalStatusService.publish(animalId)` – used by the publish endpoint (section 7).
- Event `AnimalStatusChanged` (animal id, old status, new status) – published after the change is saved. Used by the Facebook publisher (Member 2). On `AVAILABLE` it publishes the post, on `RESERVED` and `ADOPTED` it updates the same post, on `DRAFT` (hidden from the catalog) it deletes the post; see `docs/diagrams/facebook-post-sequence.puml`.