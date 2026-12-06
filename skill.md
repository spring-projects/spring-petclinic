---
name: java-spring-boot-modernization
description: >
  Incrementally modernize legacy Java and Spring Boot applications,
  resolve migration issues, preserve existing behavior, validate
  regressions, and maintain traceable Git milestones.
version: 1.5.0
last_updated: 2026-12-06
---

# Java and Spring Boot Modernization Skill

## 1. Purpose

Modernize legacy Java applications safely through incremental,
test-driven and reproducible changes.

This skill combines a reusable migration procedure with practical
experience collected from the Spring PetClinic modernization lab.

## 2. Operating Principles

- Establish a reproducible baseline before changing dependencies.
- Separate framework upgrades from business logic changes.
- Upgrade incrementally rather than changing everything at once.
- Preserve existing API contracts and application behavior.
- Prefer dependency versions managed by the Spring Boot BOM.
- Do not disable quality gates to make a build pass.
- Do not disable failing tests to hide regressions.
- Diagnose the root cause before applying a correction.
- Validate each milestone before committing and pushing.
- Update this skill with every validated migration lesson.
- Never claim a test passed without supporting evidence.
- Never commit credentials, tokens or sensitive logs.
- Never force-push without explicit authorization.

## 3. Project Context

Project: Spring PetClinic

Upstream repository:
https://github.com/spring-projects/spring-petclinic

Personal repository:
https://github.com/ThierryKassa/spring-petclinic

Working branch:
lab/spring-modernization

Environment:
- Windows
- Git Bash
- Visual Studio Code
- Eclipse Temurin JDK
- Maven Wrapper
- Git and GitHub

The Maven build is the validated build path for this lab.
Gradle compatibility has not yet been validated.

## 4. Migration Roadmap

| Phase | Technology | Status |
|---|---|---|
| Baseline | Java 8 target / Spring Boot 2.7.3 | Validated |
| Intermediate | Java 17 / Spring Boot 2.7.18 | Validated |
| Jakarta migration | Java 17 / Spring Boot 3.0.13 | Validated |
| Modern Java | Java 21 | Pending |
| Framework security upgrade | Supported Spring Boot release | Pending |
| Vulnerability remediation | Dependency and application security | Pending |
| Performance optimization | Hibernate and JPA | Pending |
| Regression coverage | Automated tests | Pending |
| CI/CD modernization | GitHub Actions and AWS | Pending |

Spring Boot 2.7.18 and 3.0.13 are educational migration
milestones, not final production security targets.

## 5. Phase 1 - Establish the Baseline

### Objective

Understand the existing application before modifying it.

### Baseline configuration

- Spring Boot: 2.7.3
- Java compilation target: 8
- Java runtime: 17.0.18
- Hibernate: 5.6.10.Final
- Tomcat: 9.0.65
- Jackson: 2.13.3
- HikariCP: 4.0.3
- H2: 2.1.214

### Commands

```bash
java -version
javac -version
./mvnw -version
./mvnw clean verify
./mvnw dependency:tree
git status
```

### Baseline test results

- Total tests: 41
- Passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1
- Build: SUCCESS

CrashControllerTests was already disabled in the baseline.

### Baseline JaCoCo coverage

- Instructions: 901/929
- Branches: 55/62
- Lines: 234/243
- Methods: 93/97
- Classes: 20/20

### Git checkpoint

- Commit: 276880e
- Tag: lab-baseline-v1

## 6. Phase 2 - Maven Dependency Analysis

### Objective

Understand dependency resolution before upgrading libraries.

### Commands

```bash
./mvnw dependency:tree
./mvnw dependency:tree -Dverbose
./mvnw dependency:tree -Dincludes=com.fasterxml.jackson.core
./mvnw dependency:tree -Dincludes=org.hibernate
./mvnw help:effective-pom
./mvnw help:evaluate -Dexpression=hibernate.version -q -DforceStdout
```

### Key concepts

- Parent POM
- Bill of Materials (BOM)
- Dependency management
- Direct and transitive dependencies
- Dependency scopes
- Version mediation
- Dependency exclusions
- Effective POM

### Observed baseline dependencies

