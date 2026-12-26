# Software Requirements Specification

## Document control

| Version | Date | Jira | Changes |
| --- | --- | --- | --- |
| 1.0 | 2026-12-05 | PET-21 | First baseline for peer review. Carries forward the 14 IDs from the prioritized requirements and adds verification traceability. |
| 1.1 | 2026-12-05 | PET-24 | Clarified provisional animal visibility, stalled hold handling, rejected finalization auditing, and how to measure latency. |
| 1.2 | 2026-12-10 | PET-49 | Added coverage reporting and recorded the proposed target for core logic. |
| 1.3 | 2026-12-17 | PET-25 | Approved change CHG-1: approval requires a passed home check. Changed FR-05, added FR-11, updated the models. |
| 1.4 | 2026-12-18 | PET-70 | Added user goals and full requirements attributes, defined measurable NFR checks and separated delivery-process requirements. |
| 1.5 | 2026-12-19 | PET-71 | Added detailed specifications: form-based specifications for submission (FS-01) and finalization (FS-02), the submission decision table (DT-01) and three scenarios (SC-01 to SC-03), each linked to requirements and tests. Updated the FR-07 status. No change in scope. |
| 1.6 | 2026-12-22 | PET-73 | Requirement change CHG-3: Staff and Managers see the actor's username in the status history (FR-08). CHG-2: FR-10 deferred after the MVP and OQ-2 closed. Updated the use case and domain models. |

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
| Veterinarian | Advises Staff on animal health and care needs when requested. Staff mention advice that matters for a placement in the home check note (CHG-2). |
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
| FR-08 | Must | Store old and new status, actor, timestamp, and reason for each committed status change in the same transaction. Staff and Managers can read application and animal history newest first, including the username of each actor. Applicants can read only their own application history, without usernames (CHG-3). A failed change creates no status-change entry. Record the rejected second finalization required by PET-45 as a separate audit event. This event must not change the animal or application state. |
| FR-09 | Must | Enforce Applicant, Staff, and Manager permissions. Protected actions return 401 without valid credentials and 403 when the role lacks permission. Integration tests use synthetic accounts. |
| FR-10 | Won't (this release) | **Deferred after the MVP (CHG-2).** Staff can record a targeted veterinary check's outcome for Managers to consult before finalization. In the MVP, Staff mention a vet's advice in the home check note (FR-11). |
| FR-11 | Must | Staff or Managers can record the home check result of an In Review application: Passed or Failed, with a required note. Store the result, note, actor, and time. A new result replaces the earlier one while the application is In Review. Missing result or note returns 400, an unknown application 404, any other source state 409. Recording a result does not change the application status (CHG-1). |

The **simulated shelter manager** accepted CR-1 (FR-03), CR-2 (FR-05), and CR-3 (FR-06/FR-07). The simulated decision keeps intake short and places staff review and any case-specific veterinary checks before finalization.

CHG-1, the course instructor's change challenge, was approved on 17 December 2026 and adds the home check before approval (FR-05, FR-11). On 22 December 2026, CHG-3 added the actor's username to the status history for Staff and Managers (FR-08), and CHG-2 deferred the veterinary check (FR-10). See the [requirements change log](requirements-change-log.md).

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
| OQ-2 | What triggers a veterinary check and who records it? | Closed on 21 December (CHG-2): veterinary checks stay outside the system in the MVP. Staff mention a vet's advice in the home check note. |
| OQ-3 | What review turnaround can applicants expect? | Acknowledge submission immediately, show its status, and leave a deadline open until shelter capacity is confirmed. |
| OQ-4 | How long can an animal remain On Hold, and how is a stalled placement released? | Keep On Hold while Staff follow up. The Manager follows up manually. The time limit and the transition for resolving the last Approved application remain open. That transition must be agreed before adding a release from On Hold. |

Under PET-33, apply the provisional Available-only visibility rule for Applicants to lists, explicitly filtered lists, and direct lookups by ID. Staff and Managers can view other statuses. Applicants can continue to see their own application statuses after an animal's availability changes. Keep the hidden-record response open for confirmation under PET-33. PET-22 specifies the state models, including withdrawal eligibility and which states count as open.

## Detailed specifications

PET-71. These specifications make the rule-rich operations precise enough to test. They describe the required behaviour at SRS 1.5. A **Verified by** entry names the tests on `main` that already check a rule; **Planned** names the card that will add the test. Error responses are RFC 9457 problem responses (see the README).

