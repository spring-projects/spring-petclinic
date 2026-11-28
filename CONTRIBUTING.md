# Contributing

This file describes how the team works on this fork of Spring PetClinic.
It covers requirement **E01 (Git & traceability)** of the project specification.

## Branches

| Branch      | Role                                                                 | Who writes to it          |
|-------------|----------------------------------------------------------------------|---------------------------|
| `main`      | Demo / release branch. Every commit on `main` is deployable.         | Pull requests from `develop` only |
| `develop`   | Integration branch. All finished features are merged here first.     | Pull requests from `feature/*` |
| `feature/*` | One branch per task, created from `develop` (e.g. `feature/jenkinsfile`). | The member who owns the task |
| `demo/*`    | Throw-away branches used to demonstrate the pipeline (e.g. `demo/failing-test`). Never merged. | Any member |

- Nobody commits directly to `main` or `develop`; both are protected on GitHub (pull request required).
- Releases are marked with a tag on `main` (`vX.Y.Z`). The pipeline publishes and deploys only from `main` or a tag.
- The tag `baseline-upstream` marks the original upstream code. `git log baseline-upstream..` lists our contributions.

## Workflow

1. Pick a task in [docs/TASKS.md](docs/TASKS.md) and put your name on it.
2. Create the branch from an up-to-date `develop`:

   ```bash
   git switch develop
   git pull
   git switch -c feature/<short-name>
   ```

3. Commit small, focused changes (see conventions below).
4. Run the build locally before pushing: `./mvnw -B verify`.
5. Push the branch and open a pull request into `develop`.
6. Jenkins builds the branch automatically (Multibranch Pipeline). The pull request is merged only when:
   - the Jenkins build is green (tests, Quality Gate, security scans), and
   - at least one other member has reviewed and approved it.
7. Delete the feature branch after the merge.

To release, open a pull request from `develop` into `main`, merge it, then tag the merge commit.

## Commit messages

We use [Conventional Commits](https://www.conventionalcommits.org/):

```
<type>(<optional scope>): <short summary in the imperative>

<optional body: what and why>
```

Common types: `feat`, `fix`, `test`, `ci`, `build`, `docs`, `chore`, `refactor`, `style`.

Examples:

```
ci: add SonarQube analysis stage
test(owner): add unit tests for owner creation errors
build(docker): add multi-stage Dockerfile
```

## Code style

- Java code must follow the Spring Java Format; the build fails otherwise.
  Run `./mvnw spring-javaformat:apply` before committing.
- Editor settings are in [.editorconfig](.editorconfig).

## Secrets

- Never commit passwords, tokens, keys or personal data, not even in a test or a comment.
- Real secrets live in Jenkins Credentials and Kubernetes Secrets only.
- The repository contains templates with placeholder values only (e.g. `.env.example`, `k8s/secret.example.yaml`).