- Compile: 80 entries
- Runtime: 6 entries
- Test: 25 entries

Test-scoped dependencies were not found in the inspected
executable application archive.

Dependency exclusions and targeted overrides must be validated
with compilation and regression tests before production use.

## 7. Phase 3 - Java 17 and Spring Boot 2.7.18

### Changes

- Upgrade Spring Boot from 2.7.3 to 2.7.18.
- Change the Java compilation target from 8 to 17.
- Update the project version to 2.7.18.

### MIG-001 - MySQL Connector coordinates

Symptom:
Maven reported a missing dependency version.

Old coordinates:
mysql:mysql-connector-java

New coordinates:
com.mysql:mysql-connector-j

Keep runtime scope and rely on Spring Boot dependency management.

### MIG-002 - Checkstyle log file violation

Symptom:
The NoHttp Checkstyle rule detected an HTTP URL inside a
build log stored in the project root.

Cause:
Build output was redirected to a file inside the repository.

Correction:
Store diagnostic logs outside the repository.

```bash
mkdir -p "$HOME/mythos-logs"
./mvnw clean verify > "$HOME/mythos-logs/build.log" 2>&1
```

### Validation

- Java bytecode major version: 61 (Java 17)
- Total tests: 41
- Passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1
- Build: SUCCESS

### Git checkpoint

- Commit: 6b35a52
- Tag: lab-boot2-java17
- Personal remote tracking branch observed.

## 8. Phase 4 - Spring Boot 3 and Jakarta Migration

### Objective

Migrate from Spring Boot 2.7.18 to Spring Boot 3.0.13
while retaining Java 17 and existing application behavior.

### Step 1 - Update the parent POM

Update the Spring Boot parent and project versions to 3.0.13.

Keep java.version set to 17.

### MIG-003 - Jakarta namespace incompatibility

Symptoms:

- package javax.persistence does not exist
- package javax.validation does not exist
- package javax.xml.bind.annotation does not exist

Root cause:

Spring Boot 3 uses Spring Framework 6 and Jakarta EE APIs.

Required namespace mappings:

| Old namespace | New namespace |
|---|---|
| javax.persistence | jakarta.persistence |
| javax.validation | jakarta.validation |
| javax.xml.bind | jakarta.xml.bind |

Do not replace every javax namespace indiscriminately.

Preserve namespaces such as:

- javax.cache
- javax.sql
- javax.crypto
- javax.net

Inspect affected files:

```bash
git grep -n 'import javax\.' -- src/main/java src/test/java
```

Apply targeted replacements only to affected Java files:

```bash
git grep -l -z -E 'javax\.(persistence|validation|xml\.bind)\.' \
  -- src/main/java src/test/java |
  xargs -0 -r sed -i \
    -e 's/\bjavax\.persistence\./jakarta.persistence./g' \
    -e 's/\bjavax\.validation\./jakarta.validation./g' \
    -e 's/\bjavax\.xml\.bind\./jakarta.xml.bind./g'
```

Review the remaining javax imports.

The JCache import in CacheConfiguration must remain unchanged.

### MIG-004 - Spring JavaFormat violations

Symptom:

spring-javaformat-maven-plugin:0.0.31:validate failed.

Probable cause:

Bulk text replacement changed source formatting and
Windows line endings.

Correction:

```bash
./mvnw spring-javaformat:apply
```

Result:

Formatting validation passed and compilation proceeded.

Lesson:

Use the project's official formatter rather than disabling
formatting validation.

### MIG-005 - Missing Jakarta XML Binding dependencies

Symptoms:

- package jakarta.xml.bind.annotation does not exist
- cannot find symbol: XmlElement
- cannot find symbol: XmlRootElement

Affected classes:

- Vet.java
- Vets.java

Correction:

Add the following dependencies to the existing POM.

```xml
<dependency>
  <groupId>jakarta.xml.bind</groupId>
  <artifactId>jakarta.xml.bind-api</artifactId>
</dependency>

<dependency>
  <groupId>org.glassfish.jaxb</groupId>
  <artifactId>jaxb-runtime</artifactId>
  <scope>runtime</scope>
</dependency>
```

