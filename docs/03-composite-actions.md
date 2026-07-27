# Composite actions

## What a composite action is

A composite action bundles multiple steps into one reusable action. It is best
for repeated step sequences such as setting up tools, restoring dependencies,
or preparing metadata.

Use a composite action when you want to reuse steps inside a job. If you need
to define jobs, permissions, environments, or matrices, use a reusable workflow
instead.

## Folder layout

A composite action is a folder with an `action.yml` file.

```text
shared-actions/
  action-setup-java/
    action.yml
```

Consumers reference it by repository path and ref:

```yaml
- uses: my-org/shared-actions/action-setup-java@v1
  with:
    java-version: '21'
```

## `action.yml` anatomy

```yaml
name: Setup Java tooling
description: Install JDK, configure Maven, and prepare package auth

inputs:
  java-version:
    description: JDK version to install
    required: false
    default: '21'
  npm-token:
    description: Token used for package registry authentication
    required: false
    default: ''

outputs:
  java-home:
    description: Resolved Java home
    value: ${{ steps.java.outputs.path }}

runs:
  using: composite
  steps:
    - id: java
      shell: bash
      run: echo "path=$JAVA_HOME" >> "$GITHUB_OUTPUT"
```

Important pieces:

- `name` and `description` document the action
- `inputs` define the contract
- `outputs` expose values from step outputs
- `runs.using: composite` selects composite mode
- `runs.steps` contains normal steps

> **Self-hosted runner cleanup:** Composite actions cannot declare `post:` steps. Credentialed state (docker config, kubeconfig, settings.xml, `~/.npmrc`, `~/.aws/credentials`) survives across jobs on **self-hosted** runners. Always wire the `action-post-cleanup` composite as the last step with `if: always()`.

## Inputs

Inputs support `description`, `required`, and `default`.

```yaml
inputs:
  maven-cache:
    description: Enable Maven dependency caching
    required: false
    default: 'true'
```

Read inputs with expressions:

```yaml
- run: echo "Java version is ${{ inputs.java-version }}"
  shell: bash
```

## Outputs

Set a value in a step with `$GITHUB_OUTPUT`, then map it in `outputs`.

```yaml
outputs:
  cache-key:
    value: ${{ steps.cache-meta.outputs.cache-key }}

runs:
  using: composite
  steps:
    - id: cache-meta
      shell: bash
      run: echo "cache-key=maven-${{ hashFiles('**/pom.xml') }}" >> "$GITHUB_OUTPUT"
```

## Composing shell steps and actions

Composite actions can run shell commands and call other actions.

```yaml
runs:
  using: composite
  steps:
    - uses: actions/setup-java@v4
      with:
        distribution: temurin
        java-version: ${{ inputs.java-version }}
        cache: maven
    - shell: bash
      run: ./mvnw --version
```

This keeps repeated setup logic out of every workflow.

## Fully worked example

`action-setup-java/action.yml`:

```yaml
name: Setup Java, Maven, and package auth
description: Prepare a Java build with Maven cache and optional NPM auth

inputs:
  java-version:
    description: JDK version to install
    required: false
    default: '21'
  distribution:
    description: JDK distribution
    required: false
    default: temurin
  npm-token:
    description: Optional token for private package installation
    required: false
    default: ''
  npm-registry:
    description: NPM registry URL
    required: false
    default: https://registry.npmjs.org

outputs:
  java-version:
    description: Installed JDK version
    value: ${{ steps.meta.outputs.java-version }}
  maven-cache-key:
    description: Cache key derived from Maven files
    value: ${{ steps.meta.outputs.maven-cache-key }}

runs:
  using: composite
  steps:
    - name: Setup JDK
      uses: actions/setup-java@v4
      with:
        distribution: ${{ inputs.distribution }}
        java-version: ${{ inputs.java-version }}
        cache: maven

    - name: Configure NPM auth
      if: inputs.npm-token != ''
      shell: bash
      run: |
        registry_host="${{ inputs.npm-registry }}"
        registry_host="${registry_host#https://}"
        registry_host="${registry_host#http://}"
        echo "//${registry_host}/:_authToken=${{ inputs.npm-token }}" > "$HOME/.npmrc"

    - name: Capture metadata
      id: meta
      shell: bash
      run: |
        echo "java-version=${{ inputs.java-version }}" >> "$GITHUB_OUTPUT"
        echo "maven-cache-key=maven-${{ hashFiles('**/pom.xml', '**/.mvn/**') }}" >> "$GITHUB_OUTPUT"

    - name: Show tool versions
      shell: bash
      run: |
        java -version
        mvn --version
```

A workflow can use it like this:

```yaml
steps:
  - uses: actions/checkout@v4
  - uses: my-org/shared-actions/action-setup-java@v1
    with:
      java-version: '21'
      npm-token: ${{ secrets.REGISTRY_PASSWORD }}
  - run: ./mvnw verify
```

## Try it yourself

Create `action-hello/action.yml` with one input named `message` and one output
named `upper-message`. Call it from a workflow and print the output in the next
step.
