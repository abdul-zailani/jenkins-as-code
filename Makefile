.PHONY: up down restart logs clean validate

ENV ?= dev

up:
	JENKINS_ENV=$(ENV) docker compose up -d --build

down:
	docker compose down

restart:
	docker compose restart jenkins

logs:
	docker compose logs -f jenkins

clean:
	docker compose down -v

validate:
	@echo "Validating CasC configs..."
	@for f in casc/$(ENV)/*.yaml; do \
		echo "  ✓ $$f"; \
		yq eval '.' "$$f" > /dev/null || exit 1; \
	done
	@echo "All configs valid."
