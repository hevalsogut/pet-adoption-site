# CI failure exercise

PET-76. The course guide (section 8) asks for at least one failed pipeline, with its cause and its fix. Until 19 December 2026 no CI run had failed: 88 runs passed and 9 were cancelled by a newer push. So this is a **controlled failure exercise**, not a genuine failure. The fault was put in on purpose, labelled as such, and only on the feature branch `PET-76-ci-failure-drill` ([#44](https://github.com/hevalsogut/pet-adoption-site/pull/44)). It never reached `main`.

## Summary

| | Commit | CI run | Result |
| --- | --- | --- | --- |
| Controlled fault | [`a03c6fb`](https://github.com/hevalsogut/pet-adoption-site/commit/a03c6fb60add959a3082073db2c3c1c55452bb1d) | [50502698547](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502698547) | Failed. 265 tests ran and 1 failed. |
| Corrective change | [`fe686cc`](https://github.com/hevalsogut/pet-adoption-site/commit/fe686ccc3a79a2bee32b817964d8ca0e2212dfb2) | [50502872486](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502872486) | Passed. 265 tests ran and none failed. |

Both runs took about 1 minute 15 seconds. The fix was pushed 27 seconds after the failed run ended.

## The fault

`HealthEndpointTests.healthEndpointReportsUp` calls `/actuator/health`. The fault commit changed the expected status from `UP` to `DOWN` and marked the line with a `PET-76 CONTROLLED FAULT` comment. The commit message and the pull request title say the same. The application code was not changed.

```diff
+	// PET-76 CONTROLLED FAULT: this assertion is wrong on purpose to make CI fail.
+	// It is reverted by the corrective commit and must never reach main.
 	@Test
 	void healthEndpointReportsUp() throws Exception {
 		mockMvc.perform(get("/actuator/health"))
 			.andExpect(status().isOk())
-			.andExpect(jsonPath("$.status").value("UP"));
+			.andExpect(jsonPath("$.status").value("DOWN"));
```

## What the pipeline did

The `Build and test` job of run [50502698547](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502698547/job/155829344659):

| Step | Result | Why |
| --- | --- | --- |
| Check out code, Set up JDK 21 | Success | |
| Build and run tests (`./mvnw -B verify`) | **Failure** | Surefire found a failing test, so Maven stopped in the `test` phase. The jar was not packaged and the JaCoCo report was not generated. |
| Upload test reports | Success | The step has `if: always()`, so the test results are published even when the build fails. The `test-reports` artifact (50 files) contains the failing test's report. |
| Upload JaCoCo coverage report | Skipped | The step depends on the build passing, so no coverage report is published for a broken build. |

The pull request showed the `Build and test` check as failed. Branch protection is not available on our free private repository, so GitHub itself does not block the merge. The [Definition of Done](kanban-policies.md#definition-of-done) (item 4, CI green) and the reviewers stop a red pull request from being merged.

## Failure output

From the job log (Maven output; Surefire's stack trace shortened):

```text
[ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 0.040 s <<< FAILURE! -- in com.petadoption.HealthEndpointTests
[ERROR] com.petadoption.HealthEndpointTests.healthEndpointReportsUp -- Time elapsed: 0.017 s <<< FAILURE!
java.lang.AssertionError: JSON path "$.status" expected:<DOWN> but was:<UP>
	at org.springframework.test.util.AssertionErrors.fail(AssertionErrors.java:61)
	at org.springframework.test.util.AssertionErrors.assertEquals(AssertionErrors.java:128)
	...
	at com.petadoption.HealthEndpointTests.healthEndpointReportsUp(HealthEndpointTests.java:26)
[ERROR] Failures:
[ERROR]   HealthEndpointTests.healthEndpointReportsUp:26 JSON path "$.status" expected:<DOWN> but was:<UP>
[ERROR] Tests run: 265, Failures: 1, Errors: 0, Skipped: 0
[ERROR] BUILD FAILURE
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.5.6:test (default-test) on project pet-adoption: There are test failures.
```

## Diagnosis

1. **Which step failed?** The run page shows `Build and run tests` as failed. The steps before it passed, so the checkout and the JDK setup are not the cause.
2. **Is it a compile error, a test error or a test failure?** The summary says `Failures: 1, Errors: 0`. So the code compiled and the application context started. One assertion did not hold.
3. **Which test?** `HealthEndpointTests.healthEndpointReportsUp`, line 26. The same report is in the `test-reports` artifact (`com.petadoption.HealthEndpointTests.txt`), so it can be read without the log.
4. **Is the code or the test wrong?** The health endpoint answered `UP` with status 200. That is the expected behaviour: the release smoke test (`scripts/smoke-test.sh`) waits for exactly `{"status":"UP"}`. All 264 other tests passed. So the application is healthy, and the test's expectation `DOWN` is wrong.
5. **Where did it come from?** `git log -p` on the test file shows that commit `a03c6fb` changed `UP` to `DOWN`. It is the labelled controlled fault.

## Corrective change

Commit [`fe686cc`](https://github.com/hevalsogut/pet-adoption-site/commit/fe686ccc3a79a2bee32b817964d8ca0e2212dfb2) reverts `a03c6fb`. The assertion expects `UP` again and the fault comment is removed. After it, `HealthEndpointTests.java` is the same as on `main`.

## Green run after the fix

Run [50502872486](https://github.com/hevalsogut/pet-adoption-site/actions/runs/50502872486) on `fe686cc`: all steps passed, including both uploads.

```text
[INFO] Tests run: 265, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## What we learned

- A failing test stops the build, and the coverage report is not published, so a broken build cannot look healthy.
- The test reports are still published, so a failure can be diagnosed from the artifact without running the tests again.
- Reading `Failures` and `Errors` in the Surefire summary first tells you quickly whether the cause is an assertion or a crash.
- GitHub does not block merging a red pull request in our repository. The check before merging (Definition of Done item 4) matters for that reason.
