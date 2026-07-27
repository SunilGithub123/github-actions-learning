# 18 — Testing the actions repo

The shared actions repo needs CI too. If a reusable workflow breaks, every
consumer can be affected, so test the platform before versioning it.

## Why CI for CI?

Reusable workflows are code. They have inputs, secrets, permissions, shell
scripts, and external tools. A self-test catches syntax errors and behavior
changes before consumers discover them.

## `selftest.yml` pattern

Create fixtures in the same repo and call each reusable workflow against them.

```yaml
name: selftest

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read
  packages: write

jobs:
  test-java:
    uses: ./.github/workflows/test-java-mvn.yml
    with:
      java-version: "21"
      test-command: "mvn -B test"
      working-directory: tests/fixtures/mini-java

  build-docker:
    uses: ./.github/workflows/build-docker.yml
    with:
      image: ghcr.io/my-org/shared-actions-fixture
      context: tests/fixtures/mini-java
      dockerfile: tests/fixtures/mini-java/Dockerfile
      push: false

  test-node:
    uses: ./.github/workflows/test-node.yml
    with:
      node-version: "22"
      working-directory: tests/fixtures/mini-node
```

Local `uses: ./...` references test the workflow from the current PR rather
than the last published tag.

## Fixture layout

```text
tests/
  fixtures/
    mini-java/
      pom.xml
      Dockerfile
      src/test/java/example/AppTest.java
    mini-node/
      package.json
      package-lock.json
      test/app.test.js
```

Fixtures should be tiny. They exist to exercise workflow behavior, not to model
real applications.

The `examples/shared-actions/tests/fixtures/mini-java/` and
`examples/shared-actions/tests/fixtures/mini-node/` folders mirror that layout
for this learning resource. `mini-java` should contain the smallest Maven
project that can run a test, and `mini-node` should contain the smallest Node.js
project that can install dependencies and run a test.

```yaml
jobs:
  test-java:
    uses: ./.github/workflows/test-java-mvn.yml
    with:
      javaVersion: "21"
      testCommand: "mvn -B test"
      workDir: tests/fixtures/mini-java

  test-node:
    uses: ./.github/workflows/test-node.yml
    with:
      nodeVersion: "22"
      testCommand: "npm test"
      workDir: tests/fixtures/mini-node
```

The important detail is that `selftest.yml` calls the reusable workflows exactly
as consumers do, but points `workDir` at fixture folders inside the shared repo.
That catches broken inputs, defaults, permissions, and composite action
references before a tag is published.

## Lint pass

Add workflow and YAML linting:

```yaml
name: lint

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  lint:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v4
      - name: actionlint
        uses: reviewdog/action-actionlint@v1
      - name: yamllint
        uses: ibiqlik/action-yamllint@v3
        with:
          file_or_dir: ".github/workflows"
```

Pin third-party actions by SHA in stricter environments.

## Composite action tests

For composite actions, call them directly from selftest jobs:

```yaml
jobs:
  setup-java-action:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v4
      - uses: ./action-setup-java
        with:
          java-version: "21"
      - run: java -version
```

This catches broken `action.yml` metadata and missing inputs.

## Version-bump PR checklist

Before tagging a new shared release:

- Selftest passes on the release commit.
- `actionlint` and YAML lint pass.
- Example consumer workflows still run.
- New inputs have defaults where possible.
- Removed or renamed inputs are documented as breaking changes.
- Major tag policy is followed.
- Release notes include migration steps.

## Release confidence

Treat the shared repo like a product. Small changes, fixtures, and automated
consumer update PRs reduce the blast radius of CI/CD platform changes.
