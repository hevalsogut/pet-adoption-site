# Requirements change log

This log records every change to the requirements baseline, starting from the first SRS baseline (version 1.0, 5 December 2026). Each change request gets a request ID (`CHG-<n>`) and stays here after it is implemented. The [SRS](SRS.md) document control table lists the matching SRS versions.

The candidate requirements CR-1 to CR-3 from the [simulated client meeting on 2 December](meetings/2026-12-02-first-client-meeting.md) are part of the first baseline. They are not change requests.

## Baseline history

| SRS version | Date | Jira | Kind of change | Requirements touched |
| --- | --- | --- | --- | --- |
| 1.0 | 2026-12-05 | PET-21 | First baseline | FR-01 to FR-10, NFR-01 to NFR-04 |
| 1.1 | 2026-12-05 | PET-24 | Clarifications from the peer review. No change in scope | FR-01, FR-04, FR-08, NFR-02, OQ-4 |
| 1.2 | 2026-12-10 | PET-49 | Added a measurement procedure. No change in scope | Core logic coverage |
| 1.3 | 2026-12-17 | PET-25 | Approved requirement change CHG-1 | FR-05 (changed), FR-11 (new) |
| 1.4 | 2026-12-18 | PET-70 | Requirements attributes and measurable verification | UR-01–UR-06 and ODR-01 added; NFR measurement criteria documented |
| 1.5 | 2026-12-19 | PET-71 | Detailed specifications and scenarios added. No change in scope | FR-03, FR-06, FR-07 (FS-01, FS-02, DT-01, SC-01 to SC-03) |
| 1.6 | 2026-12-22 | PET-73 | Requirement changes CHG-3 (implemented) and CHG-2 (deferral) | FR-08 (changed), FR-10 (deferred), OQ-2 (closed) |

## Change requests

