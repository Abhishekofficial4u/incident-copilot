# Developer shortcuts. Works in Git Bash, WSL, macOS and Linux.
# On Windows PowerShell, run the commands shown in docs/getting-started/run-locally.md.

.PHONY: up down reset build test inventory order smoke docs

up:            ## Start local infrastructure (Postgres, Redpanda, Redpanda Console)
	docker compose up -d --wait

down:          ## Stop infrastructure, keep data
	docker compose down

reset:         ## Stop infrastructure and delete all local data
	docker compose down -v

build:         ## Compile, run all tests, build Javadoc
	./gradlew build

test:          ## Run all tests
	./gradlew test

inventory:     ## Run inventory-svc on port 8082
	./gradlew :demo-services:inventory-svc:bootRun

order:         ## Run order-svc on port 8081
	./gradlew :demo-services:order-svc:bootRun

smoke:         ## Place a test order end to end (services must be running)
	bash scripts/smoke-test.sh

docs:          ## Preview the documentation site at http://localhost:8000
	mkdocs serve
