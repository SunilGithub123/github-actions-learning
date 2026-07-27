# Central actions repo

## Rationale

A central actions repository keeps CI/CD logic DRY. Instead of copying the same
workflow into every service, teams call shared reusable workflows and composite
actions.

Benefits:

- one upgrade point for platform improvements
- consistent permissions and security defaults
- common build, test, quality, package, and deploy behavior
- smaller service repositories
- easier onboarding for new teams

## Suggested repository layout

```text
shared-actions/
├── README.md
├── CODEOWNERS
├── docs/
│   ├── consumers.md
│   └── versioning.md
├── action-setup-java/
│   └── action.yml
├── action-setup-node/
│   └── action.yml
├── action-build-docker/
│   └── action.yml
└── .github/
    └── workflows/
        ├── test-java-mvn.yml
        ├── sonarqube-java-mvn.yml
        ├── helm-validate.yml
        ├── build-docker.yml
        ├── deploy-k8s.yml
        └── dispatch-deploy-dev.yml
```

Top-level `action-*` folders are composite actions. Files under
`.github/workflows/` are reusable workflows or workflows that test the shared
repository itself.

## Naming conventions

Use verb-based reusable workflow names:

- `test-*`
- `build-*`
- `deploy-*`
- `dispatch-*`
- `validate-*`
- `release-*`

Use `action-*` for composite actions:

- `action-setup-java`
- `action-setup-node`
- `action-build-docker`
- `action-aws-auth`

Names should tell consumers what the unit does without reading the file.

## Publishing

A central actions repo is a normal GitHub repository. Consumers reference files
with `uses:` and a ref:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
```

> **Never use `@main`/`@master` in consumers.** Use `@vMAJOR` (moving tag) or a
> pinned SHA.

For stable consumption, publish major-version tags for normal upgrades and use
commit SHAs when you need maximum immutability.

## Ownership and docs

Add `CODEOWNERS` so changes to shared delivery logic are reviewed by the right
maintainers.

```text
* @my-org/platform-team
.github/workflows/* @my-org/platform-team
action-*/* @my-org/platform-team
```

The root README should explain:

- available reusable workflows
- available composite actions
- supported inputs and secrets
- versioning policy
- migration guidance

A `docs/` folder can hold longer consumer guides and troubleshooting notes.

## Designing inputs

Prefer small explicit inputs over one large JSON blob.

Good:

```yaml
with:
  javaVersion: '21'
  workDir: .
  testCommand: ./mvnw verify
  runner: '["ubuntu-latest"]'
```

Harder to support:

```yaml
with:
  config: '{"java":"21","command":"./mvnw verify"}'
```

Explicit inputs are easier to document, validate, and evolve.

## Standards enforcement

The central repo is a good place to enforce:

- least-privilege token permissions
- pinned tool versions
- common artifact names
- common timeout values
- approved runner labels
- required quality checks
- deployment environment rules

Keep service-specific choices as inputs, not forks of the workflow.

## Operations runbook

Treat the central actions repo like a product with a release and rollback
process. Cut immutable version tags for exact releases, then move the major
alias after self-tests pass:

```bash
git tag v1.2.3 <sha>
git push origin v1.2.3
git tag -f v1 v1.2.3
git push -f origin v1
```

Consumers can stay on `@v1` for automatic compatible fixes, or pin to
`@v1.2.3` when they need fully reproducible builds. Renovate or Dependabot
should open consumer PRs when shared workflow references or ecosystem
dependencies change, so teams can roll out updates with normal review.

If a bad release reaches consumers, re-move the major alias to the previous
known-good SHA and announce the rollback:

```bash
git tag -f v1 <prior-good-sha>
git push -f origin v1
```

For breaking changes, publish a parallel `v2` branch or major tag, keep `v1`
alive for an agreed support window, and provide migration notes plus sample PRs.
See [Versioning shared actions](17-versioning-shared-actions.md) and the
[operations runbook](21-operations-runbook.md) for the full day-2 checklist.

## Try it yourself

Sketch a `shared-actions` repo tree with three reusable workflows and two
composite actions your organization would use first. For each unit, write the
inputs, secrets, and outputs before writing YAML.