Use Spring Boot managed dependency versions.

The API provides annotations and interfaces.
The runtime provides the XML binding implementation.

Validation:

- Compilation succeeded.
- All 40 active tests passed.
- XML endpoint returned HTTP 200.
- XML Content-Type was application/xml.
- Six veterinarian records were serialized successfully.

### MIG-006 - Git Commit ID Maven Plugin

Symptom:

Missing plugin version warning for the legacy coordinates.

Old coordinates:

pl.project13.maven:git-commit-id-plugin

New coordinates:

io.github.git-commit-id:git-commit-id-maven-plugin

Correction:

```xml
<groupId>io.github.git-commit-id</groupId>
<artifactId>git-commit-id-maven-plugin</artifactId>
```

Preserve the remaining plugin configuration.

Observed result:

- Resolved plugin version: 5.0.1
- Plugin revision goal executed successfully.
- Final Maven build succeeded.
- All active tests passed.

## 9. Spring Boot 3 Validation Results

Validation date: 2026-12-04

| Metric | Baseline | Spring Boot 3 |
|---|---|---|
| Total tests | 41 | 41 |
| Passed | 40 | 40 |
| Failures | 0 | 0 |
| Errors | 0 | 0 |
| Skipped | 1 | 1 |
| Build | SUCCESS | SUCCESS |

### HTTP smoke tests

| Endpoint | Observed result |
|---|---|
| GET / | HTTP 200 |
| GET /actuator/health | UP |
| GET /vets.html | HTTP 200 |
| GET /vets - JSON | Six veterinarian records |
| GET /vets - XML | HTTP 200, application/xml |

Manual browser-based CRUD regression tests have not yet
been confirmed for Spring Boot 3.

### Final code change summary

Before adding this documentation:

- Files changed: 15
- Insertions: 67
- Deletions: 54

## 10. Reusable Validation Procedure

```bash
mkdir -p "$HOME/mythos-logs"

./mvnw clean verify > "$HOME/mythos-logs/verify.log" 2>&1

grep -E 'Tests run:|BUILD SUCCESS|BUILD FAILURE|^\[ERROR\]' \
  "$HOME/mythos-logs/verify.log"

git diff --check
git diff --stat
git status --short
```

Start the application:

```bash
./mvnw spring-boot:run
```

From another terminal:

```bash
curl -i http://localhost:8080/
curl -i http://localhost:8080/actuator/health
curl -i http://localhost:8080/vets.html
curl -i -H "Accept: application/json" http://localhost:8080/vets
curl -i -H "Accept: application/xml" http://localhost:8080/vets
```

Compare results against the previous validated milestone.

## 11. Technical Debt Backlog

| ID | Issue | Status |
|---|---|---|
| DEBT-001 | Unsupported framework versions | Open |
| DEBT-002 | Legacy Java compilation target | Java 17 validated; Java 21 pending |
| DEBT-003 | Excessive Actuator endpoint exposure | Open |
| DEBT-004 | Dependency vulnerability analysis | Open |
| DEBT-005 | Open Session in View | Open |
| DEBT-006 | Hibernate N+1 query pattern | Observed; remediation pending |
| DEBT-007 | Disabled CrashControllerTests | Open |
| DEBT-008 | Regression coverage gaps | Open |
| DEBT-009 | Snapshot and milestone repository configuration | Open |
| DEBT-010 | H2 shutdown warning | Observed; investigation pending |

The baseline veterinarian repository test showed one
veterinarian query followed by six specialty queries.

Investigate JOIN FETCH, EntityGraph and batch fetching.
Measure SQL query counts before and after remediation.

Do not claim performance improvements before measuring them.

## 12. Git Workflow

Use the personal remote for publishing lab changes.

```bash
git remote -v
git diff --check
git diff --stat
git status
```

Review changes before staging and committing.

Create annotated tags for validated migration milestones.

Push only the intended branch and milestone tags.

Do not push changes to the upstream Spring repository.

## 13. Continuous Skill Maintenance

After each validated correction, append:

- Incident identifier
- Symptoms
- Root cause or explicitly labeled hypothesis
- Affected files and dependencies
- Exact correction
- Validation commands
- Actual test results
- Remaining risks
- Git checkpoint information

