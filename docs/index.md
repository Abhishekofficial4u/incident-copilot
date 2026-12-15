# Incident Copilot documentation

Incident Copilot finds the root cause of production incidents. It watches microservices,
detects anomalies, correlates them with recent changes, and uses an AI agent to explain the
cause with evidence. This site explains every part of it.

New here? Read the [Project overview and scope](project/overview.md) first: the problem,
who it is for, goals, success criteria, what is in and out of scope, and the main risks.

## Start here

| You are | Path |
| --- | --- |
| **New developer** | [Prerequisites](getting-started/prerequisites.md) → [Run locally](getting-started/run-locally.md) → [Architecture](architecture/overview.md) → [Services](services/index.md) |
| **Reviewer or interviewer** | [Overview and scope](project/overview.md) → [Architecture](architecture/overview.md) → [Decisions](architecture/adr/README.md) → [Progress](project/progress.md) |
| **Contributor** | [Contributing](contributing/CONTRIBUTING.md) → [Coding standards](contributing/coding-standards.md) → [Testing](contributing/testing.md) → [Docs style](contributing/docs-style-guide.md) |
| **Looking up a term** | [Glossary](reference/glossary.md) |

## How these docs are organized

The site follows the [Diátaxis](https://diataxis.fr) model:

- **Getting started** teaches by doing: run the system and place an order.
- **Architecture** explains how the parts fit and why each decision was made.
- **Services** is the reference for each service: API, data, configuration, failure modes.
- **Reference** holds facts to look up: glossary, and later API, events and data dictionary.
- **Contributing** says how to make a change that gets merged.

Documentation lives next to the code and changes in the same pull request.
A change without its docs does not merge (see [Contributing](contributing/CONTRIBUTING.md)).
