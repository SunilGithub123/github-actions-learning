# Glossary

## Action

Reusable automation invoked with `uses:`. It can be a JavaScript action, Docker
action, or composite action.

## Artifact

A file or directory uploaded from a workflow run for later download, such as
test reports or build outputs.

## Cache

Reusable dependency or build data restored by key to speed up later runs.

## Checks

Status results shown on commits and pull requests.

## Composite action

An action that groups multiple steps in an `action.yml` file with
`runs.using: composite`.

## Concurrency

A control that limits overlapping workflow or job runs in the same group.

## Context

A structured object available in expressions, such as `github`, `inputs`,
`secrets`, `steps`, or `needs`.

## Dispatch

A manually or externally triggered workflow run, often using
`workflow_dispatch` or `repository_dispatch`.

## Environment

A named deployment target with optional reviewers, secrets, variables, and
protection rules.

## Event

An activity that starts a workflow, such as `push`, `pull_request`, or
`release`.

## Expression

A `${{ ... }}` statement evaluated by GitHub Actions before or during workflow
execution.

## GITHUB_TOKEN

A short-lived token automatically created for a workflow run, scoped by the
`permissions` block.

## Job

A set of steps that runs on one runner.

## Matrix

A strategy that expands one job definition into multiple job runs with
different values.

## OIDC

OpenID Connect. A way for workflows to request short-lived identity tokens for
cloud federation without storing long-lived cloud keys.

## Permissions

The scopes granted to `GITHUB_TOKEN` at workflow or job level.

## PR-comment trigger

Automation started from an `issue_comment` event on a pull request, usually by
parsing a command-like comment.

## Reusable workflow

A workflow with `on: workflow_call` that another workflow calls as a job.

## Runner

The machine that executes a job.

## Secret

An encrypted value exposed to workflows through the `secrets` context when
allowed by event and environment rules.

## Self-hosted runner

A runner operated by you instead of GitHub.

## Step

One command or action inside a job.

## Trigger

The event configuration under `on` that starts a workflow.

## Workflow

A YAML file in `.github/workflows/` that defines jobs responding to events.

## workflow_call

The trigger that makes a workflow reusable by other workflows.

## workflow_dispatch

The trigger that lets users start a workflow manually with optional inputs.
