# Non-functional requirement verification

## Initial checks for the week 3 report

- Date: 17 December 2026 (Europe/Istanbul)
- Revision: `9428d1255006c3f0ee832e7bf4c010f2fb8aa9bf` on main
- Environment: Windows, Microsoft OpenJDK 21.0.9, Maven Wrapper, and the in-memory H2 test profile with synthetic accounts
- Baseline: [SRS v1.2](SRS.md#non-functional-requirements). Repeat the checks against the release candidate and the updated criteria from PET-70.

| Requirement | Check | Initial result |
| --- | --- | --- |
| NFR-01 · Access control | Run `StatusHistoryEndpointTests` as part of Maven verification. The owner can read their own application history. The request from a different authenticated Applicant receives HTTP 404. | Passed for the application history endpoint. All seven tests in the class passed. Direct application and status access will be checked against the release candidate. |
| NFR-04 · Repeatable build | Run `mvnw.cmd -B -ntp clean verify` from a clean worktree. Check that [CI](../.github/workflows/ci.yml) uses JDK 21 and runs the Maven wrapper's `verify` goal. | Passed. Maven reported 220 tests, zero failures, zero errors and zero skipped. [Main CI passed for the same revision](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50099019439). |

## Pre-release verification against SRS v1.4

- Date: 19 December 2026 (Europe/Istanbul)
- Source revision: `42c8bcb633fb28a28ec26bd23c7bd65faf2d600f` on `main`. The test worktree differs from that revision only in this report.
- Environment: Windows, Microsoft OpenJDK 21.0.9, Maven Wrapper, and the in-memory H2 test profile.
- Criteria: [SRS v1.4 NFR-01 through NFR-03](SRS.md#non-functional-requirements) and [NFR-04](SRS.md#organizational-development-requirements).

| Requirement | Evidence on `main` | Result |
| --- | --- | --- |
| NFR-01 · Access control | `OwnApplicationsEndpointTests` verifies that the owner can read the application with its status and reason, another authenticated Applicant gets 404 on direct lookup, and the own list excludes other applicants' records. `StatusHistoryEndpointTests` verifies owner access to history and 404 for another Applicant. The fixtures use synthetic accounts, animals and applications, including the account created in the test setup. | 12 application-read tests and 7 history tests passed. The two-way matrix and response-field checks in the deployed release candidate are pending. |
| NFR-04 · Repeatable build | `mvnw.cmd -B -ntp clean verify` in the fresh worktree. The [CI workflow](../.github/workflows/ci.yml) targets PRs and pushes to `main`, checks out the code, selects JDK 21, runs `./mvnw -B verify`, and publishes test reports. [Main CI on the source revision](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50391696249) completed successfully and has both the test and coverage artifacts. | Build passed. 265 tests ran with zero failures, errors or skips. Repeat at the release candidate revision. |

## Release candidate checks

`v1.0.0-rc1` is waiting for the PET-52 release and test-environment deployment. These checks remain pending on that build.

| Requirement | Planned verification | Status |
| --- | --- | --- |
| NFR-01 · Access control | Seed two synthetic applicants with at least one application each. Record both owners' application, status and history results, both cross-account 404 responses per direct route with no protected fields, and both lists with zero records from the other account. | Pending deployment |
| NFR-02 · Response time | Seed 100 animals and 100 applications. Warm up, then record 30 sequential requests per operation. Expect 30 HTTP 200s for browsing and 30 HTTP 201s for distinct eligible submissions. Sort successes per operation and use sample 29 for p95. Record environment, revision, sample counts, errors and the provisional threshold of 1,000 ms. | Pending deployment |
| NFR-03 · Swagger UI usability | Observe a human reviewer who did not implement the workflow and has not rehearsed the build. From the README, the reviewer finds an available animal, submits, starts staff review, records a Passed home check, approves, and finalizes as Manager. Record each outcome, time and assistance. Pass when all six tasks are complete within 30 minutes without intervention. | Pending deployment and participant run |
| NFR-04 · Repeatable build | Run the clean JDK 21 wrapper build on the release revision, record the test totals, and confirm the matching CI result and artifacts. | Pending release revision |

## Release candidate results — 25 December 2026

- Candidate: `v1.0.0-rc1`, `a8c4271907708c6441f6116a9ec20186198a7699`. [Release deployment and smoke test](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51783587141) passed.
- Local runtime: Windows 11, Intel Core i7-12700H, Docker 29.8.2 Linux VM (2 logical CPUs, 4,108,054,528 bytes of memory), Compose v5.5.1, PostgreSQL 16.16. The app image was rebuilt from the exact tagged source in an isolated loopback-only Compose project. The app heap limit was 512 MB.
- Measurements: 16:28 Europe/Istanbul. The database contained 100 synthetic animals and 100 synthetic applications before warm-up. The two Applicant accounts were synthetic. The additional account was created only in the local test database.

| Requirement | Result | Evidence |
| --- | --- | --- |
| NFR-01 · Access control | **Passed** | 10/10 checks. For each Applicant, own detail/status, history and own-list requests returned 200 and the expected records. All four cross-account detail/history requests returned 404 without protected response fields. Each list excluded the other account's records. |
| NFR-02 · Response time | **Passed against the provisional 1,000 ms target** | Sequential browse: 30/30 HTTP 200, p95 **83.68 ms**. Sequential submit: 30/30 HTTP 201, p95 **91.88 ms**. No unexpected responses. One warm-up for each operation was excluded. The submit warm-up used a separate eligible animal ID. The p95 is sample 29 of 30 successful timings, measured locally over HTTP including response reads. |
| NFR-03 · Swagger UI usability | **Passed.** One eligible participant, 6/6 tasks in 3 min 49 s with no interventions. [Participant result](#nfr-03-participant-result). | The Swagger UI page and OpenAPI document returned 200. All six workflow operations were present in the specification. A separate API smoke run verified Submitted → In Review → Passed home check → Approved and On Hold → Finalized and Adopted. This run provides no participant time or intervention evidence. |
| NFR-04 · Repeatable build | **Passed** | Clean checkout, Microsoft OpenJDK 21.0.9, `mvnw.cmd -B -ntp clean verify`: 309 tests, zero failures, zero errors, zero skips. The [same-revision CI run](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51781352164) passed with JDK 21 and uploaded the test and coverage reports. |

Run outputs: [access and smoke details](nfr-evidence/PET-51-rc1-nfr-kanit.json) and [62 raw timing samples including warm-up](nfr-evidence/PET-51-rc1-nfr02.csv). The local clean build log is retained separately.

To finish NFR-03, observe a human who did not implement the workflow or rehearse the candidate. Start timing when they open the tagged README. Record the outcome of each of the six Swagger UI tasks, total time and facilitator interventions. The pass criteria are six completed tasks in at most 30 minutes with zero interventions.

### NFR-03 attempt — blocked by an unseeded environment

- Reported session: 25 December 2026, 22:15–22:19, 3 minutes 45 seconds, no help reported. The participant's identity and eligibility were not confirmed in the supplied report.
- Step 1 was blocked. Applicant sign-in returned HTTP 200, but the animal list and Available filter returned HTTP 200 with an empty list. Steps 2–6 were not attempted.
- The reported URL on port 8080 reached a different Compose project from the restarting PET-51 app. Its PostgreSQL container was stopped, and the PET-51 app log showed that the database host could not be resolved. The old PET-51 app was stopped without removing its database volume.
- Retest preflight: the exact RC1 source (`a8c4271907708c6441f6116a9ec20186198a7699`) is running in a new loopback-only Compose project on port 18181. Health returned UP, Swagger UI returned HTTP 200, the Applicant list showed one synthetic Available animal, and the Applicant had no existing applications.
- Readability observations from the attempt: the README is missing the two animal read rows and example decision bodies, and some Swagger operations use controller-derived tags or lack summaries.
- This attempt did not establish acceptance. The eligible-participant retest is recorded below.

### NFR-03 participant result

- Participant: Ahmet Sözlü, usability tester (one participant). The team confirmed that he did not implement or rehearse the workflow and started timing when he opened the README.
- Candidate: `v1.0.0-rc1` (`a8c4271907708c6441f6116a9ec20186198a7699`), isolated seeded Compose environment, Swagger UI on port 18181.
- 25 December 2026, 22:23:20–22:27:09 (UTC+03:00). Total: **3 min 49 s**. Facilitator interventions: **0**.

| Task | Reported outcome |
| --- | --- |
| 1. Applicant sign-in and Available animal | Pass. Identity returned HTTP 200 with APPLICANT. Available search returned Atlas, ID 1. |
| 2. Submit and verify Submitted | Pass. Submission returned HTTP 201 and SUBMITTED. The applicant's list showed the same status. |
| 3. Staff sign-in and start review | Pass. Identity showed STAFF. Review returned HTTP 200 and IN_REVIEW. |
| 4. Record a Passed home check | Pass. The request returned HTTP 200 with result PASSED and recordedBy staff. |
| 5. Approve and verify On Hold | Pass. Approval returned APPROVED and the animal read returned ON_HOLD. |
| 6. Manager finalization and Adopted | Pass. Identity showed MANAGER. Finalization returned FINALIZED and ADOPTED. Follow-up reads confirmed ADOPTED and the application reason Adoption completed. |

**Result: passed.** All six tasks completed within 30 minutes with no intervention. Role switching did not cause an authentication cache issue. The initial blocked attempt is retained above. The participant reported non-blocking documentation and Swagger improvements: add animal-read routes and decision body examples to the README, use clearer Swagger tags and summaries, and document more error response schemas.