Keep reusable instructions separate from project-specific evidence.

## 14. References

- Spring Boot 3 Migration Guide:
  https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide
- Spring PetClinic:
  https://github.com/spring-projects/spring-petclinic
- Maven documentation:
  https://maven.apache.org/guides/
- Jakarta EE:
  https://jakarta.ee/

## 15. Next Milestone

Migrate to Java 21 using a compatible Spring Boot version.

Select a supported framework release before treating the
application as a production security modernization target.

Validate build plugins, dependencies, bytecode, automated tests
and runtime behavior before creating the next Git checkpoint.


## 16. Phase 5 - Spring Boot 3.5.16 Migration

### Objective

Upgrade Spring Boot from 3.0.13 to 3.5.16 while
retaining Java 17 to isolate framework compatibility issues.

### MIG-007 - Spring Boot build-info failure

Symptom:

Failed to generate build-info.properties.
Additional property 'java.source' is illegal as its value is null.

Probable root cause:

Legacy build-info configuration references compiler source
and target properties that may no longer be defined by
the newer Spring Boot parent POM.

Applied correction:

```xml
<additionalProperties>
  <java.source>${java.version}</java.source>
  <java.target>${java.version}</java.target>
</additionalProperties>
```

Preserve other existing build-info properties.

### Validation results

- Spring Boot: 3.5.16
- Java target: 17
- Total tests: 41
- Passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1
- Maven build: SUCCESS

Runtime smoke tests remain to be validated.

### Lessons learned

- Maven plugin configuration can break during framework upgrades.
- Inspect effective POM properties when values resolve to null.
- Preserve build metadata instead of disabling the build-info goal.
- Separate framework upgrades from JDK upgrades.
- Passing existing tests does not prove absence of vulnerabilities.

### Deferred investigations

- Spring MVC request lifecycle and DispatcherServlet: Module 05.
- Hibernate N+1 reproduction and remediation: Module 07.
- Dependency vulnerability assessment: Module 04.


## 17. Phase 6 - Java 21 Modernization

### MIG-008 - Java 21 and JaCoCo compatibility

Objective:

Upgrade the application to Java 21 while retaining
Spring Boot 3.5.16.

Changes:

- JDK: Eclipse Temurin 21.0.13.1 LTS
- Java target: 17 -> 21
- JaCoCo: 0.8.7 -> 0.8.13
- Maven Wrapper: 3.8.2 (unchanged)
- Spring Boot: 3.5.16 (unchanged)

JaCoCo was upgraded proactively to support Java 21
bytecode. No instrumentation failure was observed.

### Build validation

- Maven clean verify: SUCCESS
- Total tests: 41
- Passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1 (CrashControllerTests)
- Bytecode major version: 65
- JaCoCo HTML report: generated

### Runtime smoke tests

- GET / : HTTP 200
- GET /actuator/health : UP
- GET /vets.html : HTTP 200
- GET /vets (JSON): 6 veterinarians returned
- GET /vets (XML): 6 veterinarians returned

### Remaining technical debt

- Full manual CRUD regression testing
- Dependency vulnerability assessment
- Actuator endpoint exposure
- Spring Security implementation
- Hibernate N+1 reproduction and remediation
- Disabled CrashControllerTests
- Selection of a maintained Spring Boot release

Passing functional tests does not establish that the
application is secure or that database access is optimal.


### Resolved architecture dependencies

