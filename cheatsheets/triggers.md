# Triggers cheatsheet

| Trigger | Minimal example |
|---|---|
| `branch_protection_rule` | `on: { branch_protection_rule: { types: [created] } }` |
| `check_run` | `on: { check_run: { types: [completed] } }` |
| `check_suite` | `on: { check_suite: { types: [completed] } }` |
| `create` | `on: create` |
| `delete` | `on: delete` |
| `deployment` | `on: deployment` |
| `deployment_status` | `on: deployment_status` |
| `discussion` | `on: { discussion: { types: [created] } }` |
| `discussion_comment` | `on: { discussion_comment: { types: [created] } }` |
| `fork` | `on: fork` |
| `gollum` | `on: gollum` |
| `issue_comment` | `on: { issue_comment: { types: [created] } }` |
| `issues` | `on: { issues: { types: [opened, edited] } }` |
| `label` | `on: { label: { types: [created] } }` |
| `merge_group` | `on: merge_group` |
| `milestone` | `on: { milestone: { types: [created] } }` |
| `page_build` | `on: page_build` |
| `project` | `on: { project: { types: [created] } }` |
| `project_card` | `on: { project_card: { types: [created] } }` |
| `project_column` | `on: { project_column: { types: [created] } }` |
| `public` | `on: public` |
| `pull_request` | `on: { pull_request: { types: [opened, synchronize] } }` |
| `pull_request_review` | `on: { pull_request_review: { types: [submitted] } }` |
| `pull_request_review_comment` | `on: { pull_request_review_comment: { types: [created] } }` |
| `pull_request_target` | `on: pull_request_target` |
| `push` | `on: { push: { branches: [master] } }` |
| `registry_package` | `on: { registry_package: { types: [published] } }` |
| `release` | `on: { release: { types: [published] } }` |
| `repository_dispatch` | `on: repository_dispatch` |
| `schedule` | `on: { schedule: [{ cron: '15 2 * * 1-5' }] }` |
| `status` | `on: status` |
| `watch` | `on: { watch: { types: [started] } }` |
| `workflow_call` | `on: workflow_call` |
| `workflow_dispatch` | `on: workflow_dispatch` |
| `workflow_run` | `on: { workflow_run: { workflows: [CI], types: [completed] } }` |

## Multi-trigger example

```yaml
on:
  pull_request:
  push:
    branches: [master]
  workflow_dispatch:
```

Use the narrowest trigger that fits the automation. Be especially careful with
`pull_request_target` because it runs with the base repository context.
