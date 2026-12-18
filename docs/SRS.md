# Software Requirements Specification

## Document control

| Version | Date | Jira | Changes |
| --- | --- | --- | --- |
| 1.0 | 2026-12-05 | PET-21 | First baseline for peer review. Carries forward the 14 IDs from the prioritized requirements and adds verification traceability. |
| 1.1 | 2026-12-05 | PET-24 | Clarified provisional animal visibility, stalled hold handling, rejected finalization auditing, and how to measure latency. |
| 1.2 | 2026-12-10 | PET-49 | Added coverage reporting and recorded the proposed target for core logic. |
| 1.3 | 2026-12-17 | PET-25 | Approved change CHG-1: approval requires a passed home check. Changed FR-05, added FR-11, updated the models. |
| 1.4 | 2026-12-18 | PET-70 | Added user goals and full requirements attributes, defined measurable NFR checks and separated delivery-process requirements. |

Sources: [prioritized requirements](prioritized-requirements.md), [simulated client meeting](meetings/2026-12-02-first-client-meeting.md), [open questions](meetings/open-questions.md), and Jira MVP epics PET-7 through PET-11. Record subsequent baseline changes in this table and update the affected verification entries. Each change request is recorded in the [requirements change log](requirements-change-log.md).

## Purpose and scope

The Online Pet Adoption Site lets applicants find animals and follow their applications. A shelter can manage animal availability, review competing applications, complete one placement per animal, and trace the decisions that led to it.

The course MVP includes animal records and availability, submission and withdrawal, staff review with reasons, manager finalization and closure of competing applications, and application and animal history. It is exercised through the API and Swagger UI using synthetic data. The [architecture description](architecture.md) shows how the system and its delivery toolchain implement this baseline. Email and SMS notifications and additional animal search filters are deferred. Payments, external shelter integrations, a dedicated veterinarian login, and automated clinical verification are outside the MVP.

## Stakeholders

| Stakeholder | Interest and responsibilities |
| --- | --- |
| Applicant | Finds an available animal, submits an application quickly, tracks its status, and can withdraw when allowed. |
| Shelter Staff | Maintains animal records, reviews applications, records home check results and approval or rejection reasons, and coordinates case-specific checks. |
| Shelter Manager | Reviews cases, confirms any required checks, and finalizes the placement. The manager is the client role in the simulated elicitation. |
| Veterinarian | Advises Staff on animal health and care needs when requested. Staff record the result in the workflow. |
| Course project team and independent reviewer | Implement, verify, and review the baseline against the course deliverables. |

## User requirements

These goals describe what actors need to accomplish. The verification entries map them to the system requirements that implement them.

| ID | Priority | Specification |
| --- | --- | --- |
| UR-01 | Must | Applicants can find and view animals available for adoption. |
| UR-02 | Must | Applicants can submit an adoption application for an available animal and receive an acknowledgement. |
| UR-03 | Must | Applicants can track their own applications and withdraw an eligible application. |
| UR-04 | Must | Shelter staff can maintain animal records and manage availability. |
| UR-05 | Must | Shelter staff can review applications, record home checks and explain approval or rejection decisions. |
| UR-06 | Must | Shelter managers can complete a placement and review the history of decisions affecting an animal or application. |

## Functional requirements

| ID | Priority | Specification |
| --- | --- | --- |
| FR-01 | Must | Staff and Managers can create, edit, list, and view animals. Store name, species, breed, age, and description. Creation sets Available. List by optional availability status, return 404 for an unknown ID, and reject invalid writes with 400 without saving. |
| FR-02 | Must | Enforce the animal state model covering Available, On Hold, Adopted, and Unavailable. Forbidden transitions return 409 without changing data. Staff can record a reason when marking an animal Unavailable, including at a veterinarian's request. |
| FR-03 | Must | An Applicant can apply to an Available animal. A successful request returns 201, creates a Submitted application, and records history. Reject requests for other availability states or a second open application from the same Applicant for the same animal without creating a record. |
| FR-04 | Must | An Applicant can list their own applications and see current status and any closure reason. Only the owner can withdraw, with a recorded reason and from a state allowed by the application state model. An invalid source state returns 409. |
| FR-05 | Must | Staff or Managers can move Submitted applications to In Review, then approve or reject with a reason. Approval makes the animal On Hold. Record decision actor, time, and reason. Missing reasons and invalid source states cannot save a decision. Approval also requires a recorded home check result of Passed (FR-11). Without one, approval returns 409 and changes nothing. Rejection does not need a home check (CHG-1). |
| FR-06 | Must | Only a Manager can finalize, and only an Approved application is eligible. One transaction makes the application Finalized and the animal Adopted, closes other open applications with the reason “animal placed,” and persists the history. |
| FR-07 | Must | At most one application per animal can be Finalized. Given competing finalization requests, exactly one succeeds and the other returns 409 without changing application or animal state. |
| FR-08 | Must | Store old and new status, actor, timestamp, and reason for each committed status change in the same transaction. Staff and Managers can read application and animal history newest first. Applicants can read only their own application history. A failed change creates no status-change entry. Record the rejected second finalization required by PET-45 as a separate audit event. This event must not change the animal or application state. |
| FR-09 | Must | Enforce Applicant, Staff, and Manager permissions. Protected actions return 401 without valid credentials and 403 when the role lacks permission. Integration tests use synthetic accounts. |
| FR-10 | Should | Staff can record a targeted veterinary check's outcome for Managers to consult before finalization. Routine cases proceed through the standard workflow. Apply the provisional OQ-2 trigger until confirmed. |
| FR-11 | Must | Staff or Managers can record the home check result of an In Review application: Passed or Failed, with a required note. Store the result, note, actor, and time. A new result replaces the earlier one while the application is In Review. Missing result or note returns 400, an unknown application 404, any other source state 409. Recording a result does not change the application status (CHG-1). |