```text
org.springframework.samples:spring-petclinic:jar:3.5.16
+- org.springframework.boot:spring-boot-starter-actuator:jar:3.5.16:compile
|  \- org.springframework.boot:spring-boot-actuator-autoconfigure:jar:3.5.16:compile
|     \- com.fasterxml.jackson.core:jackson-databind:jar:2.21.4:compile
+- org.springframework.boot:spring-boot-starter-data-jpa:jar:3.5.16:compile
|  +- org.springframework.boot:spring-boot-starter-jdbc:jar:3.5.16:compile
|  |  \- com.zaxxer:HikariCP:jar:6.3.3:compile
|  \- org.hibernate.orm:hibernate-core:jar:6.6.53.Final:compile
+- org.springframework.boot:spring-boot-starter-web:jar:3.5.16:compile
|  +- org.springframework.boot:spring-boot-starter-tomcat:jar:3.5.16:compile
|  |  \- org.apache.tomcat.embed:tomcat-embed-core:jar:10.1.55:compile
|  \- org.springframework:spring-webmvc:jar:6.2.19:compile
+- org.springframework.boot:spring-boot-starter-test:jar:3.5.16:test
|  \- org.springframework:spring-core:jar:6.2.19:compile
\- com.h2database:h2:jar:2.3.232:runtime

```
]633;E;{   printf '\\n### Java 21 coverage results\\n\\n'\x3b   cat "$HOME/mythos-logs/coverage-java21.txt"\x3b } >> skill.md;a54acf82-ba4b-4812-b272-7ef7c51e1665]633;C
### Java 21 coverage results

Instruction coverage: 96.93%
Branch coverage: 88.71%
Line coverage: 96.30% (234/243)

## 18. Phase 7 - Vulnerability Assessment and Tomcat Remediation

### Ticket: MYTHOS-LAB-SEC-001

Date: 2026-12-06

### Objective

Identify and remediate vulnerable transitive dependencies
without introducing functional regressions.

### Security tooling

- OWASP Dependency-Check Maven Plugin: 12.1.0
- National Vulnerability Database (NVD)
- Maven Dependency Tree
- Python JSON report comparison
- Java 21
- Spring Boot 3.5.16

### SEC-001 - Tomcat vulnerability remediation

Initial dependency versions:

- tomcat-embed-core: 10.1.55
- tomcat-embed-websocket: 10.1.55
- tomcat-embed-el: 10.1.55

The initial SCA report identified 19 CVEs associated
with Tomcat Core, including critical findings.

### Dependency analysis

Identify the dependency path:

    ./mvnw dependency:tree "-Dincludes=org.apache.tomcat.embed:*"

Simulate a targeted upgrade:

    ./mvnw dependency:tree "-Dincludes=org.apache.tomcat.embed:*" -Dtomcat.version=10.1.62

The simulation confirmed that the Spring Boot BOM property
aligns all three Tomcat modules.

### Remediation

Add the following property to pom.xml:

    <tomcat.version>10.1.62</tomcat.version>

Prefer coordinated dependency upgrades over overriding
individual Tomcat artifacts independently.

Evaluate a Spring Boot upgrade as an alternative before
introducing permanent BOM overrides in production.

### Regression testing

Execute:

    ./mvnw clean verify

Results:

- Tests counted: 41
- Tests passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1 (existing CrashControllerTests)
- Build: SUCCESS

### Scanner incident - OSS Index authentication

Sonatype OSS Index returned HTTP 401 Unauthorized.

The NVD API key does not authenticate requests to Sonatype.

Inspect the Maven plugin configuration:

    ./mvnw help:describe -Dplugin=org.owasp:dependency-check-maven:12.1.0 -Dgoal=check -Ddetail

The correct case-sensitive property is:

    -DossindexAnalyzerEnabled=false

The property ossIndexAnalyzerEnabled is incorrect.

### Successful security rescan

    ./mvnw org.owasp:dependency-check-maven:12.1.0:check \
      -DossindexAnalyzerEnabled=false \
      -DautoUpdate=false \
      -Dformat=ALL \
      -DfailBuildOnCVSS=11

Results:

- Exit code: 0
- Analysis duration: 6 seconds
- Build: SUCCESS

### Security remediation evidence

| Metric | Before | After |
|---|---:|---:|
| Dependencies analyzed | 122 | 122 |
| Affected components | 10 | 9 |
| Unique CVEs | 52 | 33 |
| Component-CVE associations | 69 | 50 |
| Tomcat CVEs | 19 | 0 |
| Newly reported CVEs | - | 0 |
| Regression test failures | 0 | 0 |

Overall unique CVE reduction: 36.54%.
Reported Tomcat CVE reduction: 100%.

The following Tomcat CVEs are no longer reported:

