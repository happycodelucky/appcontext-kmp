# Publishing

AppContext ships to **Maven Central** from `.github/workflows/release.yml` (Android AAR + KMP metadata + sources/javadoc jars, each with a detached GPG signature and bundled `llms.txt` / `llms-full.txt`).

## Coordinates

- `com.happycodelucky.appcontext:appcontext`
- `com.happycodelucky.appcontext:appcontext-testing`

## Release pipeline

Releases are driven by **changesets** (`.changeset/README.md`):

1. Every PR that reaches consumers adds a changeset (`mise run changeset`).
2. Merges to `main` keep one rolling **Release vX.Y.Z** PR open (`release-pr.yml`), bumping `version=` in `gradle.properties` and updating `docs/changelog.md`.
3. Merging the release PR runs `release.yml`, which publishes to Maven Central, creates the `vX.Y.Z` tag and GitHub Release, and deploys the docs site.

### Pre-releases and retries (manual runs)

Run **Release** from the Actions tab (`workflow_dispatch`):

| `version` | Does |
|---|---|
| *(empty)* | Releases `gradle.properties`' version from `main` (retries a failed release). |
| `0.1.0-rc.1` | Pre-release from any branch; docs site left untouched. |
| `0.1.0` | Must match `gradle.properties`' version on `main`. |

`dryRun` defaults to **true** for manual runs (`publishToMavenCentral` uploads to Central Portal staging only).

## One-time repository setup (`mise run publish:setup`)

Run the idempotent setup task to create the `continuous-deployment` GitHub environment (if missing), enable Actions PR creation for `release-pr.yml`, create the `no-changeset` and `dependencies` labels, and stream the four `MAVEN_CENTRAL_*` secrets from macOS Keychain (`maven_central.com` / `Maven Central` + `pinentry-mac`'s `GnuPG` entry) and GPG directly into `gh secret set`:

```bash
mise run publish:setup --dryrun   # preview without changing GitHub
mise run publish:setup            # apply (skips already-set secrets; pass --force to rotate)
```

## Credentials

The vanniktech plugin reads four Gradle properties (supplied by `ORG_GRADLE_PROJECT_*` env vars in CI or `~/.gradle/gradle.properties` locally):

| GitHub secret (`continuous-deployment`) | Gradle property | Source |
|---|---|---|
| `MAVEN_CENTRAL_USERNAME` | `mavenCentralUsername` | Central Portal user token username |
| `MAVEN_CENTRAL_PASSWORD` | `mavenCentralPassword` | Central Portal user token password |
| `MAVEN_CENTRAL_SIGNING_KEY` | `signingInMemoryKey` | `gpg --armor --export-secret-keys <KEY_ID>` |
| `MAVEN_CENTRAL_SIGNING_KEY_PASSWORD` | `signingInMemoryKeyPassword` | GPG key passphrase |

## Local publishing

```bash
mise run publish:local            # publish next X.Y.Z-SNAPSHOT to ~/.m2
mise run publish:maven --dryrun   # upload to Central Portal staging only
mise run publish:maven            # manual release (prompts to confirm)
```