The **simulated shelter manager** accepted CR-1 (FR-03), CR-2 (FR-05), and CR-3 (FR-06/FR-07). The simulated decision keeps intake short and places staff review and any case-specific veterinary checks before finalization.

CHG-1, the course instructor's change challenge, was approved on 17 December 2026 and adds the home check before approval (FR-05, FR-11). See the [requirements change log](requirements-change-log.md).

## Non-functional requirements

| ID | Priority | Specification |
| --- | --- | --- |
| NFR-01 | Must | On the release candidate, seed two synthetic Applicant accounts with at least one application each. For each account, check its own application and status through the supported read routes and read its history as positive controls. Then use the other account to request the same records by ID and query its own application list. Pass when all owner controls return the expected records, every unauthorized direct lookup returns 404 without protected fields, and the list includes zero records belonging to the other Applicant. If status is part of the application payload, check it there. Inspect setup and test fixtures. All seeded records and accounts must be synthetic. |
| NFR-02 | Should | Measure browsing and submission separately using a test environment seeded with 100 animals and 100 applications. Warm up each operation, then issue 30 sequential measured requests per operation. Use distinct, eligible Applicant and animal pairs for submission. Expect 30 HTTP 200 responses for browsing and 30 HTTP 201 responses for submission. Per operation, sort the successful latencies and take sample 29 of 30 (nearest-rank p95). The provisional target is p95 at or below 1,000 ms per operation. A run with fewer than 30 successes or any unexpected response does not establish compliance. Log latency, successes, errors, build revision, hardware and database configuration. |
| NFR-03 | Should | Use at least one human reviewer who did not implement the workflow and has not rehearsed the release-candidate build. Provide a fresh seeded environment, synthetic credentials and the README. Without coaching, each reviewer completes six tasks using only Swagger UI: (1) authenticate as Applicant and find an Available animal, (2) submit and verify Submitted, (3) authenticate as Staff and start review, (4) record a Passed home check, (5) approve and verify On Hold, and (6) authenticate as Manager, finalize and verify Adopted. Pass when each reviewer completes all six within 30 minutes from opening the README and receives zero facilitator interventions. Record build revision, participant count, time per participant, role, task outcomes and any assistance. |

### Core logic coverage

Under PET-49, run `./mvnw -B verify` to generate the JaCoCo HTML and XML reports in `target/site/jacoco/`. CI publishes that directory as the `jacoco-coverage` artifact. Record covered and total lines and branches from the report in each weekly snapshot.

The proposed target is at least **80% line coverage and 70% branch coverage** for the core adoption logic, subject to team agreement. Track the animal records and availability rules, application and placement decisions, and status history as their production code becomes available. Identify which code is included in each weekly snapshot. Framework setup and generated code are outside this target. CI generates the report without applying a threshold while the proposal is under review.

## Organizational development requirements

| ID | Priority | Specification |
| --- | --- | --- |
| NFR-04 | Must | Verify a clean checkout using JDK 21 and the repository Maven wrapper. Run `./mvnw -B clean verify` (Windows: `.\mvnw.cmd -B clean verify`). Check that PR CI targets `main`, selects JDK 21, runs the wrapper with the same `verify` lifecycle on a fresh checkout and publishes test results. Pass when each run exits successfully, executes at least one test and reports zero failures and errors. Record the revision, JDK version, invocation, test totals and CI URL. |
| ODR-01 | Must | Before merging a PR into `main`, obtain at least one approval from a reviewer other than the author on the revision being merged and a passing Build and test check for that revision. For every merged PR, the approval and successful check must precede the merge timestamp. |

## Open questions and working assumptions

