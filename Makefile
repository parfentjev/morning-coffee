-include .env
export

.PHONY: run lint test pre-release release

run:
	mvn compile exec:java -Dexec.mainClass=ee.fakeplastictrees.morningcoffee.App

lint:
	mvn --batch-mode --no-transfer-progress -DskipTests verify

test:
	mvn test

pre-release:
	git tag --sort=authordate | tail -n 1

release:
	@test -n "$$tag" || { echo "Usage: make release tag=v1.2.3" >&2; exit 1; }
	git tag "$$tag" && git push origin "$$tag"

