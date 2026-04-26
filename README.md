# S3xplorer

<p align="center">
  <img src="assets/marketplace-banner.svg" alt="S3xplorer" width="240">
</p>

A storage browser for Ceph and S3-compatible endpoints, embedded directly in your JetBrains IDE.

<!-- Plugin description -->
S3xplorer turns any JetBrains IDE into a workbench for Ceph and S3-compatible storage. Configure one or more endpoints in **Settings | Tools | S3xplorer**, test connectivity with a single click, and browse buckets and objects from a dedicated tool window — without leaving the IDE.

**Features**

- Manage multiple connections side by side, each with its own endpoint, region, and path-style preference.
- Browse buckets and objects on demand, with prefix-aware folder navigation and pagination for large buckets.
- Built-in connection test that classifies failures (authentication, authorization, endpoint unreachable, timeout) so you can tell what is actually wrong.
- Access keys and secret keys are stored exclusively via IntelliJ's Password Safe; non-sensitive settings live in the IDE config directory.

**Cross-IDE**

Built against the IntelliJ Platform — runs in IntelliJ IDEA, WebStorm, PhpStorm, PyCharm, and GoLand (2025.2 and later).
<!-- Plugin description end -->

## Status

Pre-1.0 scaffolding. Not yet published to the JetBrains Marketplace.

## Compatibility

| IDE | Verified version |
|---|---|
| IntelliJ IDEA Community / Ultimate | 2025.2 (build 252) and later |
| WebStorm, PhpStorm, PyCharm Community, GoLand | 2025.2 and later |

The Plugin Verifier is configured to run against IDEA Community, WebStorm, PhpStorm, PyCharm Community, and GoLand at version 2025.2.6.1. The plugin only depends on `com.intellij.modules.platform`, so no IDE-specific feature is required.

## Getting started (after installation)

1. Open **Settings | Tools | S3xplorer** and add a connection: display name, endpoint URL (`http(s)://…`), region, path-style flag, access key, secret key.
2. Click **Test Connection** to verify the configuration. Failures are classified as authentication, authorization, endpoint unreachable, or timeout.
3. Open the **S3xplorer** tool window on the right side of the IDE and pick the connection from the dropdown.
4. Buckets load automatically; click a bucket to see its objects.
5. Double-click a folder to dive in, use the up arrow to climb back up, click **Load more** to fetch the next page when a bucket has more than one page of entries.

## Security

- Access keys and secret keys never live in plain settings — they are written to **IntelliJ Password Safe** under the `S3xplorer` subsystem.
- The settings file `s3xplorer.xml` only stores non-sensitive metadata (display name, endpoint, region, path-style flag, credentials reference).
- HTTPS endpoints are recommended; plain HTTP is allowed because some Ceph deployments are LAN-only, but you should reach for HTTPS whenever possible.
- Secrets are wrapped in a redacting value type, so they cannot leak through `toString` calls or accidental logging.

## Build

```
./gradlew build              # compile + run unit tests
./gradlew test               # unit tests only (no Docker required)
./gradlew integrationTest    # adapter tests against LocalStack S3 (Docker required)
./gradlew runIde             # launch a sandbox IDE with the plugin installed
./gradlew verifyPlugin       # run Plugin Verifier across the configured IDE matrix
./gradlew buildPlugin        # produce build/distributions/s3xplorer-<version>.zip
./gradlew signPlugin         # produce build/distributions/s3xplorer-<version>-signed.zip
./gradlew publishPlugin      # upload the signed zip to the JetBrains Marketplace
```

### Testing

- **Unit tests** (`src/test/`) cover the domain (value-object invariants, `Outcome`/`StorageError`), application (use cases with port fakes), the persistence-state mapping, the SDK error/model mappers, and the tool-window view model. They run in a few seconds and need no external dependencies.
- **Integration tests** (`src/integrationTest/`) drive the real `S3StorageAdapter` against a [LocalStack](https://www.localstack.cloud/) S3 backend started by [Testcontainers](https://www.testcontainers.org/). They cover end-to-end behavior — listing, prefix navigation, pagination across multiple pages, missing-bucket errors, valid/invalid credentials. Requires a working Docker daemon on the host.

### Plugin signing & publishing

`signPlugin` and `publishPlugin` are driven by environment variables — never check the keys into the repo:

| Variable | Used by | Description |
|---|---|---|
| `CERTIFICATE_CHAIN_FILE` / `PRIVATE_KEY_FILE` | `signPlugin` (local) | Paths to the certificate chain and private key on disk. |
| `CERTIFICATE_CHAIN` / `PRIVATE_KEY` | `signPlugin` (CI) | Same content, inlined as strings (GitHub Actions secrets). |
| `PRIVATE_KEY_PASSWORD` | `signPlugin` | Passphrase that protects the private key. |
| `PUBLISH_TOKEN` | `publishPlugin` | Permanent token from `https://plugins.jetbrains.com/author/me/tokens`, scoped to *Upload plugin*. |

A local `.env` (which is git-ignored) is convenient: `set -a; source .env; set +a` before running the Gradle task.

## Architecture

Hexagonal layout with strict package boundaries:

```
src/main/kotlin/de/paulkirchhoff/s3xplorer/
  domain/          — entities, value objects, ports, errors
  application/     — use cases, view state, error presentation
  infrastructure/
    intellij/      — settings UI, tool window, credential store, notifications
    storage/s3/    — S3 / Ceph adapter built on AWS SDK v2
src/test/                — fast, dependency-free unit tests
src/integrationTest/     — Docker-backed adapter tests against LocalStack
```

`domain` and `application` have no IntelliJ, Swing, or AWS-SDK imports; everything Platform- or SDK-facing lives in `infrastructure/`. See `ai-context/` for the full requirements, architectural decisions, and roadmap.

## License

MIT — see [`LICENSE`](LICENSE).
