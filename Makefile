.DEFAULT_GOAL := help

.PHONY: help build test verify package clean run run-local db-up db-down db-logs

help: ## Show available targets
	@awk 'BEGIN {FS = ":.*##"; printf "\nUsage:\n  make \033[36m<target>\033[0m\n\nTargets:\n"} /^[a-zA-Z_-]+:.*?##/ { printf "  \033[36m%-12s\033[0m %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

build: ## Clean and compile the project
	./mvnw clean compile

test: ## Run unit tests
	./mvnw test

verify: ## Run full Maven verification lifecycle
	./mvnw verify

package: ## Package the application JAR (skipping tests)
	./mvnw clean package -DskipTests

clean: ## Clean Maven build artifacts
	./mvnw clean

run: ## Run the Spring Boot application
	./mvnw spring-boot:run

run-local: ## Run the Spring Boot application with the 'local' profile
	./mvnw spring-boot:run -Dspring-boot.run.profiles=local

db-up: ## Start MySQL writer and reader containers in the background
	docker compose up -d

db-down: ## Stop and remove MySQL containers
	docker compose down

db-logs: ## Follow MySQL container logs
	docker compose logs -f