- CVE-2026-50229
- CVE-2026-53404
- CVE-2026-53434
- CVE-2026-55276
- CVE-2026-55955
- CVE-2026-55956
- CVE-2026-59083
- CVE-2026-59084
- CVE-2026-65182
- CVE-2026-65183
- CVE-2026-65637
- CVE-2026-65905
- CVE-2026-65927
- CVE-2026-66299
- CVE-2026-66422
- CVE-2026-68525
- CVE-2026-68569
- CVE-2026-68763
- CVE-2026-73180

### Evidence preservation

Always preserve security reports outside the target
directory before executing Maven clean.

Local evidence:

- ~/mythos-logs/security/baseline-before-remediation.json
- ~/mythos-logs/security/after-tomcat-remediation.json
- ~/mythos-logs/tomcat-remediation.log
- ~/mythos-logs/security/tomcat-rescan-final.log

Compare unique CVE identifiers and component-CVE
associations separately to avoid double counting.

### Limitations and security considerations

- The initial scan generated reports but failed due to
  Sonatype authentication errors.
- The final scan temporarily disabled OSS Index.
- Automatic NVD updates were temporarily disabled.
- The scans therefore do not have identical configurations.
- A CVSS threshold of 11 disables CVSS-based build blocking
  and is suitable only for this investigation.
- Scanner findings must be validated against vendor advisories.
- Absence of reported CVEs does not prove absence of vulnerabilities.
- Production security gates must use approved thresholds.
- API keys must never be committed to source control.
- Manual runtime smoke testing remains pending.

### Lessons learned

- Analyze transitive dependencies before changing versions.
- Use BOM properties to preserve dependency alignment.
- Simulate upgrades before modifying the project.
- Preserve security evidence before cleaning build artifacts.
- Distinguish scanner execution failures from vulnerability findings.
- Verify case-sensitive Maven plugin properties.
- Measure remediation effectiveness using repeatable comparisons.
- Document scanner limitations and residual security risks.

### Next milestone

Investigate Spring Framework vulnerabilities affecting
spring-core and spring-web version 6.2.19.


## 19. Phase 8 - Spring Boot 4 Security Modernization

### Ticket: MYTHOS-LAB-SEC-002

Date: 2026-12-06

### Initial problem

OWASP Dependency-Check reported 17 distinct CVEs
associated with Spring Core and Spring Web 6.2.19.

The project used Spring Boot 3.5.16 and Java 21.

### Remediation decision

The candidate Spring Framework 6.2.21 artifact
could not be resolved from the configured Maven
repositories.

Availability verification:

    ./mvnw dependency:get \
      -Dartifact=org.springframework:spring-core:6.2.21 \
      -Dtransitive=false

Result: BUILD FAILURE.

The laboratory selected an accessible Spring Boot
4.0.10 release instead of requiring Enterprise access.

In production, evaluate commercial support, internal
repositories, compatibility risks and business constraints
before selecting a major migration.

### Migration isolation

Source branch:

    lab/spring-modernization

Migration branch:

    lab/spring-boot4-modernization

Previous validated checkpoint:

    aa1eb7b

### Architecture evolution

| Component | Before | After |
|---|---|---|
| Java | 21 | 21 |
| Spring Boot | 3.5.16 | 4.0.10 |
| Spring Framework | 6.2.19 | 7.0.11 |
| Tomcat | 10.1.62 | 11.0.27 |
| Hibernate | 6.6.53.Final | 7.2.25.Final |

The previous Tomcat BOM override was removed to allow
Spring Boot 4 to manage compatible dependency versions.

### MIG-009 - Cache configuration migration

Problem:

    cannot find symbol: JCacheManagerCustomizer

Old import:

    org.springframework.boot.autoconfigure.cache.JCacheManagerCustomizer

New import:

    org.springframework.boot.cache.autoconfigure.JCacheManagerCustomizer

Root cause:

Spring Boot 4 modularization and package relocation.

Resolution:

Update the import without removing cache functionality.

Validation:

    ./mvnw clean compile

Result: BUILD SUCCESS.

### MIG-010 - Automated test migration

Problem:

Test compilation failed because several Spring Boot
testing APIs were relocated or removed.

