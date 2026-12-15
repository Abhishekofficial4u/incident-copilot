# Contributing

How to make a change that gets merged.

## Workflow

1. Create a branch from `main`: `feat/<short-name>`, `fix/<short-name>` or `docs/<short-name>`.
2. Make the change **with its tests and docs** (the checklist below).
3. Run `./gradlew build` locally; it must pass.
4. Commit using [Conventional Commits](https://www.conventionalcommits.org):
   `feat(order-svc): add payment step`, `fix(inventory-svc): release on cancel`,
   `docs: add ADR-008`. The changelog is generated from these messages.
5. Open a pull request. The template asks for the checklist; CI must be green.

## Definition of done

A change is done only when all of these are true:

- [ ] Code compiles with no new warnings; `./gradlew build` passes.
- [ ] New behaviour has tests (see [Testing](testing.md)).
- [ ] Public classes and methods have Javadoc that says *what* and, where not obvious, *why*.
- [ ] The service README is updated (API, data, configuration, metrics, limits).
- [ ] A significant decision has an ADR ([template](../doc-templates/adr.md)).
- [ ] Database changes are a new Flyway migration with `COMMENT ON` for new tables and columns.
- [ ] New endpoints have OpenAPI annotations and appear in Swagger UI.
- [ ] `mkdocs build --strict` passes if docs changed.
- [ ] [Progress](../project/progress.md) is updated when a roadmap item is finished.

## Where things go

| Adding | Put it in |
| --- | --- |
| A Java service | `demo-services/<name>` or `copilot/<name>`, registered in `settings.gradle.kts` and the root build's `springServices` list, with a README from the [template](../doc-templates/service-readme.md) |
| A decision | `docs/architecture/adr/` and the ADR index |
| A term | [Glossary](../reference/glossary.md) |
| A how-to for running or operating | `docs/getting-started/` or `docs/operations/` |

## Weekly releases

Each finished roadmap week is published to GitHub as one tagged release point, so progress can
be followed week by week.

1. Check the week is complete: `./gradlew build` passes with Docker running (no skipped
   integration tests), and `mkdocs build --strict` passes.
2. Update [Progress](../project/progress.md): mark the week done and list what it delivered.
3. Commit with a Conventional Commit message, for example
   `feat: week 2 - payment-svc, notify-svc, OpenTelemetry`.
4. Tag the commit `week-NN` (two digits): `git tag -a week-02 -m "Week 2: ..."`.
5. Push the branch and the tag: `git push origin main --follow-tags`.
6. Check that CI on GitHub is green for that commit.

Tags: `week-01`, `week-02`, … Check out any tag to see the project exactly as it was at the
end of that week.
