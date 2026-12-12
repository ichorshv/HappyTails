# HappyTails – Queue & Status API Contract

## 1. Overview

This document describes the REST API contract for the
Queue & Status Management module (Member 4).

Base path: `/api`

All endpoints require authentication.

The Queue module manages application statuses, queue
positions, withdrawals and staff decisions.

This document defines the API contract for queue and status management.
Implemented endpoints are documented alongside planned integrations.

## 2. Application Statuses

Possible values:

- SUBMITTED
- WAITING
- YOUR_TURN
- WALK_SCHEDULED
- APPROVED
- COMPLETED
- REJECTED
- WITHDRAWN
- EXPIRED

## 3. GET /api/applications/my

**Purpose:** Retrieve the authenticated user's applications,
including their current status and queue position.

**Method:** GET

**Role:** APPLICANT

**Request:** No request body.

**Response: 200 OK**

```json
[
  {
    "id": 15,
    "animalId": 7,
    "status": "WAITING",
    "queuePosition": 2,
    "deadline": null
  },
  {
    "id": 18,
    "animalId": 9,
    "status": "YOUR_TURN",
    "queuePosition": 1,
    "deadline": "2026-11-11T14:00:00Z"
  }
]
```

**Errors:**

| Code | Meaning                              |
| ---- | ------------------------------------ |
| 401  | User is not authenticated            |
| 403  | User does not have the required role |

**Integration note:**

This endpoint belongs to the Applications module (Member 3).
The Queue module provides queue position and status information.
No duplicate controller should be created.

## 4. GET /api/applications/{id}/status

**Purpose:** Retrieve the status and queue position of
a specific application.

**Method:** GET

**Role:** APPLICANT (owner), STAFF, ADMIN

**Path parameter:** `id` – Application ID.

**Request:** No request body.

**Response: 200 OK**

```json
{
  "applicationId": 15,
  "status": "WAITING",
  "queuePosition": 2,
  "deadline": null
}
```

**Errors:**

| Code | Meaning                                      |
| ---- | -------------------------------------------- |
| 400  | Invalid application ID                       |
| 401  | User is not authenticated                    |
| 403  | User is not allowed to view this application |
| 404  | Application not found                        |

## 5. POST /api/applications/{id}/withdraw

**Purpose:** Withdraw an adoption application.

**Method:** POST

**Role:** APPLICANT (owner)

**Path parameter:** `id` – Application ID.

**Request:** No request body.

**Response: 200 OK**

```json
{
  "applicationId": 15,
  "status": "WITHDRAWN",
  "message": "Application withdrawn successfully."
}
```

**Errors:**

| Code | Meaning                                           |
| ---- | ------------------------------------------------- |
| 400  | Invalid application ID                            |
| 401  | User is not authenticated                         |
| 403  | User is not the application owner                 |
| 404  | Application not found                             |
| 409  | Withdrawal is not allowed from the current status |

**Business rules:**

- Only the application owner can withdraw it.
- Withdrawal is allowed from WAITING, YOUR_TURN,
  WALK_SCHEDULED and APPROVED.
- WITHDRAWN is a terminal status.
- If the withdrawn application was first in the queue,
  the next eligible applicant is promoted.
- If the application was APPROVED, the animal becomes
  AVAILABLE again and the queue resumes.

## 6. POST /api/staff/applications/{id}/decision

**Purpose:** Approve or reject an adoption application.

**Method:** POST

**Role:** STAFF, ADMIN

**Path parameter:** `id` – Application ID.

**Request body:**

```json
{
  "decision": "APPROVE",
  "reason": "Applicant meets adoption requirements."
}
```

Allowed decision values:

- APPROVE
- REJECT

**Response: 200 OK**

```json
{
  "applicationId": 15,
  "status": "APPROVED",
  "message": "Application approved successfully."
}
```

For REJECT, the resulting status is REJECTED.

**Errors:**

| Code | Meaning                                            |
| ---- | -------------------------------------------------- |
| 400  | Invalid request or decision                        |
| 401  | User is not authenticated                          |
| 403  | User does not have STAFF or ADMIN role             |
| 404  | Application not found                              |
| 409  | Decision is not allowed from the current status    |
| 422  | Application does not satisfy business requirements |

**Business rules:**

