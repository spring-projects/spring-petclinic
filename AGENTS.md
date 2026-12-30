# AGENTS.md

Spring PetClinic: a server-rendered Spring Boot 4 sample app (Spring MVC, Thymeleaf, Spring Data JPA).
Code must stay compatible with Java 17, even if your local JDK is newer.

## Commands

| Task | Command |
|---|---|
| Run on http://localhost:8080 (in-memory H2) | `./mvnw spring-boot:run` |
| Full check, same as CI | `./mvnw -B verify` |
| One test class | `./mvnw test -Dtest=OwnerControllerTests` |
| Fix Java formatting | `./mvnw spring-javaformat:apply` |
| Rebuild CSS after editing `src/main/scss` | `./mvnw package -P css` |

- Prefer Maven locally. CI also runs `./gradlew build`, which needs a JDK 17 toolchain.
- The build fails on badly formatted Java and on plain `http://` URLs (localhost is fine).
- The MySQL and Postgres integration tests need Docker and are skipped without it. If they were skipped, say so.

## Layout

Main code is in `src/main/java/org/springframework/samples/petclinic/`, packaged by feature:

- `owner/`: owners, pets, pet types and visits
- `vet/`: vets and specialties
- `system/`: caching, locale, welcome page, and `/oups`, which throws on purpose
- `model/`: shared base entities

Under `src/main/resources/`: `templates/` (Thymeleaf), `messages/` (translations), `db/{h2,mysql,postgres}/` (SQL).

## Conventions

- Controllers call repositories directly. There is no service layer; don't add one for a simple change.
- Use constructor injection, and keep controllers package-private.
- `Owner` is the aggregate root: save pets and visits through `OwnerRepository`. They have no repository of their own.
- After a successful POST, redirect with a flash message. On validation errors, return the form view.
- Indent Java with tabs; `.editorconfig` covers other files.

## Easy to get wrong

- **New form field:** add it to `setAllowedFields` in the controller's `@InitBinder`, or it is silently ignored.
  Never allow `id`. `PetController` has separate binders for `owner` and `pet`.
- **Schema change:** Hibernate does not create tables (`ddl-auto=none`). Update `schema.sql`, and `data.sql` if
  needed, for all three databases.
- **UI text:** don't hardcode it in templates; use `#{key}`. Add each new key to `messages.properties` and every
  `messages_*.properties` except `messages_en`, which falls back to the base file. `I18nPropertiesSyncTest` checks this.
- **Pet validation:** it lives in `PetValidator`, not in annotations on `Pet`.
- **Vets are cached** and nothing evicts the cache. Any feature that changes vets must add eviction.
- **CSS:** `petclinic.css` is generated. Edit the SCSS instead.

## Tests

- Controllers: `@WebMvcTest` with `MockMvc` and `@MockitoBean` repositories.
- Repositories: `@DataJpaTest`, see `ClinicServiceTests`.
- Whole app: `@SpringBootTest` on a random port, see `PetClinicIntegrationTests`.

Add or update a test with every behaviour change.

## Before you finish

1. Run `./mvnw spring-javaformat:apply`, then `./mvnw -B verify`.
2. Change only what the task needs, and don't commit or push unless asked.
3. Commits meant for upstream need a `Signed-off-by` line from the human contributor.