### FS-01: Submit an application

| Field | Specification |
| --- | --- |
| Operation | `POST /api/applications` |
| Requirements | FR-03, FR-08, FR-09, UR-02 |
| Actor | Applicant (authenticated with HTTP Basic) |
| Inputs | Body `{"animalId": <id>}`. `animalId` is required. The applicant is the signed-in user, never a body field. |
| Preconditions | The animal exists and is Available. The applicant has no open application (Submitted, In Review or Approved) for this animal. Other applicants' applications and the applicant's own ended applications (Rejected, Withdrawn, Closed) do not count. |
| Normal output | `201 Created` with `id`, `animalId`, `status` = `SUBMITTED`, `statusReason` = `null` and `submittedAt`. |
| Postconditions | One new application in Submitted. One history entry: no previous status, new status Submitted, the applicant as actor, the submission time. The animal's status does not change. |
| Errors | `401` without valid credentials. `403` for Staff and Managers, checked before the body. `400` when `animalId` is missing. `404` for an unknown animal. `409` ("Application not accepted") when the animal is not Available, or when the applicant already has an open application for it. On every error nothing is saved. |
| Side effects and concurrency | The animal row is locked until the transaction ends, so submissions for the same animal run one after the other. Two identical submissions at the same time create exactly one open application; the other gets `409`. |
| Rule order | Credentials and role, then body validation, then the animal's existence, then its status, then the duplicate check. The [decision table](#dt-01-submission-outcome) lists the resulting outcomes. |
| Verified by | `ApplicationSubmissionEndpointTests` (all rows of DT-01), `ApplicationSubmissionConcurrencyTests.twoSubmissionsAtTheSameTimeCreateOnlyOneOpenApplication` |

### FS-02: Finalize a placement

| Field | Specification |
| --- | --- |
| Operation | `POST /api/applications/{id}/finalize` |
| Requirements | FR-06, FR-07, FR-08, FR-09, UR-06 |
| Actor | Manager |
| Inputs | The application id in the path. No body. |
| Preconditions | The application exists and is Approved. Its animal is On Hold. No other application for the animal is Finalized. |
| Normal output | `200 OK` with `id`, `status` = `FINALIZED`, `animalId` and `animalStatus` = `ADOPTED`. |
| Postconditions | In one transaction: the application is Finalized; the animal is Adopted; every other open application (Submitted, In Review or Approved) for the animal is Closed with the reason "animal placed"; one history entry is stored for each of these changes, with the Manager as actor. Ended applications (Rejected, Withdrawn) keep their status. |
| Errors | `401` without valid credentials. `403` for Applicants and Staff. `404` for an unknown application. `409` ("Status change not allowed") when the application is not Approved or the animal is not On Hold, including a second finalization. On every error the application, the animal and the other applications keep their state, and no status change is stored. A rejected second finalization only adds the audit event described below, which is not a status change (PET-45 stores it in `finalization_rejection`). |
| Side effects and concurrency | Of two finalization requests for the same animal at the same time, exactly one succeeds and the other gets `409` without changing anything, never a server error. Approval and finalization therefore lock **the animal first, then the applications in id order** ([architecture](architecture.md), decision D1); otherwise closing the competing applications would deadlock with a concurrent approval or finalization. PET-44 introduced this order together with the closures. A rejected second finalization is recorded as a separate audit event that changes no state (FR-08, PET-45). |
| Verified by | `ApplicationFinalizationEndpointTests`: Manager-only (`onlyTheManagerCanFinalize`, `withoutCredentialsTheRequestIsUnauthorized`), Approved only (`onlyAnApprovedApplicationCanBeFinalized`), Finalized and Adopted with history (`managerFinalizesTheApplicationAndAdoptsTheAnimal`, `finalizationRecordsBothChangesWithTheManagerAsActor`), sequential second finalization (`finalizingTwiceReturnsConflictAndChangesNothingMore`), rollback (`animalThatIsNotOnHoldRollsBackApplicationAndHistory`), `404` (`unknownApplicationIsNotFound`). `ApplicationClosureOnFinalizationTests`: other open applications Closed with "animal placed" and one history entry each, ended applications and other animals untouched, nothing closed when finalization fails, and the applicant sees the closure (PET-44). `FinalizationLockOrderConcurrencyTests`: finalize A racing approve B never deadlocks (PET-44). |
| PET-45 verification | `ApplicationClosureOnFinalizationTests` checks the 409, audit row, unchanged state and database uniqueness. See the [TDD record](tdd/pet-45-second-finalization.md). |
| PET-46 verification | `ApplicationClosureOnFinalizationTests.concurrentFinalizationsAllowOneWinnerAndRejectTheOtherWithoutStateChanges` checks two concurrent API requests, one success, one 409, and the resulting application, animal and audit records. `AnimalRepositoryTests.staleAnimalEditCannotOverwriteACommittedStatusChange` verifies optimistic locking. |
| PET-50 verification | `CompetingApplicationsAcceptanceTests` runs SC-03 end to end through the API: a sequential finalization with the closure of the competing application, and two Managers finalizing at the same time. See SC-03. |