Package migrations:

| Class | New package |
|---|---|
| WebMvcTest | org.springframework.boot.webmvc.test.autoconfigure |
| MockitoBean | org.springframework.test.context.bean.override.mockito |
| DataJpaTest | org.springframework.boot.data.jpa.test.autoconfigure |
| AutoConfigureTestDatabase | org.springframework.boot.jdbc.test.autoconfigure |
| RestTemplateBuilder | org.springframework.boot.restclient |

Replace @MockBean with @MockitoBean.

Add the following Maven dependencies with test scope:

- spring-boot-starter-webmvc-test
- spring-boot-starter-data-jpa-test
- spring-boot-starter-restclient

Preserve the existing test assertions and business logic.

### Automated regression validation

    ./mvnw clean verify

Results:

- Tests counted: 41
- Tests passed: 40
- Failures: 0
- Errors: 0
- Skipped: 1 (existing CrashControllerTests)
- Build: SUCCESS

Technical changes before documentation:

- Files modified: 9
- Insertions: 40
- Deletions: 22

### Runtime smoke tests

| Endpoint | Result |
|---|---|
| / | HTTP 200 |
| /actuator/health | UP |
| /vets.html | HTTP 200 |
| /vets - JSON | Six veterinarian records |
| /vets - XML | Six veterinarian records |

The health response now includes liveness and readiness
groups. Their operational probe behavior remains to be
validated during the deployment phase.

### JaCoCo regression comparison

| Metric | Before | After |
|---|---:|---:|
| Instruction coverage | 96.93% | 96.93% |
| Branch coverage | 88.71% | 88.71% |
| Line coverage | 96.30% | 96.30% |

No measured coverage degradation.

### Security rescan

    ./mvnw org.owasp:dependency-check-maven:12.1.0:check \
      -DossindexAnalyzerEnabled=false \
      -DautoUpdate=false \
      -Dformat=ALL \
      -DfailBuildOnCVSS=11

Results:

- Exit code: 0
- Analysis duration: 9 seconds
- Build: SUCCESS

### Security evidence comparison

| Metric | Initial | After Tomcat | After Boot 4 |
|---|---:|---:|---:|
| Dependencies | 122 | 122 | 119 |
| Affected components | 10 | 9 | 3 |
| Unique CVEs | 52 | 33 | 3 |
| Component-CVE associations | 69 | 50 | 3 |
| Spring Core/Web CVEs | 17 | 17 | 0 |

Results of the Boot 4 migration:

- Previously reported CVEs no longer detected: 31
- Newly reported CVEs: 1
- Remaining CVEs: 3
- Original Spring Core/Web CVEs remaining: 0
- Overall net reduction from baseline: 94.23%

### Remaining security findings

- angus-activation: 2.0.3
- hibernate-validator: 9.0.3.Final
- spring-boot-devtools: 4.0.10

Newly reported CVE:

    CVE-2022-31691

Investigate advisory applicability, CPE accuracy,
dependency scope and production artifact exposure
before selecting further remediation.

### Evidence preservation

Reports are stored outside the Maven target directory:

- ~/mythos-logs/security/baseline-before-remediation.json
- ~/mythos-logs/security/after-tomcat-remediation.json
- ~/mythos-logs/security/after-boot4-remediation.json

### Limitations

- OSS Index was disabled.
- Automatic NVD updates were temporarily disabled.
- The initial baseline scan had authentication errors.
- CVSS-based build blocking was disabled.
- Vendor advisory applicability requires validation.
- The existing disabled test remains unresolved.
- Full manual CRUD regression testing remains pending.
- Absence of reported CVEs does not prove security.

### Lessons learned

- Prefer compatible parent framework upgrades when possible.
- Evaluate targeted BOM overrides for urgent remediation.
- Remove obsolete overrides during major framework upgrades.
- Isolate major migrations in dedicated Git branches.
- Separate main compilation from test compilation failures.
- Preserve functional assertions and coverage baselines.
- Validate runtime behavior after dependency modernization.
- Compare security findings before and after migration.
- Investigate new findings rather than blindly upgrading.

### References

https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide

https://spring.io/security