- APPROVE is allowed from WALK_SCHEDULED.
- REJECT is allowed from WAITING, YOUR_TURN and WALK_SCHEDULED.
- When approved, the animal becomes RESERVED.
- Other applications for the same animal remain WAITING
  until adoption is completed. Their applicants get the
  ANIMAL_RESERVED email: they stay in the queue as a reserve.



## 7. POST /api/staff/applications/{id}/complete

**Purpose:** Complete an approved adoption and mark the animal as adopted.

**Method:** POST

**Role:** STAFF, ADMIN

**Path parameter:** `id` – Application ID.

**Request:** No request body.

**Response: 204 No Content**

The response does not contain a JSON body.

**Errors:**

| Code | Meaning |
| ---- | ------- |
| 400 | Invalid application ID |
| 401 | User is not authenticated |
| 403 | User does not have STAFF or ADMIN role |
| 404 | Application not found |
| 409 | Application cannot be completed from its current status |

**Business rules:**

- COMPLETE is allowed only from APPROVED.
- The application status changes to COMPLETED.
- The animal status changes from RESERVED to ADOPTED.
- COMPLETED is a terminal application status.
- The status transition and animal update must succeed together.
- Other SUBMITTED and WAITING applications for the same animal become
  REJECTED with the reason "Животното беше осиновено от друг кандидат."
  and their applicants get the APPLICATION_REJECTED email.




## 7.1 GET /api/staff/applications/animals

**Purpose:** Animals that have at least one application in progress, for the staff queue screen.

**Role:** STAFF, ADMIN

**Response: 200 OK** – sorted by name.

```json
[
  { "animalId": 1, "name": "Мира", "species": "DOG", "status": "AVAILABLE", "activeApplications": 2 }
]
```

"In progress" means SUBMITTED, WAITING, YOUR_TURN, WALK_SCHEDULED or APPROVED.

**Errors:** 401 not authenticated, 403 not STAFF or ADMIN.

## 7.2 GET /api/staff/applications?animalId={id}

**Purpose:** The queue of one animal: all its applications in the order they were submitted.

**Role:** STAFF, ADMIN

**Response: 200 OK**

```json
[
  {
    "id": 7,
    "position": 1,
    "applicantId": 12,
    "applicantName": "Ана Петрова",
    "applicantEmail": "ana@example.com",
    "status": "WALK_SCHEDULED",
    "city": "София",
    "municipality": "Столична",
    "distanceKm": 8.4,
    "submittedAt": "2026-11-20T10:00:00Z",
    "turnDeadline": null,
    "rejectionReason": null,
    "actions": ["APPROVE", "REJECT"]
  }
]
```

- `position` – place in the queue (1 is first); `null` for finished applications.
- `actions` – what the staff can do now, from the allowed status transitions:
  `APPROVE` (only from WALK_SCHEDULED), `REJECT` (before approval), `COMPLETE` (only from APPROVED).
  The screen shows only these buttons; the decision endpoints above still check the status.

**Errors:**

| Code | Meaning |
| ---- | ------- |
| 400 | `animalId` missing or not a number |
| 401 | User is not authenticated |
| 403 | User does not have STAFF or ADMIN role |
| 404 | `ANIMAL_NOT_FOUND` – the animal does not exist |




## 8. Common Error Response

All errors should follow a consistent JSON format.

Example:

```json
{
  "status": 409,
  "code": "APPLICATION_INVALID_STATUS_TRANSITION",
  "message": "Invalid application status transition.",
  "details": []
}
```

## 9. Integration Notes

- Member 3 owns application submission and validation.
- Member 4 owns queue ordering and status transitions.
- Member 5 owns walk scheduling.
- Member 1 owns authentication and authorization.
- Member 2 owns animal status updates.

The Queue module exposes QueueService for internal
communication between backend modules.

The REST API should not duplicate functionality
already owned by other modules.


## 10. Implementation Status

**Implemented:**

- GET /api/applications/{id}/status
- POST /api/applications/{id}/withdraw
- POST /api/staff/applications/{id}/decision
- POST /api/staff/applications/{id}/complete
- GET /api/staff/applications/animals
- GET /api/staff/applications?animalId={id}
- Application status transition validation
- Queue position calculation
- Automatic queue advancement and expiration
- Animal status updates during adoption decisions
- Role-based access control and application ownership checks

**Planned / owned by another module:**

- GET /api/applications/my – Applications module (Member 3)

The implemented functionality is covered by unit and integration tests.
