# Software Requirements Specification

## Document control

| Version | Date | Jira | Changes |
| --- | --- | --- | --- |
| 1.0 | 2026-12-05 | PET-21 | First baseline for peer review. Carries forward the 14 IDs from the prioritized requirements and adds verification traceability. |
| 1.1 | 2026-12-05 | PET-24 | Clarified provisional animal visibility, stalled hold handling, rejected finalization auditing, and how to measure latency. |
| 1.2 | 2026-12-10 | PET-49 | Added coverage reporting and recorded the proposed target for core logic. |
| 1.3 | 2026-12-17 | PET-25 | Approved change CHG-1: approval requires a passed home check. Changed FR-05, added FR-11, updated the models. |

Sources: [prioritized requirements](prioritized-requirements.md), [simulated client meeting](meetings/2026-12-02-first-client-meeting.md), [open questions](meetings/open-questions.md), and Jira MVP epics PET-7 through PET-11. Record subsequent baseline changes in this table and update the affected verification entries. Each change request is recorded in the [requirements change log](requirements-change-log.md).

## Purpose and scope

The Online Pet Adoption Site lets applicants find animals and follow their applications. A shelter can manage animal availability, review competing applications, complete one placement per animal, and trace the decisions that led to it.

The course MVP includes animal records and availability, submission and withdrawal, staff review with reasons, manager finalization and closure of competing applications, and application and animal history. It is exercised through the API and Swagger UI using synthetic data. Email and SMS notifications and additional animal search filters are deferred. Payments, external shelter integrations, a dedicated veterinarian login, and automated clinical verification are outside the MVP.

## Stakeholders

| Stakeholder | Interest and responsibilities |
| --- | --- |
| Applicant | Finds an available animal, submits an application quickly, tracks its status, and can withdraw when allowed. |
| Shelter Staff | Maintains animal records, reviews applications, records home check results and approval or rejection reasons, and coordinates case-specific checks. |
| Shelter Manager | Reviews cases, confirms any required checks, and finalizes the placement. The manager is the client role in the simulated elicitation. |
| Veterinarian | Advises Staff on animal health and care needs when requested. Staff record the result in the workflow. |
| Course project team and independent reviewer | Implement, verify, and review the baseline against the course deliverables. |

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
| NFR-01 | Must | Prevent Applicants from accessing another person's application, status, or history. Use synthetic records and accounts in tests and seed data. |
| NFR-02 | Should | Measure browsing and submission p95 latency in the test environment: seed 100 animals and 100 applications, warm up, then run 30 sequential measured requests per operation. Use eligible, distinct Applicant/animal pairs for the measured submissions. Expect 200 for browsing and 201 for submission. Calculate p95 from successful samples and report errors and the sample count alongside it. A run with fewer than 30 successful samples per operation does not establish compliance. Record the environment. The provisional target is p95 at or below one second per operation. |
| NFR-03 | Should | A reviewer following the README can authenticate and perform browsing, submission, review, and finalization through Swagger UI with the corresponding roles. |
| NFR-04 | Must | A clean checkout builds and tests with the documented JDK and Maven wrapper. PR CI runs the same Maven verification before merge. |

### Core logic coverage

Under PET-49, run `./mvnw -B verify` to generate the JaCoCo HTML and XML reports in `target/site/jacoco/`. CI publishes that directory as the `jacoco-coverage` artifact. Record covered and total lines and branches from the report in each weekly snapshot.

The proposed target is at least **80% line coverage and 70% branch coverage** for the core adoption logic, subject to team agreement. Track the animal records and availability rules, application and placement decisions, and status history as their production code becomes available. Identify which code is included in each weekly snapshot. Framework setup and generated code are outside this target. CI generates the report without applying a threshold while the proposal is under review.

## Open questions and working assumptions

