# Final demo script

PET-55. This is the script for the final demonstration. It builds on the [21 December workflow demo](../meetings/2026-12-21-workflow-demo.md), which had one Applicant account and could not show what happens to a competing application. Following decision D10 of the [21 December client meeting](../meetings/2026-12-21-client-meeting.md#simulated-decisions-and-follow-up), this demo uses **two Applicants**. All animals and accounts are synthetic.

| Part | Shows | How |
| --- | --- | --- |
| [A. Luna](#a-luna-two-applicants-one-placement) | The whole workflow with two competing applicants, one placement, and the refusals that protect it | Swagger UI |
| [B. Milo](#b-milo-failed-home-check-then-rejection) | A failed home check blocks approval, and Staff reject with a reason | Swagger UI |
| [C. Bella](#c-bella-two-finalizations-at-the-same-time) | Two finalizations at the same time: exactly one succeeds | [`rehearse.sh`](rehearse.sh), because two requests can't be sent at once by hand |

If time is short, show part A and then run `rehearse.sh`, which covers B and C as well.

## Setup

Run the commands in Git Bash on Windows, or in a terminal on macOS or Linux, from the repository root.

1. Start a clean stack:

   | Version | Command | App |
   | --- | --- | --- |
   | The release (for the final demo) | `scripts/deploy-test.sh 1.0.0` (see the [deployment guide](../deployment.md)) | http://localhost:8180 |
   | The current source | `docker compose -p pet-demo up -d --build` | http://localhost:8080 |

   The release image is private, so Docker needs a login to `ghcr.io` to download it. Without the login, build the same version from its tag first:

   ```
   git worktree add ../pet-adoption-v1.0.0 v1.0.0
   docker build -t pet-adoption:1.0.0 ../pet-adoption-v1.0.0
   APP_IMAGE=pet-adoption scripts/deploy-test.sh 1.0.0
   ```

2. Wait until `/actuator/health` returns `{"status":"UP"}`: `scripts/smoke-test.sh <app address>`.
3. Add the second Applicant. For the release, use `-p pet-adoption-test` instead of `-p pet-demo`:

   ```
   docker compose -p pet-demo exec -T db psql -U petadoption -d petadoption < docs/demo/seed-second-applicant.sql
   ```

   The account is demo data, not part of the product, so it is not a Flyway migration.
4. Open `/swagger-ui.html`. To switch user, press **Authorize**, then **Logout**, and log in again.

   | Username | Password | Role in the demo |
   | --- | --- | --- |
   | `applicant` | `applicant` | Applicant A |
   | `applicant-b` | `applicant` (not the username) | Applicant B |
   | `staff` | `staff` | Shelter staff |
   | `manager` | `manager` | Shelter manager |

5. Afterwards, remove the stack **and its data**: `docker compose -p pet-demo down -v` (or `-p pet-adoption-test`).

The ids in the script are the ones a clean database gives. `rehearse.sh` creates records too, so after a rehearsal, start again from a clean stack before you present.

## Script

### A. Luna: two applicants, one placement

| Step | User | Request | Body | Expected result | Shows |
| --- | --- | --- | --- | --- | --- |
| 1 | staff | `POST /api/animals` | `{"name":"Luna","species":"DOG","breed":"Mixed","age":3,"description":"Calm, good with children"}` | `201`, `AVAILABLE` | FR-01 |
| 2 | staff | `POST /api/animals` | `{"name":"Milo","species":"CAT","breed":"Tabby","age":2,"description":"Indoor cat"}` | `201`, `AVAILABLE` | FR-01 |
| 3 | applicant | `GET /api/animals` | | `200`, Luna and Milo | FR-01 |
| 4 | applicant | `POST /api/applications` | `{"animalId":1}` | `201`, application 1, `SUBMITTED` | FR-03 |
| 5 | applicant-b | `POST /api/applications` | `{"animalId":1}` | `201`, application 2, `SUBMITTED`: two people can apply for the same animal | FR-03 |
| 6 | applicant | `POST /api/applications` | `{"animalId":1}` | `409` "You already have an open application for animal 1." | FR-03, DT-01 R6 |
| 7 | applicant-b | `GET /api/applications/1` | | `404`: B can't see A's application, or even that it exists | NFR-01 |
| 8 | staff | `POST /api/applications/1/review` | | `200`, `IN_REVIEW` | FR-05 |
| 9 | staff | `POST /api/applications/1/approve` | `{"reason":"Experienced dog owner"}` | `409` "A passed home check is required before approval." | FR-05, CHG-1 |
| 10 | staff | `PUT /api/applications/1/home-check` | `{"result":"PASSED","note":"Secure garden, landlord agrees"}` | `200`, still `IN_REVIEW`, with `homeCheck` | FR-11, CHG-1 |
| 11 | staff | `POST /api/applications/1/approve` | `{"reason":"Experienced dog owner, home check passed"}` | `200`, `APPROVED` | FR-05 |
| 12 | staff | `GET /api/animals/1` | | `200`, `ON_HOLD` | FR-02 |
| 13 | applicant | `GET /api/applications/1` | | `200`, `APPROVED` with the reason, but no `homeCheck` | FR-04, OQ-6 |
| 14 | staff | `POST /api/applications/2/review` | | `200`, `IN_REVIEW`: B is still in the running | FR-05 |
| 15 | staff | `POST /api/applications/1/finalize` | | `403`: only a Manager finalizes | FR-06, FR-09 |
| 16 | manager | `POST /api/applications/1/finalize` | | `200`, `FINALIZED`, `animalStatus` `ADOPTED` | FR-06 |
| 17 | applicant-b | `GET /api/applications/mine` | | `200`, application 2 is `CLOSED` with "animal placed", without anyone closing it by hand | FR-04, FR-06 |
| 18 | manager | `POST /api/applications/2/finalize` | | `409` "This animal already has a finalized application." | FR-07 |
| 19 | staff | `GET /api/applications/2/history` | | `200`, newest first: Closed (`manager`, "animal placed"), In Review (`staff`), Submitted (`applicant-b`). The refusal in step 18 is not in it | FR-08, CHG-3 |
| 20 | staff | `GET /api/animals/1/history` | | `200`, newest first: Adopted (`manager`), On Hold (`staff`, with the approval reason) | FR-08, CHG-3 |

### B. Milo: failed home check, then rejection

| Step | User | Request | Body | Expected result | Shows |
| --- | --- | --- | --- | --- | --- |
| 21 | applicant-b | `POST /api/applications` | `{"animalId":2}` | `201`, application 3, `SUBMITTED` | FR-03 |
| 22 | staff | `POST /api/applications/3/review` | | `200`, `IN_REVIEW` | FR-05 |
| 23 | staff | `PUT /api/applications/3/home-check` | `{"result":"FAILED","note":"Balcony has no net"}` | `200`, still `IN_REVIEW`: a failed check does not reject by itself | FR-11, CHG-1 |
| 24 | staff | `POST /api/applications/3/approve` | `{"reason":"Approve anyway"}` | `409` "A passed home check is required before approval." | FR-05, CHG-1 |
| 25 | staff | `POST /api/applications/3/reject` | `{"reason":"The balcony is not safe for a cat"}` | `200`, `REJECTED` with the reason | FR-05 |
| 26 | staff | `GET /api/animals/2` | | `200`, Milo is still `AVAILABLE` | FR-02 |

### C. Bella: two finalizations at the same time

Run `docs/demo/rehearse.sh <app address>`. It repeats parts A and B with new records and then does this:

| Step | User | What happens | Expected result | Shows |
| --- | --- | --- | --- | --- |
| 27–29 | staff, both applicants | Bella is created, A and B apply, and Staff approve both after a passed home check | Two `APPROVED` applications for one animal | FR-03, FR-05 |
| 30 | manager | Both finalize requests are sent at the same time | One `200` and one `409`. Either one can win | FR-07 |
| 31 | staff | Reads both applications and Bella | One `FINALIZED`, one `CLOSED` with "animal placed", Bella `ADOPTED` | FR-06, FR-07 |

## Rehearsal

`rehearse.sh` sends every request of the script, checks the status and the important parts of each answer, and stops at the first difference.

On 25 December 2026 at 13:26 (Europe/Istanbul), Claude Code ran it at Hasan's request on a clean PostgreSQL 16.15 database, with the application built from `main` at `4bef212`. All 39 checks passed ([output](2026-12-25-rehearsal.txt)). Before that, ten runs in a row on a database that already had data passed as well. In those ten runs the first request won the race in step 30 six times and the second one four times, and the PostgreSQL log had no deadlock. This also shows the one-placement rule on PostgreSQL. The automated tests use H2.

**On the release candidate.** The same day at 17:02, Claude Code repeated it with Docker Compose and the code of `v1.0.0-rc1` ([output](2026-12-25-rehearsal-rc1.txt)):

- **Swagger UI:** a script clicked through all 26 steps of parts A and B, and every status code matched.
- **`rehearse.sh`:** all 39 checks passed. Three more runs passed too, and each request won the race at least once.

**On the release.** On 26 December at 20:00, Claude Code ran `rehearse.sh` with Docker Compose on `v1.0.0` ([output](2026-12-26-rehearsal-v1.0.0.txt)). All 39 checks passed on a clean database, and three more runs passed too. The Swagger UI steps were not repeated, because the application code of `v1.0.0` is the same as that of `v1.0.0-rc1`.

**Limits:** both images were built from the source of their tag, not pulled from the registry. No person has presented the script yet.

## Before the final demo

- [x] The critical defect [D-04](../defects.md#d-04-a-failed-deployment-can-be-reported-as-deployed) is fixed and the release candidate `v1.0.0-rc1` is out (PET-52).
- [x] The script ran end to end on the code of the release candidate, with Docker and in Swagger UI.
- [x] `v1.0.0` is out (PET-54), and `rehearse.sh` passes on its code with Docker.
- [ ] The person who presents has done parts A and B once by hand.
- [ ] The team has agreed who presents which part.
- [ ] Each member has signed the [defense preparation](defense-preparation.md#sign-off).
- [ ] On the day: `rehearse.sh` passes against `v1.0.0` on the computer used for the demo, and the demo then starts from a clean stack.

## Questions the demo may raise

| Question | Short answer | Evidence |
| --- | --- | --- |
| How do you prevent two placements for one animal? | Finalization locks the animal first and then its applications, so the second request waits and is refused. A database constraint allows only one Finalized application per animal, even if the code is wrong. | [Architecture, D1](../architecture.md), `V8__enforce_one_finalization_and_record_rejections.sql`, [PET-45](../tdd/pet-45-second-finalization.md) |
| Where is the refused finalization of step 18? | In its own audit table, `finalization_rejection`. The status history holds only changes that happened. No endpoint shows the audit table. | [SRS, FR-08 and FS-02](../SRS.md) |
| Which requirement changed after it was built? | CHG-1: approval now needs a passed home check (steps 9, 10 and 24). CHG-3 added the username to the history (steps 19 and 20). | [Change log](../requirements-change-log.md) |
| Why does B get `404` and not `403` in step 7? | A `403` would tell B that the application exists. | [SRS, NFR-01](../SRS.md) |
| Were the client and the reviews real? | No. The client meetings were simulated, and the records say so. | [Meetings](../meetings/), [reviews](../reviews/) |
| How was AI used? | It is logged for each card, with how the output was checked. | [AI assistance log](../ai-assistance.md) |
