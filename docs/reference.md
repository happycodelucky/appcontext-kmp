---
title: API reference
---

# API reference

Every public declaration of each published module, read from the Android ABI
dumps committed under `<module>/api/android/`. `mise run check` fails whenever
the code and its dump disagree, so this page always matches the released code.

It lists signatures only. Full KDoc comments are in the
[Dokka reference]({{ config.site_url }}api/).

{{ api_reference() }}
