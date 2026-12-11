#!/bin/sh
# release.sh — release appcontext to Maven Central by hand.
#
#   scripts/release.sh [--version X.Y.Z[-suffix]] [--dryrun]

set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)

DRYRUN=""
VERSION=""
while [ $# -gt 0 ]; do
    case "$1" in
        --dryrun) DRYRUN="true"; shift ;;
        --version) VERSION="${2:-}"; shift 2 ;;
        --version=*) VERSION="${1#--version=}"; shift ;;
        *) echo "release.sh: unknown argument '$1'" >&2; exit 2 ;;
    esac
done

CURRENT=$(python3 "$SCRIPT_DIR/changeset.py" current)
VERSION=${VERSION#v}
VERSION=${VERSION:-$CURRENT}
BRANCH=$(git rev-parse --abbrev-ref HEAD)

if ! printf '%s' "$VERSION" | grep -Eq '^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(-[0-9a-z][0-9a-z-]*(\.[0-9a-z][0-9a-z-]*)*)?$'; then
    echo "error: '$VERSION' is not a valid version (X.Y.Z, or X.Y.Z-suffix like rc.1)." >&2
    exit 2
fi
case "$VERSION" in
    *-*) PRERELEASE="true" ;;
    *)
        PRERELEASE="false"
        if [ "$VERSION" != "$CURRENT" ]; then
            echo "error: stable versions come from release PRs — $VERSION isn't the $CURRENT in gradle.properties." >&2
            exit 2
        fi
        if [ -z "$DRYRUN" ] && [ "$BRANCH" != "main" ]; then
            echo "error: stable releases run from main (on '$BRANCH'). Pre-releases can run from any branch." >&2
            exit 2
        fi
        ;;
esac
TAG="v$VERSION"

require_credentials() {
    home_props="$HOME/.gradle/gradle.properties"
    missing=""
    for prop in mavenCentralUsername mavenCentralPassword signingInMemoryKey signingInMemoryKeyPassword; do
        env_name=$(printf 'ORG_GRADLE_PROJECT_%s' "$prop")
        eval "env_val=\${$env_name:-}"
        if [ -n "$env_val" ]; then
            continue
        fi
        if [ -f "$home_props" ] && grep -q "^[[:space:]]*$prop[[:space:]]*=" "$home_props"; then
            continue
        fi
        missing="$missing $prop"
    done
    if [ -n "$missing" ]; then
        echo "error: missing Maven Central credentials:$missing" >&2
        echo "       Set them in ~/.gradle/gradle.properties or as ORG_GRADLE_PROJECT_* env vars." >&2
        exit 1
    fi
}

if [ "$DRYRUN" = "true" ]; then
    require_credentials
    echo "Dry run — uploading $VERSION to Maven Central STAGING only."
    ./gradlew publishToMavenCentral -Pversion="$VERSION"
    echo "Staged. Review at https://central.sonatype.com/ and Publish or Drop there."
    exit 0
fi

require_credentials
if [ -n "$(git status --porcelain)" ]; then
    echo "error: working tree is not clean. Commit or stash before releasing." >&2
    exit 1
fi
if git rev-parse -q --verify "refs/tags/$TAG" >/dev/null 2>&1; then
    echo "error: tag $TAG already exists — $VERSION is already released." >&2
    exit 1
fi
if ! command -v gh >/dev/null 2>&1; then
    echo "error: gh is required for the GitHub release step." >&2
    exit 1
fi

REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner 2>/dev/null || true)
echo "About to PUBLISH AND RELEASE — this is IRREVERSIBLE:"
echo "  version     : $VERSION"
echo "  tag         : $TAG"
echo "  repo        : ${REPO:-<unknown>}"
echo "  pre-release : $PRERELEASE"
echo ""
printf 'Type the version (%s) to confirm: ' "$VERSION"
read -r CONFIRM
if [ "$CONFIRM" != "$VERSION" ]; then
    echo "Aborted — confirmation did not match." >&2
    exit 1
fi

echo "==> Publishing to Maven Central"
./gradlew publishAndReleaseToMavenCentral -Pversion="$VERSION"

echo "==> Tagging $TAG"
git tag -a "$TAG" -m "Release $TAG"
git push origin "refs/tags/$TAG"

echo "==> Creating GitHub release $TAG"
NOTES=$(mktemp)
if python3 "$SCRIPT_DIR/changeset.py" notes "$VERSION" > "$NOTES"; then
    NOTES_ARGS="--notes-file $NOTES"
else
    NOTES_ARGS="--generate-notes"
fi
if [ "$PRERELEASE" = "true" ]; then
    LATEST_ARGS="--prerelease --latest=false"
else
    LATEST_ARGS="--latest"
fi
# shellcheck disable=SC2086
gh release create "$TAG" --title "$TAG" $NOTES_ARGS $LATEST_ARGS
rm -f "$NOTES"

echo "Released $VERSION."
echo "  Maven Central: https://central.sonatype.com/artifact/com.happycodelucky.appcontext/appcontext/$VERSION"
echo "  GitHub:        https://github.com/$REPO/releases/tag/$TAG"
