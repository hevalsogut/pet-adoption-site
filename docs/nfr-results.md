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

## Release candidate checks

| Requirement | Planned verification | Status |
| --- | --- | --- |
| NFR-01 · Access control | Repeat the cross-applicant checks on the release candidate and verify the application, status, and history routes. | Pending |
| NFR-02 · Response time | Seed 100 animals and 100 applications, warm up, and run 30 measured requests per operation. Record errors and p95 for browsing and submission against the SRS target. | Pending |
| NFR-03 · Swagger UI usability | Have a reviewer follow the README and complete the workflow as Applicant, Staff, and Manager, including finalization. Record the revision, roles, and outcome. | Pending |
| NFR-04 · Repeatable build | Repeat the clean wrapper build and confirm CI for the release revision. | Pending |
