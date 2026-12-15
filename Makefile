# Developer shortcuts. Works in Git Bash, WSL, macOS and Linux.
# On Windows PowerShell, run the commands shown in docs/getting-started/run-locally.md.

.PHONY: up down reset build test start stop inventory order payment notify smoke load docs

up:            ## Start local infrastructure (Postgres, Redpanda, Console, Collector, Jaeger)
	docker compose up -d --wait

down:          ## Stop infrastructure, keep data
	docker compose down

reset:         ## Stop infrastructure and delete all local data
	docker compose down -v

build:         ## Compile, run all tests, build Javadoc
	./gradlew build

test:          ## Run all tests
	./gradlew test

start:         ## Build and start all four services in the background, with tracing
	bash scripts/run-local.sh

stop:          ## Stop the services started by 'make start'
	bash scripts/stop-local.sh

inventory:     ## Run inventory-svc on port 8082
	./gradlew :demo-services:inventory-svc:bootRun

order:         ## Run order-svc on port 8081
	./gradlew :demo-services:order-svc:bootRun

payment:       ## Run payment-svc on port 8083
	./gradlew :demo-services:payment-svc:bootRun

notify:        ## Run notify-svc on port 8084
	./gradlew :demo-services:notify-svc:bootRun

smoke:         ## Check every order outcome end to end (services must be running)
	bash scripts/smoke-test.sh

load:          ## Send steady order traffic with k6 (RATE and DURATION env vars)
	docker compose run --rm k6

docs:          ## Preview the documentation site at http://localhost:8000
	mkdocs serve
