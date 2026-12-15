-- Runs once, the first time the Postgres container starts with an empty volume.
-- Each demo service owns its own database (no shared tables between services).
CREATE DATABASE inventory OWNER copilot;
CREATE DATABASE orders OWNER copilot;
CREATE DATABASE payments OWNER copilot;
CREATE DATABASE notifications OWNER copilot;
