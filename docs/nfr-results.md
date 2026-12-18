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