### Next milestone

Investigate the three remaining security findings,
including potential false positives and development-only
dependencies.


## 20. Phase 9 - False Positive Investigation and Security Gate

Date: 2026-12-06

### Objective

Investigate remaining SCA findings before applying
dependency upgrades or vulnerability suppressions.

### Investigation methodology

1. Extract vulnerability details from the JSON report.
2. Identify the exact Maven artifact and version.
3. Compare PURL and CPE identifiers.
4. Review affected software and vendor advisories.
5. Identify direct and transitive dependency paths.
6. Verify Maven scopes and production JAR contents.
7. Classify the finding.
8. Apply targeted suppression only when justified.
9. Rescan and verify the resulting security report.

### Validated false positives

| Ticket | Component | CVE | Incorrect product match |
|---|---|---|---|
| SEC-005 | angus-activation:2.0.3 | CVE-2025-7962 | Angus Mail |
| SEC-009 | hibernate-validator:9.0.3.Final | CVE-2025-15104 | Nu HTML Checker |
| SEC-010 | spring-boot-devtools:4.0.10 | CVE-2022-31691 | Spring Tools IDE |

### Dependency exposure

| Component | Dependency type | Scope | Packaged |
|---|---|---|---|
| Angus Activation | Transitive | Runtime | Yes |
| Hibernate Validator | Transitive | Compile | Yes |
| Spring Boot DevTools | Direct optional | Compile | No |

The absence of DevTools from the executable JAR
does not independently establish a false positive.

The decisive evidence is the mismatch between
the Maven artifact and the affected product.

### Suppression implementation

File:

    owasp-suppressions.xml

Each suppression includes:

- Security ticket reference.
- Technical justification.
- Exact package URL and version.
- Specific CVE identifier.
- Advisory reference.
- Review date.
- Expiration date: 2027-03-06.

The three-month review period is a laboratory policy.

Do not suppress an entire dependency or CVE globally
when a narrower package-CVE rule is sufficient.

### Security gate

    ./mvnw org.owasp:dependency-check-maven:12.1.0:check \
      -DossindexAnalyzerEnabled=false \
      -DautoUpdate=false \
      -DsuppressionFile=owasp-suppressions.xml \
      -Dformat=ALL \
      -DfailBuildOnCVSS=7

Validation:

- Scan exit code: 0
- Analysis duration: 11 seconds
- Build: SUCCESS
- Security gate: PASS
- Active findings: 0
- Suppressed findings: 3

### Final security comparison

| Metric | Baseline | Tomcat | Boot 4 | Suppressions |
|---|---:|---:|---:|---:|
| Dependencies | 122 | 122 | 119 | 119 |
| Affected components | 10 | 9 | 3 | 0 |
| Active unique CVEs | 52 | 33 | 3 | 0 |

### Evidence

    ~/mythos-logs/security/baseline-before-remediation.json
    ~/mythos-logs/security/after-tomcat-remediation.json
    ~/mythos-logs/security/after-boot4-remediation.json
    ~/mythos-logs/security/after-suppressions.json

### Lessons learned

- Scanner confidence does not guarantee correctness.
- CPE identification can confuse unrelated products.
- PURL identifies packages within their ecosystems.
- CVSS severity alone does not establish applicability.
- False positive suppression is not vulnerability remediation.
- Suppression rules must be narrow and auditable.
- Preserve original reports for security traceability.
- Review suppression rules before their expiration.
- Build success alone does not prove zero findings.

### Limitations

- OSS Index analyzer remains disabled.
- NVD data was reused from the local cache.
- Security gate has been executed manually.
- Security gate enforcement in CI/CD remains pending.
- CycloneDX SBOM generation remains pending.
- Zero active SCA findings does not prove application security.

### References

https://github.com/advisories/GHSA-9342-92gg-6v29

https://github.com/advisories/GHSA-fccg-7w3p-w66f

https://spring.io/security/cve-2022-31691/

https://jeremylong.github.io/DependencyCheck/general/suppression.html

### Next milestone

MYTHOS-LAB-005 - Spring Security.

Implement authentication, authorization, endpoint
protection and security regression tests.