| ID | Open question | Working assumption from the simulated meeting |
| --- | --- | --- |
| OQ-1 | Which data is required at submission? | Collect contact details and the selected animal. Staff can request case-specific information later. |
| OQ-2 | What triggers a veterinary check and who records it? | Staff request input for a flagged health or care concern, record the result, and make it available to the Manager before finalization. |
| OQ-3 | What review turnaround can applicants expect? | Acknowledge submission immediately, show its status, and leave a deadline open until shelter capacity is confirmed. |
| OQ-4 | How long can an animal remain On Hold, and how is a stalled placement released? | Keep On Hold while Staff follow up. The Manager follows up manually. The time limit and the transition for resolving the last Approved application remain open. That transition must be agreed before adding a release from On Hold. |

Under PET-33, apply the provisional Available-only visibility rule for Applicants to lists, explicitly filtered lists, and direct lookups by ID. Staff and Managers can view other statuses. Applicants can continue to see their own application statuses after an animal's availability changes. Keep the hidden-record response open for confirmation under PET-33. PET-22 specifies the state models, including withdrawal eligibility and which states count as open.

## Requirements traceability

The specification and priority for each ID are above. Product classification gives the level (User or System) and type (Functional or Non-functional). The delivery-process table classifies build reproducibility as a technical constraint and review as an organizational rule. The source marks rules derived from the shelter domain and identifies simulated decisions.

Dependencies list other requirements needed to satisfy the statement. Status describes delivery or available verification evidence at this baseline. Implemented features can still have release checks pending. Version identifies the most recent baseline that introduced or materially revised the statement. Use the IDs in test descriptions and evidence.

### Product requirements