### DT-01: Submission outcome

Outcome of `POST /api/applications` (FS-01). Rules are checked from top to bottom; the first matching row decides. "–" means the condition does not matter for that row.

| Rule | Credentials and role | `animalId` in body | Animal | Applicant's own open application for the animal | Outcome | Saved | Verified by (`ApplicationSubmissionEndpointTests` unless noted) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| R1 | Missing or wrong | – | – | – | `401` | Nothing | `requestsWithoutValidCredentialsGetUnauthorized` |
| R2 | Staff or Manager | – | – | – | `403` | Nothing | `onlyApplicantsCanSubmit` |
| R3 | Applicant | Missing | – | – | `400` | Nothing | `missingAnimalIdIsABadRequest` |
| R4 | Applicant | Present | Unknown | – | `404` | Nothing | `unknownAnimalGetsNotFoundAndStoresNothing` |
| R5 | Applicant | Present | On Hold, Adopted or Unavailable | – | `409` "Animal … is not available for adoption." | Nothing | `submittingForAnAnimalThatIsNotAvailableIsRejectedAndStoresNothing` |
| R6 | Applicant | Present | Available | Yes (Submitted, In Review or Approved) | `409` "You already have an open application for animal …" | Nothing | `aSecondOpenApplicationForTheSameAnimalIsRejectedAndStoresNothing`; concurrent case in `ApplicationSubmissionConcurrencyTests` |
| R7 | Applicant | Present | Available | No (none, or only Rejected, Withdrawn or Closed; other applicants' applications do not count) | `201`, Submitted | Application and one history entry | `applicantSubmitsAnApplicationForAnAvailableAnimal`, `applicantMayApplyAgainWhenTheirEarlierApplicationIsNoLongerOpen`, `anotherApplicantsOpenApplicationDoesNotBlockASubmission`, and `ApplicationWithdrawalEndpointTests.afterWithdrawingTheApplicantCanApplyForTheSameAnimalAgain` |

Note on R5: an Applicant who submits for an animal that is not Available gets `409`, not `404`, even though the animal is hidden from Applicants when browsing (PET-33). This reveals only that the id exists; the hidden-record response stays open under OQ-5.

### SC-01: Normal adoption flow

| Part | Description |
| --- | --- |
| Requirements | UR-02, UR-05, UR-06, FR-03, FR-05, FR-06, FR-08, FR-11 |
| Initial conditions | Milo (cat) is Available. Applicant A has no application. Synthetic accounts `applicant`, `staff` and `manager` exist. |
| Normal flow | 1. A submits for Milo: `201`, Submitted (FS-01, R7). 2. Staff starts the review: Submitted → In Review. 3. Staff records a home check, Passed, with a note; the status stays In Review (FR-11). 4. Staff approves with a reason: In Review → Approved, Milo Available → On Hold. 5. The Manager finalizes: Approved → Finalized, Milo On Hold → Adopted (FS-02). 6. A lists their applications and sees Finalized; A reads the application history. |
| Exceptions | Step 4 without a Passed home check returns `409` and changes nothing (FR-05, CHG-1). Step 4 without a reason returns `400`. A Failed home check does not reject the application; Staff can record a new result or reject with a reason. |
| Concurrent activity | None in this scenario (see SC-03). |
| Final state | Milo is Adopted. A's application is Finalized. The application history shows, newest first: Finalized (Manager), Approved (Staff, with reason), In Review (Staff), Submitted (A). Milo's history shows Adopted and On Hold. The home check is stored on the application, not in the status history. |
| Verified by | Each step on its own today: step 1 `ApplicationSubmissionEndpointTests.applicantSubmitsAnApplicationForAnAvailableAnimal`; step 2 `ApplicationReviewEndpointTests.staffAndManagerMoveASubmittedApplicationToInReview`; step 3 `ApplicationHomeCheckEndpointTests.authorizedReviewerStoresResultNoteActorAndTime`; the CHG-1 exception `ApplicationHomeCheckEndpointTests.approvingWithoutAHomeCheckChangesNothing` and `failedHomeCheckBlocksApprovalWithoutRejectingTheApplication`; step 4 `ApplicationApprovalEndpointTests.approvalChangesBothStatusesAndRecordsTheActor`; step 5 `ApplicationFinalizationEndpointTests.managerFinalizesTheApplicationAndAdoptsTheAnimal`; step 6 `OwnApplicationsEndpointTests.applicantListsOwnApplicationsNewestFirstWithStatusAndClosingReason` and `StatusHistoryEndpointTests.applicationOwnerSeesSubmissionReviewAndApprovalNewestFirst`. |
| API acceptance test | [PET-68 scenario 1](../src/test/java/com/petadoption/application/ApplicationWorkflowAcceptanceTests.java) covers steps 1 to 4 as one API-level acceptance test: submission, review start, approval with a reason, Milo On Hold, and the history of these steps with actor and reason. It ends at Approved and On Hold. Steps 5 and 6 (finalization, the applicant's list and the full history) stay covered by the per-step tests above. PET-68 scenario 1 records the Passed home check before step 4. |

### SC-02: Invalid and unauthorized requests change nothing

| Part | Description |
| --- | --- |
| Requirements | FR-03, FR-04, FR-05, FR-08, FR-09, NFR-01 |
| Initial conditions | Luna (dog) is Available. Applicant A has a Submitted application for Luna, with its submission entry in the history. Applicant B exists. |
| Normal flow | Steps 1 to 3 and 5 to 9 are refused. For each of them, the applications, Luna's status and both histories are exactly as they were just before that request. Step 4 is the only expected change. 1. A submits for Luna again: `409` duplicate (DT-01, R6). 2. A tries to approve their own application: `403`. 3. Staff approves the Submitted application: `409`, because approval needs In Review. 4. **Setup, succeeds:** Staff starts the review. A's application becomes In Review, and exactly one history entry (Submitted → In Review, Staff) is added. 5. Staff approves without a reason: `400`. 6. B tries to withdraw A's application: `404`, the same answer as an unknown id. 7. B reads A's application: `404`. 8. B reads A's application history: `404`. 9. A request without credentials: `401`. |
| Exceptions | Every step except step 4 is an exception path. |
| Concurrent activity | None. |
| Final state | A's application is In Review. Its history has two entries: the submission and the review start. Luna is Available with no history entry. B has no application. |
| Verified by | Step 1: `ApplicationSubmissionEndpointTests.aSecondOpenApplicationForTheSameAnimalIsRejectedAndStoresNothing`. Step 2: `ApplicationApprovalEndpointTests.applicantIsForbiddenEvenWithoutAReason`. Step 3: `ApplicationApprovalEndpointTests.submittedApplicationCannotBeApproved`. Step 4: `ApplicationReviewEndpointTests.staffAndManagerMoveASubmittedApplicationToInReview`. Step 5: `ApplicationApprovalEndpointTests.missingOrBlankReasonSavesNothing`. Step 6: `ApplicationWithdrawalEndpointTests.anotherApplicantGetsNotFoundAndNothingChanges`. Step 7: `OwnApplicationsEndpointTests.anotherApplicantGetsNotFoundForAnApplicationTheyDoNotOwn`. Step 8: `StatusHistoryEndpointTests.anotherApplicantGetsNotFoundForApplicationHistory`. Step 9: `ApplicationSubmissionEndpointTests.requestsWithoutValidCredentialsGetUnauthorized`. |
| API acceptance test | [PET-68 scenario 2](../src/test/java/com/petadoption/application/ApplicationWorkflowAcceptanceTests.java) runs steps 1 to 5 as one API-level acceptance test (second open application, applicant cannot approve, invalid transition, approval without a reason), checking after each refused request that nothing changed. Steps 6 to 9 stay covered by the per-step tests above. |

### SC-03: Competing applications for Luna

| Part | Description |
| --- | --- |
| Requirements | UR-06, FR-03, FR-04, FR-05, FR-06, FR-07, FR-08 |
| Initial conditions | Luna (dog) is Available. Applicants A, B and C exist. |
| Normal flow | 1. A, B and C each submit for Luna: three Submitted applications. 2. C withdraws with a reason: Withdrawn. 3. Staff starts the review of A and B. 4. Staff records a Passed home check for A and approves A: A Approved, Luna On Hold. 5. Staff records a Passed home check for B and approves B: B Approved; Luna stays On Hold and gets no second hold entry. 6. The Manager finalizes A: A Finalized, Luna Adopted, and B, still open, is Closed with the reason "animal placed". 7. B lists their applications and sees Closed with "animal placed". |
| Exceptions | Finalizing B after step 6 returns `409`: B is Closed and Luna is Adopted. Nothing changes, and the rejected attempt is recorded as an audit event (FR-08). A new submission for Luna after step 6 returns `409`, because Luna is not Available (DT-01, R5). |
| Concurrent activity | Instead of step 6, two Managers finalize A and B at the same time. Exactly one request succeeds. The other returns `409` and its own request changes nothing. Its application then ends Closed with "animal placed", but only because the winner's transaction closes it (SRS review finding R-02). PET-44 provides the closure and animal-first lock order. The simultaneous finalization API test verifies this case in PET-46. |
| Final state | Luna is Adopted. Exactly one application for Luna is Finalized. The other approved application is Closed with "animal placed". C's application stays Withdrawn with C's reason. The history holds every committed change with actor and reason, and no entry for a rejected change. |
| Verified by | Step 1 rules: `ApplicationSubmissionEndpointTests`. Step 2: `ApplicationWithdrawalEndpointTests.ownerWithdrawsAnOpenApplicationWithAReason`. Home checks in steps 4 and 5: `ApplicationHomeCheckEndpointTests.aPassedReplacementAllowsApproval` and `ApplicationApprovalEndpointTests.approvalChangesBothStatusesAndRecordsTheActor`. Step 5: `ApplicationApprovalEndpointTests.aSecondApprovalOnTheSameAnimalKeepsItsExistingHold`. Step 6: `ApplicationFinalizationEndpointTests.managerFinalizesTheApplicationAndAdoptsTheAnimal` and `ApplicationClosureOnFinalizationTests.finalizingClosesEveryOtherOpenApplicationWithAnimalPlaced`; C stays Withdrawn: `ApplicationClosureOnFinalizationTests.endedApplicationsKeepTheirStatusAndGetNoHistory`. Step 7: `ApplicationClosureOnFinalizationTests.theAffectedApplicantSeesTheClosedStatusAndReason`. Combined through the API (PET-50): `CompetingApplicationsAcceptanceTests.sc03ManagerFinalizesAAndBIsClosedWithAnimalPlaced` covers steps 1 and 3 to 7 for A and B, the final state, the complete history with actor and reason, and the exception that finalizing B afterwards returns `409`, changes nothing and is audited. `CompetingApplicationsAcceptanceTests.sc03TwoManagersFinalizeAtTheSameTimeAndExactlyOneSucceeds` covers the concurrent activity with two Manager accounts: one `200`, one `409`, the loser Closed by the winner's transaction and its own request writing only the audit event. Fault injection: [PET-50-fault.txt](tdd-evidence/PET-50-fault.txt), [PET-50-restored.txt](tdd-evidence/PET-50-restored.txt). |
| Not in the combined test | C's withdrawal (step 2) and a new submission for Luna after step 6 (DT-01, R5) keep their own evidence listed above and in FS-01. |

## Requirements traceability

The specification and priority for each ID are above. Product classification gives the level (User or System) and type (Functional or Non-functional). The delivery-process table classifies build reproducibility as a technical constraint and review as an organizational rule. The source marks rules derived from the shelter domain and identifies simulated decisions.

The [detailed specifications](#detailed-specifications) refine FR-03 (FS-01, DT-01) and FR-06 and FR-07 (FS-02), and the scenarios SC-01 to SC-03 are the scenario text that the acceptance tests PET-68 and PET-50 follow.

Dependencies list other requirements needed to satisfy the statement. Status describes delivery or available verification evidence at this baseline. Implemented features can still have release checks pending. Version identifies the most recent baseline that introduced or materially revised the statement. Use the IDs in test descriptions and evidence.

### Product requirements

| ID | Classification | Source | Rationale | Dependencies | Status at v1.6 | Version | Verification method |
| --- | --- | --- | --- | --- | --- | --- | --- |
| UR-01 | User / Functional | Simulated client, OQ-5 | Help applicants find eligible animals | FR-01 | Partial: browsing implemented, OQ-5 response remains open | 1.4 | As Applicant, list and open Available animals and confirm that non-Available records are hidden (PET-33). |
| UR-02 | User / Functional | Simulated client, CR-1 | Keep intake quick and confirm receipt | FR-03, FR-08 | Implemented | 1.4 | Submit for an Available animal. Check the acknowledgement and Submitted history (PET-36, PET-47). |
| UR-03 | User / Functional | Simulated client, OQ-3, PET-8 | Let applicants follow or stop their own cases | FR-04, NFR-01 | Implemented: own list and read (PET-38) and withdrawal (PET-37) | 1.4 | OwnApplicationsEndpointTests verifies tracking and owner-only access (PET-38). ApplicationWithdrawalEndpointTests verifies withdrawal by the owner and the 404 for another applicant (PET-37). |
| UR-04 | User / Functional | PET-7, animal state model (domain) | Keep shelter inventory accurate | FR-01, FR-02, FR-09 | Implemented | 1.4 | As Staff, create and edit an animal, mark it Unavailable with a reason and restore availability (PET-31, PET-32, PET-34). |
| UR-05 | User / Functional | Simulated client CR-2, instructor CHG-1 | Allow documented decisions after review | FR-05, FR-09, FR-11 | Implemented: review, decisions and CHG-1 home check | 1.4 | As Staff, start review, record Passed and approve one case. Reject another with a reason (PET-40, PET-41, PET-42, PET-72). |
| UR-06 | User / Functional | Simulated client CR-3, shelter audit needs (domain) | Give managers a reliable placement and decision record | FR-06, FR-07, FR-08, FR-09 | Implemented: history, finalization, closure and rejection audit; concurrent placement verified | 1.4 | As Manager, finalize an Approved application, verify closure of competing cases and read history (PET-43, PET-44, PET-48, PET-50). |
| FR-01 | System / Functional | PET-7, simulated OQ-5 | Keep a consistent animal inventory and visibility | FR-09 | Implemented; hidden-record response remains provisional | 1.1 | AnimalControllerTests and AnimalBrowseEndpointTests cover creation, editing, lookup, validation, filters and visibility (PET-31, PET-32, PET-33). |
| FR-02 | System / Functional | Animal state model (domain), PET-7 | Prevent states incompatible with placement | FR-01, FR-09 | Implemented | 1.0 | AnimalStatusTests and AnimalStatusEndpointTests cover allowed and forbidden transitions and marking Unavailable (PET-22, PET-34). |
| FR-03 | System / Functional | Simulated client CR-1, PET-8 | Acknowledge valid intake and prevent duplicate open cases | FR-01, FR-02, FR-08, FR-09 | Implemented | 1.0 | ApplicationSubmissionEndpointTests and ApplicationSubmissionConcurrencyTests cover accepted submission, history and rejection paths (PET-36, PET-47). |
| FR-04 | System / Functional | PET-8, application state model (domain), simulated OQ-3 | Give applicants control of their own cases | FR-03, FR-09 | Implemented: own list and read (PET-38), withdrawal (PET-37) and the "animal placed" closing reason (PET-44) | 1.1 | OwnApplicationsEndpointTests checks owner-only list and read, status and closing reason (PET-38). ApplicationWithdrawalEndpointTests checks withdrawal from Submitted and In Review with a recorded reason and history entry, 409 for the other five states, 404 for another applicant, 403 for Staff and Managers and 400 for a missing reason (PET-37). |
| FR-05 | System / Functional | Simulated client CR-2, instructor CHG-1 | Hold the animal only after an eligible approval | FR-02, FR-03, FR-08, FR-09, FR-11 | Implemented: review, decisions and CHG-1 | 1.3 | ApplicationReviewEndpointTests, ApplicationApprovalEndpointTests and ApplicationRejectionEndpointTests cover review, decisions, On Hold and reasons. ApplicationHomeCheckEndpointTests verifies 409 with no changes for missing or Failed checks (PET-72). |
| FR-06 | System / Functional | Simulated client CR-3, placement policy (domain), PET-10 | Complete a placement and close competing cases atomically | FR-02, FR-05, FR-08, FR-09 | Implemented: finalization (PET-43) and competing-case closure (PET-44); end-to-end acceptance verified (PET-50) | 1.0 | ApplicationFinalizationEndpointTests covers Manager-only finalization, history and rollback. ApplicationClosureOnFinalizationTests covers closing the other open applications with "animal placed", their history and the applicant's view. FinalizationLockOrderConcurrencyTests covers the lock order. PET-50 verifies the Luna scenario end to end. |
| FR-07 | System / Functional | Simulated client CR-3, one-placement rule (domain) | Prevent conflicting placements under sequential and concurrent requests | FR-06 | Implemented: sequential rejection and database uniqueness (PET-45), optimistic locking and concurrent finalization test (PET-46) | 1.0 | ApplicationClosureOnFinalizationTests checks the sequential conflict, separate audit and database uniqueness (PET-45), and two simultaneous requests (PET-46). `CompetingApplicationsAcceptanceTests` covers the combined acceptance scenario, including the race (PET-50). See FS-02 and SC-03. |
| FR-08 | System / Functional | Shelter audit needs (domain), PET-11 | Reconstruct decisions without recording rolled-back transitions | FR-09 | Implemented: status history, separate rejected-finalization audit and actor usernames for Staff and Managers (CHG-3) | 1.6 | StatusHistoryServiceTests and StatusHistoryEndpointTests cover recording and access, and that only Staff and Managers get usernames (PET-73). ApplicationClosureOnFinalizationTests covers the rejected-attempt audit and verifies no status history is added (PET-45). |
| FR-09 | System / Functional | Shelter role policy (domain), PET-9 | Keep protected actions within the permitted roles | None | Implemented | 1.0 | SecurityTests cover unauthenticated and forbidden requests and representative permitted actions (PET-39). |
| FR-10 | System / Functional | Simulated OQ-2, animal welfare (domain) | Give the manager case-specific advice before placement | FR-06, FR-09 | Deferred after the MVP (CHG-2) | 1.6 | None in the MVP. |
| FR-11 | System / Functional | Instructor CHG-1, simulated meeting D1 and D2 | Document a home check before approval | FR-03, FR-05 (review start), FR-09 | Implemented | 1.3 | ApplicationHomeCheckEndpointTests covers role permissions, latest-result replacement, 400/403/404/409 paths and unchanged application status (PET-72). |
| NFR-01 | System / Non-functional | Applicant privacy (domain), PET-12 | Protect personal and application data | FR-04, FR-08, FR-09 | Passed on RC1: 10 of 10 access checks | 1.4 | Two synthetic applicants verified owner access, cross-account 404s without protected fields, and isolated lists. [PET-51 results](nfr-results.md#release-candidate-results--25-december-2026). |
| NFR-02 | System / Non-functional | Simulated client CR-1, PET-12 | Keep browsing and submission responsive | FR-01, FR-03 | Passed on RC1 against the provisional 1,000 ms target | 1.4 | 30 successful requests per operation. p95: 83.68 ms browsing and 91.88 ms submission. [PET-51 results](nfr-results.md#release-candidate-results--25-december-2026). |
| NFR-03 | User / Non-functional | Course Swagger UI exercise, PET-12 | Demonstrate the workflow from the documented interface | UR-01, UR-02, UR-05, UR-06 | Passed on RC1: 6 of 6 in 3 min 49 s, zero interventions | 1.4 | [PET-51 participant record](nfr-results.md#nfr-03-participant-result) records eligibility, outcomes, time and assistance. |

### Organizational development

| ID | Classification | Source | Rationale | Dependencies | Status at v1.6 | Version | Verification method |
| --- | --- | --- | --- | --- | --- | --- | --- |
| NFR-04 | System / Non-functional | Course automated verification, PET-15 | Reproduce the build and test result locally and in CI | None | Passed on RC1: clean JDK 21 build and matching CI, 309 tests | 1.4 | [PET-51 build evidence](nfr-results.md#release-candidate-results--25-december-2026) and [PET-53 independent setup](pet-53-independent-setup.md). |
| ODR-01 | Organizational / Non-functional | Team Kanban policy and README review rules | Ensure every merge has an accountable review | NFR-04 | Policy recorded; enforcement gaps tracked by PET-65 | 1.4 | Compare review, CI and merge timestamps per merged PR. Align the Definition of Done with the revision-level check and record deviations in PET-65. |
