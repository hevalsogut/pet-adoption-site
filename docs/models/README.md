# Adoption workflow UML models

These models accompany the [prioritized requirements](../prioritized-requirements.md). They describe the intended behavior for the MVP. PET-35 and PET-34 implement the application and animal transition rules respectively.

| Model | Editable PlantUML | Exported SVG | Traceability |
| --- | --- | --- | --- |
| Application state | [Source](application-state.puml) | [Image](application-state.svg) | FR-03–FR-08, FR-11, PET-35, PET-36–PET-38, PET-40–PET-46 |
| Animal state | [Source](animal-state.puml) | [Image](animal-state.svg) | FR-01, FR-02, FR-05, FR-06, PET-31, PET-34, PET-41, PET-43 |
| Use cases | [Source](use-cases.puml) | [Image](use-cases.svg) | FR-01, FR-03–FR-06, FR-08, FR-09, FR-11 (FR-10 deferred by CHG-2) |
| Domain classes | [Source](domain-class.puml) | [Image](domain-class.svg) | PET-31, PET-35, PET-39, PET-43–PET-47 |
| Submit an application | [Source](submit-application-sequence.puml) | [Image](submit-application-sequence.svg) | FR-03, FR-08, FR-09, PET-36, PET-74 |
| Finalize competing applications | [Source](finalize-placement-sequence.puml) | [Image](finalize-placement-sequence.svg) | FR-06, FR-07, FR-08, FR-09, PET-43–PET-46, PET-74 |

## Sequence diagrams

- **Submission ([FS-01 and DT-01](../SRS.md#fs-01-submit-an-application)).** `ApplicationService.submit` locks the animal before checking availability and duplicate open applications. A valid submission stores the Submitted application and its history together. The 409 paths for a non-Available animal and a duplicate open application leave those records unchanged. Evidence: [submission endpoint tests](../../src/test/java/com/petadoption/application/ApplicationSubmissionEndpointTests.java) and [concurrent submission tests](../../src/test/java/com/petadoption/application/ApplicationSubmissionConcurrencyTests.java).
- **Finalization ([FS-02 and SC-03](../SRS.md#fs-02-finalize-a-placement)).** `ApplicationFinalizationService.finalizeApplication` locks the animal before locking its applications in id order. The winning request finalizes its application, adopts the animal and closes open competitors in one transaction. The losing request reads the committed placement, returns 409 and records only the rejected attempt. The winner's closure of the competing application remains in status history. Evidence: [closure and rejected-attempt tests](../../src/test/java/com/petadoption/application/ApplicationClosureOnFinalizationTests.java). The two-request race test is tracked in PET-46.

## Proposed rules for review

- **Withdrawal.** The applicant can withdraw their own application from Submitted or In Review, with a reason. Approval starts shelter placement checks, so a withdrawal at that point requires shelter follow-up rather than the applicant action modeled here. Treat all other source states as forbidden for that action.
- **Open applications.** Submitted, In Review, and Approved are open. If another application is finalized for the same animal, the system closes each competing open application with the reason “animal placed.” Rejected, Withdrawn, Closed, and Finalized are terminal. Test an Approved competitor as well as a Submitted or In Review competitor.
- **Animal holds.** Approval moves an Available animal to On Hold. Additional approvals and ordinary review or rejection keep the current availability. The working assumption is manual Manager follow-up when a placement stalls. A release transition needs a rule for resolving the last Approved application. Both that rule and the timer remain open under [OQ-4](../meetings/open-questions.md).
- **Home check (CHG-1, SRS 1.3).** Staff or a Manager records a Passed or Failed home check with a note while the application is In Review. Only a Passed home check allows approval. See the [requirements change log](../requirements-change-log.md).
- **Veterinary input (CHG-2, SRS 1.6).** Recording a veterinary check (FR-10) is deferred after the MVP, so the model has no use case for it. The veterinarian participates indirectly: Staff mention advice that matters for a placement in the home check note. See the [requirements change log](../requirements-change-log.md#chg-2-veterinary-checks-deferred).

A successful placement atomically finalizes the winning application, marks the animal Adopted, closes competing open applications, and records history. An attempted second finalization must return 409 with no application or animal state change.

To regenerate the exports with PlantUML and Graphviz, run from the repository root:

```text
java -jar plantuml.jar -charset UTF-8 -tsvg docs/models/*.puml
```
