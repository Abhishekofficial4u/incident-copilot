# ADR-005: One monorepo, one Gradle build

Status: accepted
Date: 2026-12-15

## Context

The project will have about 14 deployable components in Java, Python and TypeScript, built by
one person, reviewed by people who will clone it once.

## Options considered

1. **One repository per service.** Mirrors large companies, but every cross-service change needs
   several pull requests, and a reviewer must clone many repositories.
2. **One monorepo.** One clone, one pull request per feature, shared conventions.

## Decision

One monorepo. Java services are subprojects of one Gradle build (Kotlin DSL) with the wrapper
committed. Shared conventions (Java 21 toolchain, dependencies, compiler flags, tests, Javadoc)
are defined once in the root `build.gradle.kts`. Python and TypeScript components keep their
own native tooling in their folders.

## Consequences

- `./gradlew build` builds and tests every Java service.
- Version upgrades (Spring Boot, libraries) happen in one place.
- CI must avoid rebuilding everything on every change as the repo grows (Gradle build cache now,
  path filters later).
