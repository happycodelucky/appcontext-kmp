---
title: Installation
---

# Installation

`AppContext` is published to **Maven Central** as an Android-focused Kotlin
Multiplatform library (`minSdk 30`, `minCompileSdk 34`, JVM bytecode 21).

## Kotlin Multiplatform library (`androidMain`)

Add `:appcontext` to `androidMain` and `:appcontext-testing` to `androidHostTest`:

```kotlin
kotlin {
    sourceSets {
        androidMain.dependencies {
            implementation("com.happycodelucky.appcontext:appcontext:{{ version }}")
        }

        getByName("androidHostTest").dependencies {
            implementation("com.happycodelucky.appcontext:appcontext-testing:{{ version }}")
        }
    }
}
```

## Android application or library module

```kotlin
dependencies {
    implementation("com.happycodelucky.appcontext:appcontext:{{ version }}")
    testImplementation("com.happycodelucky.appcontext:appcontext-testing:{{ version }}")
}
```
