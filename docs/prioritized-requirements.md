# Prioritized adoption requirements

Scope: the course MVP tracked in [PET-20](https://hevalsogut.atlassian.net/browse/PET-20). The list is the proposed baseline for the SRS. Client decisions below came from a **simulated** shelter manager in the [PET-19 meeting record](https://github.com/hevalsogut/pet-adoption-site/pull/6/files).

MoSCoW priorities apply to the MVP: **Must** blocks acceptance, **Should** is expected unless agreed otherwise, **Could** is optional if time permits, and **Won't** is outside this release. User requirements describe what an actor must be able to do. System requirements specify behavior or quality the product must enforce.

## Functional requirements

| ID | Capability | Classification | Priority | Requirement | Acceptance criteria |
| --- | --- | --- | --- | --- | --- |
| FR-01 | Animal records (PET-7) | User / Functional | Must | Staff and Managers can create, edit, list, and view animal records. | A valid create stores name, species, breed, age, and description and starts the animal as Available. An edit is visible on reread. Filtering by a supported status returns only matching animals. An unknown ID returns 404 and invalid input returns 400 without saving. |
| FR-02 | Animal records (PET-7) | System / Functional | Must | Enforce the Available, On Hold, Adopted, and Unavailable transitions in the state model. | Each allowed transition succeeds. Each forbidden transition returns 409 and preserves the state. Staff can mark an animal Unavailable with a reason, including on a veterinarian's request. |
| FR-03 | Adoption applications (PET-8) | User / Functional | Must | An Applicant can submit for an Available animal (CR-1). | A valid request returns 201, creates a Submitted application, and records its history. A request for a non-Available animal or a second open application from the same Applicant for the same animal is rejected without creating an application. |
| FR-04 | Adoption applications (PET-8) | User / Functional | Must | An Applicant can track and withdraw their own applications. | The owner can list their applications with current status and see the closing reason for a Closed one. The owner can withdraw from a permitted state with a recorded reason. A forbidden source state returns 409, and a different Applicant cannot view or withdraw the record. |
| FR-05 | Staff review and roles (PET-9) | User / Functional | Must | Staff or a Manager can move a Submitted application to In Review and approve or reject it from In Review. Approval puts the animal On Hold (CR-2). | Valid review moves Submitted to In Review. Approval sets Approved and On Hold and records actor, time, and reason. Rejection sets Rejected and records the same details. Missing decision reasons or invalid source states are rejected without a decision being saved. *Changed by CHG-1 (SRS 1.3):* approval without a Passed home check returns 409 and saves nothing. |
| FR-06 | Placement finalization (PET-10) | User / Functional | Must | A Manager can finalize an Approved application. | A successful finalization makes the application Finalized and the animal Adopted, closes other open applications for that animal as “animal placed,” and records the changes in one transaction. Staff and Applicants cannot finalize. Applications in any state other than Approved cannot be finalized. |
| FR-07 | Placement finalization (PET-10) | System / Functional | Must | Enforce at most one Finalized application per animal, including concurrent requests (CR-3). | Given two Approved applications for the same animal, two simultaneous finalization requests yield one success and one 409. The final database state has one Finalized application and an Adopted animal. The rejected request makes no application or animal state changes. |
| FR-08 | Application history (PET-11) | System / Functional | Must | Record every committed status change and expose authorized history for an application or animal. | Each entry contains previous and new status, actor, timestamp, and reason and is saved with the change. Staff and Managers can read the relevant histories newest first, with the username of each actor. Applicants can read only their own application history, without usernames (CHG-3). A failed change creates no status-change entry. |
| FR-09 | Staff review and roles (PET-9) | System / Functional | Must | Enforce Applicant, Staff, and Manager permissions on protected actions. | A protected endpoint returns 401 without valid credentials and 403 with a role forbidden from the action. Integration tests cover allowed and forbidden representative actions for all three roles using synthetic accounts. |
| FR-10 | Staff review and roles (PET-9) | User / Functional | Won't (this release) | *Deferred by CHG-2 (SRS 1.6), was Should:* Staff can record the outcome of a targeted veterinary check for the Manager to verify before finalization. | In a flagged case, Staff can record the check outcome and the Manager can retrieve it before finalizing. A routine case can proceed through the standard workflow without a veterinary check. Not checked in the MVP. |
| FR-11 | Staff review and roles (PET-9) | User / Functional | Must | *Added by CHG-1 (SRS 1.3):* Staff or a Manager can record the home check result of an In Review application. | Recording Passed or Failed with a note stores the result, note, actor, and time and replaces an earlier result. A missing result or note returns 400, a non-In Review application 409, an Applicant 403, and nothing is saved. |

## Non-functional requirements

| ID | Classification | Priority | Requirement | Acceptance criteria |
| --- | --- | --- | --- | --- |
| NFR-01 | System / Non-functional | Must | Protect applicant information in responses and the test environment. | As a different Applicant, attempt to retrieve another user's application, status, or history. No protected record or history is returned. All seeded adoption test records and accounts use synthetic data. |
| NFR-02 | System / Non-functional | Should | Keep animal browsing and application submission responsive in the test environment. | After warm-up with 100 seeded animals and 100 seeded applications, issue 30 sequential requests per operation and record the environment and p95 latency. Proposed target pending confirmation is p95 at or below one second per operation. |
| NFR-03 | User / Non-functional | Should | Make the core workflow usable through Swagger UI. | A reviewer following the README can authenticate with synthetic accounts, find an Available animal, submit an application, and review and finalize it using the permitted roles without editing requests outside Swagger UI. |
| NFR-04 | System / Non-functional | Must | Keep validation repeatable through the project build. | From a clean checkout with the documented JDK, the Maven wrapper runs the build and tests. CI runs the same verification on a pull request into main. |

## Simulated client decisions

| Candidate | Decision | Traceability |
| --- | --- | --- |
| CR-1 | **Simulated — Accepted.** Acknowledge submission promptly and show the Submitted state. | FR-03, PET-36 |
| CR-2 | **Simulated — Accepted.** Hold the animal at approval so the shelter can complete placement checks. | FR-05, PET-41 |
| CR-3 | **Simulated — Accepted.** A competing finalization must fail without changing animal or application state. | FR-06, FR-07, PET-43 to PET-46 |

## Deferred and out of scope

- **Could, deferred.** Email or SMS updates. The MVP acceptance path uses the applicant's application status and closing reason.
- **Could, deferred.** Additional animal search filters beyond availability status.
- **Won't for this MVP.** A dedicated veterinarian login or automated clinical verification. The proposed workflow uses the existing Staff and Manager roles.
- **Won't for this MVP.** Recording a targeted veterinary check (FR-10), deferred by [CHG-2](requirements-change-log.md#chg-2-veterinary-checks-deferred). Staff mention a vet's advice in the home check note.
- **Won't for this MVP.** Payments and integrations with external shelter systems.

The [PET-19 open questions log](https://github.com/hevalsogut/pet-adoption-site/pull/6/files) tracks intake fields, the veterinary trigger and recording responsibility, review turnaround, and hold policy. Applicant visibility of non-Available animal records remains open under PET-33. The working assumption is that Applicants see Available animals in browsing and can still see their own application status after availability changes.
