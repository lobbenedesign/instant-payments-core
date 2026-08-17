.PHONY: demo test build stop benchmark

demo:
	docker compose up --build

test:
	./mvnw test

build:
	./mvnw -DskipTests package

stop:
	docker compose down -v

# Richiede k6 (`brew install k6`) e l'app già in esecuzione su BASE_URL
# (default http://localhost:8080, sovrascrivibile: make benchmark BASE_URL=http://localhost:8015).
benchmark:
	k6 run benchmarks/k6/account-opening.js
	k6 run benchmarks/k6/payment-initiation.js
	k6 run benchmarks/k6/idempotent-replay.js
