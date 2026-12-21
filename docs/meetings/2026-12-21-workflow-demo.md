# Workflow demo script, 21 December 2026

PET-63. This is the script for the workflow demo in the [client meeting on 21 December 2026](2026-12-21-client-meeting.md). It shows the integrated workflow through Swagger UI: submit → review → home check → approve or reject → finalize. The animals and accounts are synthetic.

## Setup

1. Start a clean stack from `main`: `docker compose -p pet-demo up -d --build`. The project name `pet-demo` keeps the demo database apart from the development one. Wait until `GET http://localhost:8080/actuator/health` returns `{"status":"UP"}`.
2. Open Swagger UI at http://localhost:8080/swagger-ui.html.
3. To switch user, press **Authorize**, then **Logout**, and log in again. The accounts are `applicant`, `staff` and `manager`, and each password is the same as the username.
4. Afterwards, remove the demo stack and its data: `docker compose -p pet-demo down -v`.

On a clean database the animals get ids 1 and 2 and the applications get ids 1 and 2, as in the script. On a database that already has data, use the ids returned by steps 1, 2, 4 and 15.

## Script

Part A shows the main flow for Luna, including the refusals that protect it. Part B shows the rejection path for Milo.

| Step | User | Request | Body | Expected result | Shows |
| --- | --- | --- | --- | --- | --- |
| **A. Luna** | | | | | |
| 1 | staff | `POST /api/animals` | `{"name":"Luna","species":"DOG","breed":"Mixed","age":3,"description":"Calm, good with children"}` | `201`, `AVAILABLE` | FR-01 |
| 2 | staff | `POST /api/animals` | `{"name":"Milo","species":"CAT","breed":"Tabby","age":2,"description":"Indoor cat"}` | `201`, `AVAILABLE` | FR-01 |
| 3 | applicant | `GET /api/animals` | | `200`, Luna and Milo, both `AVAILABLE` | FR-01 |
| 4 | applicant | `POST /api/applications` | `{"animalId":1}` | `201`, `SUBMITTED` | FR-03 |
| 5 | applicant | `POST /api/applications` | `{"animalId":1}` | `409` "You already have an open application for animal 1." | FR-03, DT-01 R6 |
| 6 | staff | `POST /api/applications/1/review` | | `200`, `IN_REVIEW` | FR-05 |
| 7 | staff | `POST /api/applications/1/approve` | `{"reason":"Experienced dog owner"}` | `409` "A passed home check is required before approval." | FR-05, CHG-1 |
| 8 | staff | `PUT /api/applications/1/home-check` | `{"result":"PASSED","note":"Secure garden, landlord agrees"}` | `200`, still `IN_REVIEW`, `homeCheck` with `recordedBy` and `recordedAt` | FR-11 |
| 9 | applicant | `POST /api/applications/1/approve` | `{"reason":"self"}` | `403` | FR-09 |
| 10 | staff | `POST /api/applications/1/approve` | `{"reason":"Experienced dog owner, home check passed"}` | `200`, `APPROVED`; `GET /api/animals/1` shows `ON_HOLD` | FR-05, FR-02 |
| 11 | staff | `POST /api/applications/1/finalize` | | `403`: only a Manager finalizes | FR-06, FR-09 |
| 12 | manager | `POST /api/applications/1/finalize` | | `200`, `FINALIZED`, `animalStatus` `ADOPTED` | FR-06 |
| 13 | manager | `POST /api/applications/1/finalize` | | `409` "This animal already has a finalized application." | FR-07 |
| 14 | applicant | `GET /api/applications/mine`, then `GET /api/applications/1/history` | | `FINALIZED` with "Adoption completed". History, newest first: Finalized (manager), Approved (staff, with reason), In Review (staff), Submitted (applicant) | FR-04, FR-08 |
| **B. Milo** | | | | | |
| 15 | applicant | `POST /api/applications` | `{"animalId":2}` | `201`, `SUBMITTED` | FR-03 |
| 16 | staff | `POST /api/applications/2/review` | | `200`, `IN_REVIEW` | FR-05 |
| 17 | staff | `POST /api/applications/2/reject` | `{"reason":"Applicant works night shifts; cat needs daily medication"}` | `200`, `REJECTED` with the reason. No home check is needed to reject | FR-05 |
| 18 | applicant | `GET /api/applications/mine` | | Milo `REJECTED` with the reason, Luna `FINALIZED`. `GET /api/animals/2` (staff): Milo is still `AVAILABLE` | FR-04 |

## Rehearsal

On 21 December 2026 at 19:25 (Europe/Istanbul), Claude Code ran every step above at Hasan's request, with the same requests through `curl`, on a clean `pet-demo` stack built from `main` at `1b8f6a7`. Every step returned the expected status and body. The stack was then reset, and the meeting demo ran all 18 steps in Swagger UI at 19:30 with the same results (see the [meeting notes](2026-12-21-client-meeting.md#workflow-demo)).

What the demo does not show, and where it is covered instead:

- **Competing applications closed with "animal placed".** The database seeds one Applicant account, and one applicant cannot have two open applications for the same animal. So a competing application can't be created through the API. NFR-01 plans a second synthetic Applicant account for the release candidate. The closure is covered by `ApplicationClosureOnFinalizationTests` (PET-44) and will be covered by the Luna end-to-end test (PET-50).
- **Concurrent finalization.** Covered by `FinalizationLockOrderConcurrencyTests` and PET-46.

Observed in the rehearsal:

- A `403` answer uses Spring's default error body (`timestamp`, `status`, `error`, `path`). It is not a problem response (RFC 9457) like the `400` and `409` answers.
- The history shows the actor as a number (`actorId`), not as a username.
