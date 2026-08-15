.PHONY: demo test build stop

demo:
	docker compose up --build

test:
	./mvnw test

build:
	./mvnw -DskipTests package

stop:
	docker compose down -v