| Request ID | Date | Requester | Reason | Affected requirements | Impact | Decision | Implementation status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CHG-1 | 2026-12-17 | Course instructor: change challenge in the course guide, Topic 16 ("an additional staff review criterion or approval step before placement") | The shelter must confirm that the applicant's home is suitable before an animal is held for them. Today an application can be approved with only a free-text reason. | FR-05 (changed), FR-11 (new), FR-08 (history of the approval is unchanged) | Medium. Changes the approve rule that is already implemented and merged (PET-41). One new endpoint, four new fields on the application, one migration. See the [impact analysis](#chg-1-impact-analysis). | **Approved.** An instructor-issued change challenge counts as an approved change. Presented in the [simulated week 3 client meeting on 17 December](meetings/2026-12-17-week-3-client-meeting.md) (PET-59): simulated client accepted it as written, a Failed result does not reject automatically, OQ-6 and OQ-7 opened. | SRS 1.3 and models updated (PET-25). Implemented in [PR #43](https://github.com/hevalsogut/pet-adoption-site/pull/43) under PET-72, with [regression evidence](tdd/requirement-change-1.md) and [CI checks](https://github.com/hevalsogut/pet-adoption-site/pull/43/checks). |
| CHG-2 | 2026-12-21 | Simulated shelter manager (played by Claude Code) in the [client meeting on 21 December](meetings/2026-12-21-client-meeting.md), decision D3 | Veterinary checks stay outside the system for now. A vet's advice that matters for a placement is mentioned in the home check note. This answers OQ-2. | FR-10 (deferred after the MVP), OQ-2 | Low: FR-10 has no implementation, so no code, data or test changes. See the [impact analysis](#chg-2-impact-analysis). | **Accepted: deferred after the MVP.** Accepted by the simulated client on 21 December. Hasan confirmed it for the team on 22 December (PET-73); Heval and Veli confirm it in the review of the pull request. | Documents only: SRS 1.6 and the use case model updated (PET-73). FR-10 is not implemented. |
| CHG-3 | 2026-12-21 | Simulated shelter manager (played by Claude Code) in the [client meeting on 21 December](meetings/2026-12-21-client-meeting.md), decision D8. Seen in the workflow demo. | The status history shows the actor only as a number (`actorId`). Staff and Managers who check a decision need to see who acted by name. | FR-08 (changed), NFR-01 (checked, unchanged) | Low. One field is added to two existing responses that are already implemented (PET-48). No migration, and no existing field changes. See the [impact analysis](#chg-3-impact-analysis). | **Accepted, for Staff and Managers only.** Hasan decided this for the team on 22 December (PET-73); Heval and Veli confirm it in the review of the pull request. This is the second requirement change. Applicants do not see usernames: the client asked for them for Staff and Managers, and the names of shelter employees are not needed to follow an application. | SRS 1.6 and the domain model updated, implemented with tests in PET-73. Evidence: [red](tdd-evidence/PET-73-red.txt), [green and fault injection](tdd-evidence/PET-73-green.txt). |

## CHG-1: home check before approval

### Request

Before Staff or a Manager can approve an application, a home check result must be recorded for it. Only a passed home check allows approval. This adds a staff review criterion before placement, as the course guide's Topic 16 challenge asks.

The change modifies a rule that is already implemented: approval (FR-05, PET-41, merged 17 December). It therefore also counts as the course's "change to an existing implemented rule".

### New and changed rules

- **FR-11 (new, Must).** Staff or a Manager records the home check result of an application that is In Review: `PASSED` or `FAILED`, with a required note. The result, note, actor and time are stored on the application. Recording again while the application is In Review replaces the earlier result. Missing result or note returns 400. An unknown application returns 404. An application in any state other than In Review returns 409. An Applicant gets 403. Nothing is saved when the request fails.
- **FR-05 (changed).** Approval additionally requires a recorded home check result of `PASSED`. Without a result, or with `FAILED`, approval returns 409 and neither the application, the animal nor the history changes. Rejection does not need a home check. A failed home check does not reject the application by itself; Staff reject it with a reason as before.
- Recording a home check does not change the application status, so it creates no status-change entry (FR-08 is unchanged). The stored actor and time are the audit record for the check.

**Known MVP limitation (PET-26-03).** Recording a new home check replaces the previous result, note, actor and time. Status history retains application status changes, so it cannot reconstruct earlier home check results. Asked in the [client meeting on 21 December](meetings/2026-12-21-client-meeting.md) (PET-63): the simulated client does not need earlier results in the MVP, because the latest note can say what changed (decision D7). No change request.

### CHG-1 impact analysis

| Area | Item | Impact |
| --- | --- | --- |
| Requirements | FR-05 | Changed: approval needs a passed home check |
| Requirements | FR-11 | New: record the home check result |
| Requirements | FR-08, FR-09 | Unchanged rules. FR-09 applies to the new endpoint (401, 403 for Applicants) |
| Requirements | FR-10 | Unchanged. The veterinary check stays a targeted, separate check before finalization |
| Models | [Application state](models/application-state.puml) | The In Review → Approved transition gets the guard "home check passed" and a self-transition for recording the check |
| Models | [Domain classes](models/domain-class.puml) | `Application` gets the home check fields and the `HomeCheckResult` enum |
| Models | [Use cases](models/use-cases.puml) | New use case "Record home check" for Staff and Managers, recorded separately. A recorded Passed home check is a precondition for approval, noted on "Review and decide application" |
| Stories | PET-41 (Done) | The approve rule it implemented changes. Not reopened; the change is done in PET-72 |
| Stories | PET-72 (Veli) | Implements CHG-1 with tests |
| Stories | PET-43, PET-44, PET-45, PET-46, PET-50 | Their tests and scenarios approve applications, so the setup must record a passed home check first |
| Stories | PET-68, PET-74 | Acceptance scenarios and sequence diagrams include the home check step |
| Stories | PET-55, PET-63 | The demo script records a home check before approving |
| Code | `ApplicationDecisionService.approve` | Checks the home check result before changing any state |
| Code | `AdoptionApplication`, new `HomeCheckResult` enum | New fields: result, note, recorded by, recorded at |
| Code | New endpoint, suggested `PUT /api/applications/{id}/home-check` | Body `{"result": "PASSED", "note": "..."}`, returns the application |
| Code | `SecurityConfig` | The new endpoint is for Staff and Managers |
| Data | New Flyway migration | Adds the home check columns to `adoption_application`. It takes the next free number when it merges (V7 or later). Existing rows get no result. Applications already Approved stay Approved |
| Tests | `ApplicationApprovalEndpointTests` | Existing approval tests record a passed home check first. New regression tests: approval without a home check and with `FAILED` return 409 and save nothing |
| Tests | New home check endpoint tests | 200 for Staff and Manager, 400, 403, 404, 409 for a non-In Review application, replacing an earlier result |
| Docs | README endpoint table | New endpoint and the extra approval condition |

The [PET-72 regression record](tdd/requirement-change-1.md) shows the original rule, the failing tests and the verification of the implemented change.

## CHG-2: veterinary checks deferred

### Request

The simulated shelter manager answered OQ-2 on 21 December: veterinary checks stay outside the system for now. If a vet's advice matters for a placement, Staff mention it in the home check note, which FR-11 already requires.

### Decision

FR-10 (priority Should) is deferred after the MVP. It keeps its ID, so it can return in a later release. The reason is value against time: no card implements it, the home check note already covers the need, and the feature would add a new record and a rule for outstanding checks two days before the project ends. Finding R-03 of the [PET-60 review](reviews/2026-12-17-simulated-external-review.md) had recommended waiting for the client's answer to OQ-2.

### CHG-2 impact analysis

| Area | Item | Impact |
| --- | --- | --- |
| Requirements | FR-10 | Deferred after the MVP. Priority changes from Should to Won't for this release |
| Requirements | FR-11 | Unchanged. The home check note is the place for a vet's advice |
| Requirements | FR-02 | Unchanged. Staff can still mark an animal Unavailable at a veterinarian's request |
| Requirements | OQ-2 | Closed |
| Models | [Use cases](models/use-cases.puml) | "Record targeted veterinary input" and "Verify veterinary outcome" removed. The veterinarian stays as an indirect participant who advises Staff |
| Stories | None | FR-10 never had a card |
| Code, data, tests | None | Nothing was implemented |

## CHG-3: actor username in the status history

### Request

In the workflow demo on 21 December, the history showed `"actorId": 2` for the person who acted. Staff and Managers read this record when they check a decision, and they need to see who acted by name.

The client in that meeting was played by Claude Code, so this is simulated feedback. The observation itself comes from the running application: the [demo script](meetings/2026-12-21-workflow-demo.md) lists it among the limits seen in the rehearsal.

### Source of the change

PET-73 asks for a second change that comes from real feedback and is not invented to fill the report. Veli asked in the review of [#54](https://github.com/hevalsogut/pet-adoption-site/pull/54#pullrequestreview-6459498536) for feedback from a real person, or for the instructor's confirmation. What is on record:

| Date | Who | What |
| --- | --- | --- |
| 21 December | Demo rehearsal and demo (Hasan, with Claude Code) | The history shows the actor as a number (`actorId`), not as a username |
| 21 December | Heval, team member, in the [review of #51](https://github.com/hevalsogut/pet-adoption-site/pull/51#pullrequestreview-6444634554) | Ran the 18 demo steps again on a clean stack and confirmed that "the history shows only `actorId`" |
| 21 December | Simulated shelter manager (played by Claude Code), decision D8 | The request: show the username |
| 22 December | Heval, author of the PET-73 card, in the [review of #54](https://github.com/hevalsogut/pet-adoption-site/pull/54#pullrequestreview-6459751948) | The criterion was meant to stop a made-up change. The card names PET-63 and PET-60 as sources, and Heval considers it met |

Limits of this record: Heval confirmed the observation but did not make the request, and prepared both reviews with Claude Code. The only request comes from the simulated client. No person outside the team has asked for the change, and the instructor has not been asked yet whether this source is enough. If the answer is no, CHG-3 stays as an implemented improvement and this section records the answer.

### New and changed rules

- **FR-08 (changed).** For Staff and Managers, each entry of an application's or animal's history also contains `actorUsername`, the username of the person who acted. `actorId` stays.
- For an Applicant, the history of their own application stays as it was: `actorId` without `actorUsername`. The field is left out of the response, in the same way as `homeCheck` in the application response (OQ-6).
- What is stored does not change. The username is read from the user account when the history is requested.

### CHG-3 impact analysis

| Area | Item | Impact |
| --- | --- | --- |
| Requirements | FR-08 | Changed: Staff and Managers see the actor's username |
| Requirements | FR-09, NFR-01 | Unchanged rules. A test checks that Applicants do not receive usernames |
| Requirements | UR-06 | Unchanged. The change makes the decision history easier to check |
| Models | [Domain classes](models/domain-class.puml) | `UserAccount` shows its `username`, which the code already had |
| Models | State, use case and sequence diagrams | Not affected by CHG-3 |
| Stories | PET-48 (Done) | The response it implemented gets one field. Not reopened; the change is done in PET-73 |
| Stories | PET-68 (Done) | Its acceptance tests check `actorId`, which stays, and pass unchanged |
| Stories | PET-50, PET-55 | The Luna test and the demo can show who acted by name |
| Code | `StatusHistoryEntry`, `StatusHistoryReader` | New field `actorUsername`, filled only for Staff and Managers |
| Code | `StatusChangeRepository` | The two history queries load the actor together with the entries, so the username does not cost one query per user |
| Data | None | No migration. `status_change` already references the user account |
| Tests | `StatusHistoryEndpointTests` | New: Staff and Managers get the username in both histories; the Applicant does not |
| Docs | README endpoint table | The two history endpoints were missing and are added with the new rule |
