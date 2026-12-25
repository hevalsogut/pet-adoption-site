# Release, test deployment and rollback

PET-18, PET-52. This guide explains how a version of the app is released, deployed to the test environment, checked and rolled back, and how its database is backed up and restored.

## Overview

| Step | Where | What happens |
| --- | --- | --- |
| 1. Tag | Your machine | A tag `v<major>.<minor>.<patch>`, or `v<major>.<minor>.<patch>-rc<number>` for a release candidate, is pushed for a commit on `main`. |
| 2. Build | GitHub Actions (`release.yml`) | The tests run (`./mvnw verify`). Then the image `ghcr.io/hevalsogut/pet-adoption-site:<version>` is built. |
| 3. Deploy to test | GitHub Actions | `scripts/deploy-test.sh <version>` starts the image and PostgreSQL 16 with Docker Compose. |
| 4. Smoke test | GitHub Actions | `scripts/smoke-test.sh` waits until `/actuator/health` returns `{"status":"UP"}`. |
| 5. Publish | GitHub Actions | The image is pushed to GitHub Container Registry. This step runs only if steps 2–4 pass. |

A failed test, deployment or smoke test stops the workflow, and no image is published. The workflow also refuses a tag that points to a commit that is not on `main`.

A pull request that changes the release files (`release.yml`, `scripts/`, `deploy/`, `Dockerfile` or `compose.yaml`) runs steps 2–4 as a rehearsal. It uses the version `0.0.0-pr<number>` and publishes nothing. A broken release pipeline therefore shows up in review, not on release day.

## 1. Release a version

Versions follow `major.minor.patch`. Raise the patch number for fixes and the minor number for new features. `1.0.0` is the final release (PET-54).

```
git checkout main
git pull
git tag -a v0.1.0 -m "Release 0.1.0"
git push origin v0.1.0
```

Follow the run under **Actions → Release** on GitHub. When it is green, the image `ghcr.io/hevalsogut/pet-adoption-site:0.1.0` is under **Packages** in the repository.

Never move or reuse a tag. If a release is broken, fix it on `main` and release the next patch version.

### Release candidate

A release candidate goes through the same workflow before the final tag, so problems show up while the final version number is still free:

```
git tag -a v1.0.0-rc1 -m "Release candidate 1 for 1.0.0"
git push origin v1.0.0-rc1
```

