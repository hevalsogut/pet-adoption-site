# Recovery: failed deployment, rollback, backup and restore

PET-52. What to do when a release goes wrong or data is lost, and the evidence that it works. Releasing and deploying are in the [deployment guide](deployment.md). All commands run in the project folder, in Git Bash on Windows or in a terminal on macOS or Linux, and use the test environment `pet-adoption-test`.

## 1. Which way back

| Situation | What to do | Data |
| --- | --- | --- |
| A new version does not start or fails the smoke test | Nothing: `deploy-test.sh` rolls back by itself and exits with 1. Read the log lines it prints. This works only if another version was running before; on a first deployment there is nothing to go back to. | Kept |
| A new version runs but is wrong | Deploy the previous version: `scripts/deploy-test.sh 0.1.0` | Kept |
| The previous version cannot work with the new schema | [Restore](#3-restore) the backup from before the new version, then deploy the previous version | Back to the backup |
| Data was lost or damaged | [Restore](#3-restore) the last good backup, then deploy the version it belongs to | Back to the backup |

## 2. Back up the database

Take a backup **before you deploy a new version**. The test environment must be running:

```
scripts/backup-db.sh backups/before-1.0.0.dump
```

Without a name, the file is `backups/<date>-<time>.dump`. The script never overwrites a file, and it checks that the backup is readable. Git ignores `backups/`, so copy a backup that you need to keep to another place.

## 3. Restore

```
scripts/restore-db.sh backups/before-1.0.0.dump
scripts/deploy-test.sh 0.1.0
```

1. **Everything saved after the backup is lost.** The script does not save the current data first. Run `scripts/backup-db.sh` before it if you may need that data.
2. The backup goes into a new database first. The current one is replaced only if that worked, so a damaged file changes nothing.
3. The app is stopped and stays stopped. Deploy the version that the backup belongs to with `deploy-test.sh`, which ends with a smoke test. `restore-db.sh` does not run one.

## 4. Flyway migrations and data compatibility

**An older image does not undo a newer migration.** Flyway only moves forward. When version 0.1.0 (migrations V1 to V6) is deployed over a database of 1.0.0-rc1 (V1 to V9), the tables stay at version 9. The older app still starts, because Flyway ignores applied migrations that are newer than the ones it knows.

Whether the older app also works depends on the migrations:

| Migration | What it adds | Effect on 0.1.0 |
| --- | --- | --- |
| V7 | Home check of an application | None: 0.1.0 has no endpoint for applications |
| V8 | One finalization per animal, and the table of rejected finalizations | None, for the same reason |
| V9 | `pet.version`, `NOT NULL` with default 0 | 0.1.0 does not know the column. New animals get the default, so creating an animal works |

So a rollback from 1.0.0-rc1 to 0.1.0 needs no restore. A migration that renames or drops something the older version uses would break it. In that case backup and restore is the way back: the backup from before the new version contains the old tables, the old data and the old Flyway history, so the older version finds exactly the database it knows. The price is the data saved since the backup. The rule for writing migrations is in the [deployment guide](deployment.md#rollback-and-the-database).

## 5. Evidence: rehearsal of 25 December 2026

Commands, output and times: [PET-52-recovery.txt](tdd-evidence/PET-52-recovery.txt). The data fingerprint is a checksum of all rows.

| Step | Result | Data fingerprint |
| --- | --- | --- |
| 1–2. Deploy the released version `0.1.0`, add an animal, back up | Smoke test passed | `02352d99…` |
| 3–4. Deploy `1.0.0-rc1`, run the [demo script](demo/final-demo.md), back up | Smoke test passed, 39 of 39 demo checks, V7 to V9 applied | `5ff2cc17…` |
| 5. Deploy a version that exits at start | Rolled back to `1.0.0-rc1` by itself, smoke test passed, exit code 1 | `5ff2cc17…`, unchanged |
| 6. Roll back to `0.1.0` | **Smoke test passed on the restored version.** The schema stayed at version 9 | `5ff2cc17…`, unchanged |
| 7. Delete all applications by mistake | 5 applications and their history gone | `081a9b0d…` |
| 8. Restore the second backup, deploy `1.0.0-rc1` | **Data is intact after the restore.** Smoke test passed | `5ff2cc17…`, as before |
| 9. Restore the first backup, deploy `0.1.0` | Schema back at version 6. Smoke test passed | `02352d99…`, as in step 1 |

An [earlier rehearsal](tdd-evidence/PET-52-rehearsal.txt) on the same day also covered a version whose image does not exist ([D-04](defects.md#d-04-a-failed-deployment-can-be-reported-as-deployed)), a damaged backup file (refused, nothing changed), and listing, creating and updating an animal with `0.1.0` on schema 9.

The release candidate itself was deployed to the test environment by the [release run of `v1.0.0-rc1`](https://github.com/hevalsogut/pet-adoption-site/actions/runs/51783587141) from `a8c4271`: 309 tests and the smoke test passed, and the image was published.

**Limits:** the rehearsals used images built from the source of the tags, not the images in the registry. Other endpoints of `0.1.0` on schema 9 were not checked.