| ID | Open question | Working assumption from the simulated meeting |
| --- | --- | --- |
| OQ-1 | Which data is required at submission? | Collect contact details and the selected animal. Staff can request case-specific information later. |
| OQ-2 | What triggers a veterinary check and who records it? | Staff request input for a flagged health or care concern, record the result, and make it available to the Manager before finalization. |
| OQ-3 | What review turnaround can applicants expect? | Acknowledge submission immediately, show its status, and leave a deadline open until shelter capacity is confirmed. |
| OQ-4 | How long can an animal remain On Hold, and how is a stalled placement released? | Keep On Hold while Staff follow up. The Manager follows up manually. The time limit and the transition for resolving the last Approved application remain open. That transition must be agreed before adding a release from On Hold. |

Under PET-33, apply the provisional Available-only visibility rule for Applicants to lists, explicitly filtered lists, and direct lookups by ID. Staff and Managers can view other statuses. Applicants can continue to see their own application statuses after an animal's availability changes. Keep the hidden-record response open for confirmation under PET-33. PET-22 specifies the state models, including withdrawal eligibility and which states count as open.

## Requirements traceability

“Planned” describes a verification case, with its implementation or acceptance-test ticket. It does not represent a passing test. Use the requirement IDs in test descriptions or references so results can be traced to this baseline.

| Requirement | Jira stories or verification tasks | Test or check | Evidence state |
| --- | --- | --- | --- |
| FR-01 | PET-31, PET-32, PET-33 | Create, edit, persist, list with and without filter, get by ID, and reject invalid input or an unknown ID. Check Applicant visibility for unfiltered lists, requested filters, and direct lookups. | Planned |
| FR-02 | PET-22, PET-34 | Table-driven tests for every allowed and forbidden transition, including Unavailable with reason. | Planned |
| FR-03 | PET-36, PET-47 | 201 and history for valid submissions. Reject unavailable animals and duplicate open applications without creating rows. | Planned |
| FR-04 | PET-35, PET-37, PET-38, PET-44 | Test owner and other Applicant, permissible and forbidden withdrawal states, and visible closure reason. | Planned |
| FR-05 | PET-40, PET-41, PET-42, PET-47, PET-72 | Test legal decisions, mandatory reasons, unauthorized roles, On Hold on approval, and persisted audit details. Regression for CHG-1: approval without a home check or with a failed one returns 409 and saves nothing. | Planned |
| FR-06 | PET-43, PET-44, PET-50 | Test Manager-only finalization and Luna's competing applications, including transactional closure and history. | Planned |
| FR-07 | PET-45, PET-46, PET-50 | Test sequential double finalization, concurrent requests, 409 for the loser, exactly one Finalized record, and the rejected-attempt audit required by PET-45. | Planned |
| FR-08 | PET-47, PET-48, PET-50 | Test success and rollback, newest-first ordering, per-animal and per-application history, and owner-only access for Applicants. | Planned |
| FR-09 | PET-39 | Integration tests verify 401, 403, permitted actions for all roles, and unauthenticated access to health. | Planned |
| FR-10 | PET-9, PET-51 | Walk through a flagged and a routine case. Check that the Manager can retrieve the recorded outcome for the flagged case. Add a dedicated verification ticket if prioritized for implementation. | Planned |
| FR-11 | PET-72 | Test recording by Staff and Managers, replacing an earlier result, 400 for a missing result or note, 403 for Applicants, 404, and 409 outside In Review. | Planned |
| NFR-01 | PET-38, PET-39, PET-48, PET-51 | Attempt cross-Applicant access and inspect seed accounts and fixtures for synthetic data. | Planned |
| NFR-02 | PET-51 | Record per-operation p95, successful sample counts, errors, test data, and environment against the proposed target. | Planned |
| NFR-03 | PET-39, PET-51 | Complete the core adoption scenario in Swagger UI as Applicant, Staff, and Manager. | Planned |
| NFR-04 | PET-15, PET-51, PET-53 | Run the Maven wrapper from a clean checkout and verify the [PR CI workflow](../.github/workflows/ci.yml). Capture an independent setup result in PET-53. | CI workflow exists. Independent setup check planned. |
