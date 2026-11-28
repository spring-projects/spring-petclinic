# Tasks

Task list for the project, split across the three team members.
Replace `Member A/B/C` with your names. Each task is done on its own `feature/*` branch
and merged into `develop` through a pull request (see [CONTRIBUTING.md](../CONTRIBUTING.md)).

Status: `todo` · `in progress` · `review` · `done`

| ID | Requirement | Milestone | Task | Owner | Status | Pull request |
|----|-------------|-----------|------|-------|--------|--------------|
| T01 | E01 | J1 | Tag `baseline-upstream`, remove upstream GitHub workflows and `k8s/` manifests | Member A | review | |
| T02 | E01 | J1 | Git strategy: `main` / `develop` / `feature/*`, `CONTRIBUTING.md`, branch protection on GitHub | Member A | review | |
| T03 | E02 | J1 | Declarative `Jenkinsfile` (Multibranch Pipeline), GitHub webhook | Member A | todo | |
| T04 | E03 | J1 | Non-interactive build, version with build number and git short SHA | Member A | todo | |
| T05 | E04 | J1 | New unit tests (≥5 scenarios, ≥2 components, ≥1 error case, Mockito) | Member B | todo | |
| T06 | E05 | J1 | Failsafe integration tests `*IT` with Testcontainers MySQL (≥3 scenarios, ≥1 controlled failure) | Member B | todo | |
| T07 | E05 | J1 | Blocking failure demo (`demo/failing-test` branch) | Member B | todo | |
| T08 | E06 | J2 | SonarQube analysis, blocking Quality Gate, JaCoCo coverage | Member C | todo | |
| T09 | E06 | J2 | Fix major Sonar issues, record before/after in `docs/evidence/` | Member C | todo | |
| T10 | E07 | J2 | Nexus `distributionManagement`, `mvn deploy` from Jenkins, `settings.xml` from Jenkins | Member A | todo | |
| T11 | E08 | J2 | Multi-stage `Dockerfile`, `.dockerignore`, image tagged version + SHA, push to registry | Member C | todo | |
| T12 | E08 | J3 | `docker-compose.yml` (app + MySQL) with `.env.example` | Member C | todo | |
| T13 | E09 | J3 | Kubernetes manifests (namespace, MySQL, app, ConfigMap, Secret template, probes, resources) | Member A | todo | |
| T14 | E09 | J3 | Deploy stage to Minikube, `scripts/smoke-test.sh`, `scripts/rollback.sh` | Member A | todo | |
| T15 | — | J3.5 | UI redesign (`docs/DESIGN.md`, tokens, all screens) | Member B | todo | |
| T16 | E10 | J4 | Micrometer Prometheus endpoint, Prometheus + Grafana on Minikube | Member B | todo | |
| T17 | E10 | J4 | Grafana dashboard JSON, alert rule and trigger procedure | Member B | todo | |
| T18 | E11 | J4 | OWASP Dependency-Check (`failBuildOnCVSS=7`) and Trivy image scan, exception procedure | Member C | todo | |
| T19 | E12 | J4 | `README.md`, `docs/RUNBOOK.md` (diagnostics, MySQL backup/restore, rollback) | Member C | todo | |
| T20 | — | J4 | `docs/EVIDENCE.md`, `docs/report/`, `docs/DEMO.md`, `docs/WORK_SPLIT.md` | All | todo | |
