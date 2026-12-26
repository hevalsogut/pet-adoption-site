# PET-53 independent README setup test

- Tester: Murat Ekler, outside the project team. The team confirmed that he followed the README independently on his own machine.
- Test date: 25 December 2026, 18:38 UTC.
- Environment: Microsoft Windows 11 Home, PowerShell, Docker Compose, PostgreSQL 16.16.
- Source: [v1.0.0-rc1](https://github.com/hevalsogut/pet-adoption-site/tree/v1.0.0-rc1), checkout `a8c4271907708c6441f6116a9ec20186198a7699`.
- Instructions: [updated README](https://github.com/hevalsogut/pet-adoption-site/blob/52a7bba70b40a07ee246b1c59b1e577d3e259382/README.md).

| Check | Result |
| --- | --- |
| Docker build | `docker compose up -d --build` succeeded. The initial build was reported as 152 s. The verified fresh-volume rerun took 25.9 s with dependency layers cached. |
| Compose services | PostgreSQL healthy on host port 5433. The app was running on port 8080. |
| Database migrations | Flyway validated and applied all nine migrations on an empty schema, ending at V9. |
| Health endpoint | `curl.exe -i http://localhost:8080/actuator/health` returned HTTP 200 and `{"status":"UP"}`. |
| Setup problems | The tester reported no blocked README steps or installation errors. The initial report mentioned V6, but the cause could not be verified from the available evidence. The repeat run used the confirmed RC1 checkout (`a8c4271`) and a fresh database volume. Flyway applied all nine migrations and reached V9. |

**Result: passed.** The source revision, successful startup and health response are confirmed by terminal output. This run covers independent setup in PET-53.