It publishes the image `1.0.0-rc1`. If the candidate has a problem, fix it on `main` and tag `v1.0.0-rc2`. The conditions for the final tag are in the [Definition of Done](kanban-policies.md#release-ready-version--tag).

## 2. The test environment

The test environment is the Compose project `pet-adoption-test`. It runs on one machine: the GitHub Actions runner during a release, or any team member's machine with Docker. It uses `compose.yaml` with the settings from [`deploy/test.env`](../deploy/test.env):

| Setting | Test environment | Development |
| --- | --- | --- |
| App | http://localhost:8180 | http://localhost:8080 |
| PostgreSQL | localhost:5434 | localhost:5433 |
| Image | `ghcr.io/hevalsogut/pet-adoption-site:<version>` | `pet-adoption:local` (built from the source) |

Because the ports and the project name differ, the test environment and a development setup can run side by side. It contains synthetic data only. A variable set in your shell overrides the value in `deploy/test.env`, for example `DB_PASSWORD`.

## 3. Deploy a released version by hand

Run the commands in Git Bash on Windows, or in a terminal on macOS or Linux.

1. Log in to the registry once. The repository is private, so its images are private as well. Create a GitHub personal access token (classic) with the `read:packages` scope, then:

   ```
   docker login ghcr.io -u <your GitHub username>
   ```

   Paste the token when Docker asks for the password.

2. Deploy the version:

   ```
   scripts/deploy-test.sh 0.1.0
   ```

   The script pulls the image if it is not on your machine yet. It starts the database and the app, then runs the smoke test. It ends with `Version 0.1.0 is deployed to the test environment.` and exit code 0.

3. You can repeat the smoke test at any time:

   ```
   scripts/smoke-test.sh http://localhost:8180
   ```

Useful commands:

```
docker compose -p pet-adoption-test --env-file deploy/test.env ps          # what is running, which version
docker compose -p pet-adoption-test --env-file deploy/test.env logs -f app # app log
docker compose -p pet-adoption-test --env-file deploy/test.env down        # stop; the data stays
docker compose -p pet-adoption-test --env-file deploy/test.env down -v     # stop and delete the data
```

## 4. Rollback

### Automatic

When Docker Compose cannot start a new version, or its smoke test fails, `deploy-test.sh` does the following:

1. It prints the last 50 lines of the app log.
2. It deploys the version that was running before, and runs the smoke test again.
3. It exits with code 1, so the failure is still visible.

Example from the PET-18 check, where a deliberately broken version 0.0.2 was deployed over 0.0.1:

```
Smoke test FAILED: http://localhost:8180/actuator/health did not report UP within 30s.
Deployment of 0.0.2 failed. Last app log lines:
...
Rolling back to the previous version 0.0.1.
Smoke test passed: http://localhost:8180/actuator/health returned {"status":"UP"}
Rolled back: version 0.0.1 is running again.
```

If Compose could not start the version, the script says `Docker Compose could not start version <version>.` and does not run the smoke test for it. Until PET-52 it did, and the old version could pass the test for the new one ([D-04](defects.md#d-04-a-failed-deployment-can-be-reported-as-deployed)).

The automatic rollback only works if another version was running before. On the first deployment there is nothing to go back to.

### By hand

To go back to an earlier version, for example because a feature is wrong even though the app is healthy, deploy that version again:

```
scripts/deploy-test.sh 0.1.0
```

Published images are never deleted or overwritten, so every released version stays available. To find the version numbers, list the tags with `git tag --list 'v*'`.

### Rollback and the database

Rolling back changes the app, not the database. Flyway migrations from the newer version stay applied, and the older app starts anyway: Flyway ignores migrations it does not know.

This is safe only if migrations are backward compatible. So add columns and tables, but do not rename or drop anything that the previous release still uses. Remove old columns in a later release. If a migration cannot be made compatible, write that in the release's pull request. Rolling back past it then needs a [database backup](#5-backup-and-restore).

## 5. Backup and restore

Take a backup before you deploy a new version. The test environment must be running:

```
scripts/backup-db.sh                       # backups/<date>-<time>.dump
scripts/backup-db.sh before-1.0.0.dump     # or a name of your choice
```

The script never overwrites a file, and it checks that the backup is readable. `backups/` is ignored by Git.

To go back to an earlier version **and its data**:

```
scripts/restore-db.sh before-1.0.0.dump
scripts/deploy-test.sh 0.1.0
```

- **Everything saved after the backup is lost.** Take a new backup first if you may need that data.
- The restore stops the app and leaves it stopped. Deploy the version that the backup belongs to. A newer version also works: Flyway then applies the missing migrations.
- The backup goes into a new database first, and the current one is replaced only if that worked. A broken file changes nothing.

Which way back to use:

| Situation | What to do |
| --- | --- |
| The new version is wrong, its migrations are backward compatible | Deploy the previous version. No data is lost. |
| The previous version cannot work with the new schema, or data was damaged | Restore the backup, then deploy the previous version. |

## 6. Rehearsal of 25 December 2026

Run with Docker Compose, from `0.1.0` (schema 6) to `1.0.0-rc1` (schema 9) and back. Output: [PET-52-rehearsal.txt](tdd-evidence/PET-52-rehearsal.txt).

| Step | Result |
| --- | --- |
| Deploy `0.1.0`, take a backup, deploy `1.0.0-rc1` | Both passed the smoke test. Flyway applied V7 to V9. The [demo script](demo/final-demo.md) passed 39 of 39 checks. |
| Deploy a version whose image does not exist | The old script reported it as deployed (D-04). The fixed script exited with 1 and kept `1.0.0-rc1`. |
| Deploy a version that exits at start | Automatic rollback to `1.0.0-rc1`, exit code 1. |
| Roll back by hand to `0.1.0`, database left at schema 9 | The old version started. Listing, creating and updating an animal worked, and no data was lost. |
| Restore a damaged backup file | Refused. The data did not change, and the app kept running. |
| Restore the first backup, deploy `0.1.0` | Schema 6 and the data from before the candidate. |
| Restore the candidate's backup, deploy `1.0.0-rc1` | The restored data was the same as in the backup file, and the demo script passed again. |

**Limits:** the images were built on the machine of the rehearsal, because the tag `v1.0.0-rc1` did not exist yet. The rollback to `0.1.0` was checked for the animal list, creation and update only.

## Files

| File | Purpose |
| --- | --- |
| `.github/workflows/release.yml` | Release pipeline: tag check, tests, image, test deployment, smoke test, publish |
| `scripts/deploy-test.sh` | Deploys a version to the test environment, smoke tests it and rolls back on failure |
| `scripts/backup-db.sh`, `scripts/restore-db.sh` | Save the test database to a file and bring it back |
| `scripts/release-version.sh` | Checks a release tag and gives its version |
| `scripts/tests/` | Tests of the deployment and tag scripts; they need no Docker, and CI runs them |
| `scripts/smoke-test.sh` | Waits for `/actuator/health` to report `UP` |
| `deploy/test.env` | Settings of the test environment |
| `compose.yaml` | App and database services; `APP_IMAGE` and `APP_VERSION` choose the image |
| `Dockerfile` | Builds the image (PET-17) |
