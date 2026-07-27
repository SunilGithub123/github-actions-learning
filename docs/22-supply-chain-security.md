# 22 — Supply-chain security

Supply-chain hardening proves what was built, where it came from, whether it is
vulnerable, and whether the deployed artifact is the exact artifact that passed
CI.

## SLSA levels in brief

| Level | Meaning | Practical CI/CD step |
|---|---|---|
| SLSA 1 | Build process is documented and provenance exists. | Generate build provenance for each image. |
| SLSA 2 | Build runs on a hosted build service with tamper-resistant logs. | Use GitHub-hosted or hardened self-hosted runners and immutable logs. |
| SLSA 3 | Builds are non-falsifiable and isolated. | Use ephemeral runners, pinned dependencies, and protected workflows. |
| SLSA 4 | Builds are hermetic and two-person reviewed. | Reproducible builds, locked inputs, and strict change control. |

Most teams start with SLSA 1 provenance, then raise runner isolation and review
controls over time.

## Cosign keyless signing with OIDC

Keyless signing uses the GitHub OIDC token to prove that a specific workflow run
signed an artifact. Cosign records the signing certificate in transparency logs,
so deploy-time verification can check the repository, workflow identity, and OIDC
issuer without managing a long-lived private key.

Keyless is usually safer than key-based signing because there is no signing key
to rotate, distribute, or accidentally leak. The trust anchor becomes your GitHub
repository controls: branch protection, environment approvals, pinned reusable
workflows, and least-privilege permissions.

## SBOMs: SPDX vs CycloneDX

An SBOM lists packages included in an artifact. SPDX is widely used for license
and package inventory exchange. CycloneDX is strong for application security and
component analysis. Both are useful.

For registry attestations, prefer SPDX when using `cosign attest --type spdx` so
verifiers can recognize the predicate type consistently. Keep the SBOM as both a
workflow artifact for humans and an attestation attached to the image digest for
automation.

## Build provenance attestations

`actions/attest-build-provenance` creates a SLSA v1 provenance statement for an
artifact. For container images, attest the immutable image digest, not only a tag.
The attestation links the digest to the workflow, repository, commit, and runner
context that produced it.

## Trivy scan modes and gates

Trivy can scan:

- **image**: packages and OS layers in a built container image.
- **filesystem**: source tree or build output before packaging.
- **config**: IaC and Kubernetes manifests for misconfiguration.

Use `HIGH,CRITICAL` as a common starting threshold. An exit-code gate fails the
build when findings exceed the threshold. A SARIF-only report uploads findings to
GitHub Advanced Security without blocking delivery. Shared builders should gate
release images and may use SARIF-only reports for early pull-request feedback.

## Registry-side verification

Deployments should verify the signature on `<registry>/<image>@<digest>` before
rollout. Verifying by digest prevents a mutable tag from swapping the artifact
after CI. The verifier should constrain both issuer
`https://token.actions.githubusercontent.com` and the expected certificate
identity pattern for the trusted builder workflow.

## Reusable workflows in this repository

- `build-docker.yml` builds a multi-arch image, signs the image digest, creates
  an SPDX SBOM, attaches the SBOM as a registry attestation, creates build
  provenance, and runs a Trivy image scan.
- `security-scan.yml` runs a reusable image scan, uploads SARIF, and publishes an
  SPDX SBOM artifact.
- `promote-image.yml` copies an image from source to target registry by digest,
  verifies the source signature, and can sign the promoted target digest.
- `deploy-k8s.yml` verifies the image signature before Helm rollout.

## Minimum bar for org-wide shared builders

- [ ] All third-party actions are pinned to full commit SHAs.
- [ ] Builders use least-privilege `permissions:` and only request
      `id-token: write` when signing or authenticating through OIDC.
- [ ] Images are referenced and promoted by digest, not mutable tags.
- [ ] Cosign keyless signatures are created for release images.
- [ ] Build provenance is attached to release images.
- [ ] SPDX SBOMs are saved as artifacts and attached as attestations.
- [ ] Trivy gates release images on `HIGH,CRITICAL` findings.
- [ ] Deploy workflows verify signatures before rollout.
- [ ] Consumers can opt out only through explicit, reviewed inputs.