| ID | Classification | Source | Rationale | Dependencies | Status at v1.4 | Version | Verification method |
| --- | --- | --- | --- | --- | --- | --- | --- |
| UR-01 | User / Functional | Simulated client, OQ-5 | Help applicants find eligible animals | FR-01 | Partial: browsing implemented, OQ-5 response remains open | 1.4 | As Applicant, list and open Available animals and confirm that non-Available records are hidden (PET-33). |
| UR-02 | User / Functional | Simulated client, CR-1 | Keep intake quick and confirm receipt | FR-03, FR-08 | Implemented | 1.4 | Submit for an Available animal. Check the acknowledgement and Submitted history (PET-36, PET-47). |
| UR-03 | User / Functional | Simulated client, OQ-3, PET-8 | Let applicants follow or stop their own cases | FR-04, NFR-01 | Implemented: own list and read (PET-38) and withdrawal (PET-37) | 1.4 | OwnApplicationsEndpointTests verifies tracking and owner-only access (PET-38). ApplicationWithdrawalEndpointTests verifies withdrawal by the owner and the 404 for another applicant (PET-37). |
| UR-04 | User / Functional | PET-7, animal state model (domain) | Keep shelter inventory accurate | FR-01, FR-02, FR-09 | Implemented | 1.4 | As Staff, create and edit an animal, mark it Unavailable with a reason and restore availability (PET-31, PET-32, PET-34). |
| UR-05 | User / Functional | Simulated client CR-2, instructor CHG-1 | Allow documented decisions after review | FR-05, FR-09, FR-11 | Implemented: review, decisions and CHG-1 home check | 1.4 | As Staff, start review, record Passed and approve one case. Reject another with a reason (PET-40, PET-41, PET-42, PET-72). |
| UR-06 | User / Functional | Simulated client CR-3, shelter audit needs (domain) | Give managers a reliable placement and decision record | FR-06, FR-07, FR-08, FR-09 | Partial: history and manager finalization shipped; competing-case closure planned | 1.4 | As Manager, finalize an Approved application, verify closure of competing cases and read history (PET-43, PET-44, PET-48, PET-50). |
| FR-01 | System / Functional | PET-7, simulated OQ-5 | Keep a consistent animal inventory and visibility | FR-09 | Implemented; hidden-record response remains provisional | 1.1 | AnimalControllerTests and AnimalBrowseEndpointTests cover creation, editing, lookup, validation, filters and visibility (PET-31, PET-32, PET-33). |
| FR-02 | System / Functional | Animal state model (domain), PET-7 | Prevent states incompatible with placement | FR-01, FR-09 | Implemented | 1.0 | AnimalStatusTests and AnimalStatusEndpointTests cover allowed and forbidden transitions and marking Unavailable (PET-22, PET-34). |
| FR-03 | System / Functional | Simulated client CR-1, PET-8 | Acknowledge valid intake and prevent duplicate open cases | FR-01, FR-02, FR-08, FR-09 | Implemented | 1.0 | ApplicationSubmissionEndpointTests and ApplicationSubmissionConcurrencyTests cover accepted submission, history and rejection paths (PET-36, PET-47). |
| FR-04 | System / Functional | PET-8, application state model (domain), simulated OQ-3 | Give applicants control of their own cases | FR-03, FR-09 | Implemented: own list and read (PET-38) and withdrawal (PET-37); the "animal placed" closing reason comes with PET-44 | 1.1 | OwnApplicationsEndpointTests checks owner-only list and read, status and closing reason (PET-38). ApplicationWithdrawalEndpointTests checks withdrawal from Submitted and In Review with a recorded reason and history entry, 409 for the other five states, 404 for another applicant, 403 for Staff and Managers and 400 for a missing reason (PET-37). |
| FR-05 | System / Functional | Simulated client CR-2, instructor CHG-1 | Hold the animal only after an eligible approval | FR-02, FR-03, FR-08, FR-09, FR-11 | Implemented: review, decisions and CHG-1 | 1.3 | ApplicationReviewEndpointTests, ApplicationApprovalEndpointTests and ApplicationRejectionEndpointTests cover review, decisions, On Hold and reasons. ApplicationHomeCheckEndpointTests verifies 409 with no changes for missing or Failed checks (PET-72). |
| FR-06 | System / Functional | Simulated client CR-3, placement policy (domain), PET-10 | Complete a placement and close competing cases atomically | FR-02, FR-05, FR-08, FR-09 | Partial: manager finalization shipped in PET-43; competing-case closure planned | 1.0 | ApplicationFinalizationEndpointTests covers Manager-only finalization, history and rollback. Verify closure of Luna's competing cases in PET-44 and PET-50. |
| FR-07 | System / Functional | Simulated client CR-3, one-placement rule (domain) | Prevent conflicting placements under sequential and concurrent requests | FR-06 | Planned | 1.0 | Verify one Finalized record and a 409 for the losing request; check state and rejected-attempt audit (PET-45, PET-46, PET-50). |
| FR-08 | System / Functional | Shelter audit needs (domain), PET-11 | Reconstruct decisions without recording rolled-back transitions | FR-09 | Partial: history shipped, rejected-finalization audit planned | 1.1 | StatusHistoryServiceTests and StatusHistoryEndpointTests cover recording and access. PET-45 and PET-50 cover the failed-finalization audit and rollback. |
| FR-09 | System / Functional | Shelter role policy (domain), PET-9 | Keep protected actions within the permitted roles | None | Implemented | 1.0 | SecurityTests cover unauthenticated and forbidden requests and representative permitted actions (PET-39). |
| FR-10 | System / Functional | Simulated OQ-2, animal welfare (domain) | Give the manager case-specific advice before placement | FR-06, FR-09 | Provisional; decision pending | 1.0 | Walk through a flagged and a routine case once scope is confirmed (PET-63). |
| FR-11 | System / Functional | Instructor CHG-1, simulated meeting D1 and D2 | Document a home check before approval | FR-03, FR-09 | Implemented | 1.3 | ApplicationHomeCheckEndpointTests covers role permissions, latest-result replacement, 400/403/404/409 paths and unchanged application status (PET-72). |
| NFR-01 | System / Non-functional | Applicant privacy (domain), PET-12 | Protect personal and application data | FR-04, FR-08, FR-09 | Partial: list and direct-read tests shipped in PET-38; initial history check passed; release checks pending | 1.4 | OwnApplicationsEndpointTests covers list isolation and a non-owner 404 by ID. StatusHistoryEndpointTests covers history access. Record the full matrix and fixture audit in PET-51. |
| NFR-02 | System / Non-functional | Simulated client CR-1, PET-12 | Keep browsing and submission responsive | FR-01, FR-03 | Target provisional; measurement pending | 1.4 | Record target, per-operation p95, counts, errors and environment for PET-51. |
| NFR-03 | User / Non-functional | Course Swagger UI exercise, PET-12 | Demonstrate the workflow from the documented interface | UR-01, UR-02, UR-05, UR-06 | Planned for the release candidate | 1.4 | Record outcomes for six tasks per participant, assistance and timing for PET-51. |

### Organizational development

| ID | Classification | Source | Rationale | Dependencies | Status at v1.4 | Version | Verification method |
| --- | --- | --- | --- | --- | --- | --- | --- |
| NFR-04 | System / Non-functional | Course automated verification, PET-15 | Reproduce the build and test result locally and in CI | None | Initial check passed; release and independent checks pending | 1.4 | Capture local wrapper output, job URL and JDK for each run (PET-51, PET-53). |
| ODR-01 | Organizational / Non-functional | Team Kanban policy and README review rules | Ensure every merge has an accountable review | NFR-04 | Policy recorded; enforcement gaps tracked by PET-65 | 1.4 | Compare review, CI and merge timestamps per merged PR. Align the Definition of Done with the revision-level check and record deviations in PET-65. |
