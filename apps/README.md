# Sample app

An Android Jetpack Compose sample app (`apps/android` / `:androidApp`) that
consumes `:appcontext` as a Gradle project dependency (`project(":appcontext")`).
Demo scaffolding — not published, not in the library lint/check gate, built by
`mise run build:samples` (and CI) to catch AndroidX `aar-metadata` floors.

```bash
mise run build:samples               # assemble debug APK
mise run open:android                # open apps/android in Android Studio
./gradlew :androidApp:installDebug   # build + install on a connected device
```
