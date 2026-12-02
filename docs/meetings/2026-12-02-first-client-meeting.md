# First client meeting (simulated)

> **Simulation only.** The date, attendance, dialogue, findings, and decisions below describe a role-play for PET-19.

- **Simulated date** — 2 December 2026 (Europe/Istanbul)
- **Simulated participants** — shelter manager (client), requirements lead (facilitator and note-taker), backend developer, and QA reviewer
- **Simulated purpose** — Review the first adoption workflow, present CR-1 through CR-3, and decide where extra checks belong.

## Simulated discussion and findings

- **Simulated — shelter manager.** Applicants should be able to apply quickly for an available animal and immediately know their submission was received. Long forms and repeated requests for information may cause applicants to abandon the process.
- **Simulated — QA reviewer, relaying the applicant perspective.** Ask for the minimum information needed to start review. Show the applicant that the application is pending and provide a clear next step if more information is needed.
- **Simulated — shelter manager, representing manager and veterinarian concerns.** The shelter needs enough time to review the match and may need clinical input for an animal with flagged health or care needs. Staff should record the reason for the approval so the manager can verify the decision before finalizing.
- **Simulated — backend developer.** Fast submission and careful placement can coexist if they happen at different stages. Collect the initial application first, then conduct staff review and any case-specific veterinary checks before manager finalization. A blanket veterinary check at submission adds waiting for every applicant, while skipping review would remove a placement safeguard.
- **Simulated — shelter manager response.** Keep initial submission short, preserve staff review and manager finalization, and plan for veterinary input when a case warrants it. The trigger and how staff record completion remain open.

## Candidate requirements presented to the simulated client

| ID | Simulated team presentation | Simulated shelter manager decision |
| --- | --- | --- |
| CR-1 | An applicant can submit an application for an Available animal. Reject a submission for any other animal status and a second open application from the same applicant for the same animal. Record successful submissions in history. | Accepted. Acknowledge successful submission promptly and show it as Submitted. |
| CR-2 | Staff or a manager can approve an In Review application with a required reason. Record who approved it, when, and why, and move the animal to On Hold. | Accepted. On Hold gives the shelter time to complete placement checks before the manager finalizes. |
| CR-3 | Only a manager can finalize an Approved application. Finalization makes the animal Adopted and closes other open applications for it with the reason “animal placed.” At most one application per animal can be finalized, including when two requests arrive together. | Accepted. A competing finalization must fail without changing application or animal state. |

## Simulated decisions and follow-up

- **Simulated — D1.** Separate quick intake from review. Applicants can submit and receive acknowledgment before staff complete their checks. Staff record the approval reason, and managers retain final placement authority.
- **Simulated — D2.** Use targeted veterinary input for flagged cases. Staff coordinate and record the input, and the manager verifies that any requested check is complete before finalizing. The MVP uses the existing Applicant, Staff, and Manager roles.
- **Simulated — D3.** Carry the accepted candidates into the prioritized requirements work. The requirements lead will revisit the outstanding items with the simulated shelter manager and document any changes. See the [open questions log](open-questions.md).

Requirement references — [CR-1 / PET-36](https://hevalsogut.atlassian.net/browse/PET-36), [CR-2 / PET-41](https://hevalsogut.atlassian.net/browse/PET-41), [CR-3 / PET-45](https://hevalsogut.atlassian.net/browse/PET-45).
