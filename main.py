"""
mkdocs-macros entry point for the docs site.

Exposes a `version` variable that markdown can reference as `{{ version }}`
for install snippets, version-pinning notes, etc., and an `api_reference()`
macro that renders the committed public-API dumps (docs/reference.md).
"""

from __future__ import annotations

import os
import re
from pathlib import Path

GRADLE_PROPERTIES = Path(__file__).resolve().parent / "gradle.properties"


def _committed_version() -> str | None:
    """`version=` from gradle.properties, or None if absent or unreleased."""
    try:
        text = GRADLE_PROPERTIES.read_text(encoding="utf-8")
    except OSError:
        return None
    match = re.search(r"^version[ \t]*[=:][ \t]*(\S+)", text, re.MULTILINE)
    if not match or match.group(1) == "0.0.0":
        return None
    return match.group(1)


def _resolve_version() -> str:
    """Compute the version string the docs should render."""
    env_version = os.environ.get("APPCONTEXT_VERSION", "").strip()
    if env_version:
        return env_version.lstrip("v")

    return _committed_version() or "main"


def _api_surface(dump: Path) -> str:
    """A committed Android ABI dump trimmed of leading/trailing blank lines."""
    return dump.read_text(encoding="utf-8").strip()


def api_reference() -> str:
    """Markdown for every published module's public API, read from the
    committed Android ABI dumps (<module>/api/android/<module>.api) — which
    `mise run check` keeps identical to the code."""
    root = GRADLE_PROPERTIES.parent
    dumps = sorted(root.glob("*/api/android/*.api"))
    if not dumps:
        return "_No API dump yet — run `mise run api:dump` and commit the `api/` directories._"
    return "\n\n".join(
        f"## `{dump.parent.parent.parent.name}`\n\n```text\n{_api_surface(dump)}\n```"
        for dump in dumps
    )


def define_env(env):  # noqa: ANN001 (mkdocs-macros API)
    """mkdocs-macros entry point — register variables and filters."""
    env.variables["version"] = _resolve_version()
    env.macro(api_reference)
