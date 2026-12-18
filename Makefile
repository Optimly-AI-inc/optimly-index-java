# Every target runs in Docker. The host needs Docker and nothing else — no JDK,
# no Maven, no ~/.m2. That keeps the build reproducible and stops this
# repository from writing anything outside the checkout.
IMAGE  := optimly-index-java-dev
DOCKER := docker
# The anonymous volume keeps the image's build output out of the checkout: after
# the bind mount shadows /src, `target/` would otherwise be written to the host.
# Maven's dependency cache lives in ~/.m2, which the mount does not shadow.
MAVEN  := $(DOCKER) run --rm -v "$(CURDIR)":/src -v /src/target -w /src $(IMAGE)

.PHONY: help build test verify check shell clean

help: ## Show this help
	@grep -hE '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk -F':.*?## ' '{printf "  %-8s %s\n", $$1, $$2}'

build: ## Build the Docker image (compile and tests run in it)
	$(DOCKER) build -t $(IMAGE) .

test: build ## Run the tests
	$(MAVEN) mvn -B test

verify: build ## Compile, test and package
	$(MAVEN) mvn -B verify

check: build ## The full gate CI runs
	$(MAVEN) mvn -B verify

shell: build ## Interactive shell in the image
	$(DOCKER) run --rm -it -v "$(CURDIR)":/src -v /src/target -w /src $(IMAGE) bash

clean: ## Remove the local image
	-$(DOCKER) rmi $(IMAGE)
