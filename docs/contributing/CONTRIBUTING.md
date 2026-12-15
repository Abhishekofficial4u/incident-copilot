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
