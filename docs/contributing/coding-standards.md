# Coding standards

## Java

- Java 21, Spring Boot 3.5. Four-space indent, 120-character lines (`.editorconfig`).
- **Package by feature**, not by layer: `order/`, `inventory/`, `api/` rather than
  `controllers/`, `services/`, `repositories/`.
- **Records** for request and response bodies; JPA entities are classes with a protected
  no-argument constructor and no public setters. State changes go through named methods
  (`order.confirm(...)`, `item.reserve(...)`).
- **Constructor injection** only; no `@Autowired` on fields in production code.
- **Errors:** throw a specific exception from the domain; map it to an RFC 9457 problem in the
  service's `ApiExceptionHandler`. Never return stack traces to clients.
- **Transactions** belong on service methods, are as short as possible, and never wrap a remote
  call ([ADR-007](../architecture/adr/ADR-007-service-call-outside-transactions.md)).
- **Every outbound call has explicit timeouts** in configuration.
- **Logging:** SLF4J with placeholders (`log.info("Order {} confirmed", id)`). INFO for business
  events, WARN for expected rejections, ERROR for failures that need attention, with the
  exception attached. Never log secrets or personal data.
- **Javadoc** on every public class and method. Comments explain *why*; the code says *what*.
  Link non-obvious numbers (timeouts, thresholds) to the ADR or measurement that chose them.

## SQL

- One Flyway migration per change, never edit an applied migration.
- `snake_case` names; plural only for `orders` (because `order` is a reserved word).
- `COMMENT ON` every new table and column; `CHECK` constraints for enums and quantities.

## Configuration

- Anything that differs between environments is `${ENV_VAR:default}` in `application.yml` and is
  listed in the service README's configuration table.
- Local-only credentials may appear in `application.yml` and `docker-compose.yml`; real ones go
  in a secrets manager, never in Git.
