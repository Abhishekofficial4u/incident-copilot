# Service README template

Copy into `<service>/README.md` when creating a service. Keep every heading; write "None" rather
than deleting one.

```markdown
# <service-name>

One or two sentences: what this service does and why it exists.

## Responsibilities
- **Owns:** <database, tables, topics, endpoints>
- **Does not:** <the most likely misunderstanding>

## How it fits
- **Upstream:** <who calls it, what it consumes>
- **Downstream:** <what it calls, what it produces>

## API
Link to Swagger UI, then a table: method, path, purpose, responses.

## How <main operation> works
Numbered steps, with the classes that implement them.

## Data
Table: table name, what it holds, key columns.

## Run locally
Commands.

## Configuration
Table: key, environment variable, default, meaning.

## Testing
Command, then a table: test class, what it covers, whether it needs Docker.

## Observability
Key metrics, log lines and what they tell you.

## Known limits and next steps
```
