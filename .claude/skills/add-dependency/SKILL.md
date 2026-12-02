---
name: add-dependency
description: Use when ShowScout needs a new library or plugin, or a version update.
---

# Add or update a dependency
1. New library? Ask the owner first (`ask-decision`).
2. Latest **stable** version (never alpha, beta, rc, dev):
   - Google: `curl -s https://dl.google.com/dl/android/maven2/<group/path>/<artifact>/maven-metadata.xml`
   - Maven Central: `curl -s https://repo1.maven.org/maven2/<group/path>/<artifact>/maven-metadata.xml`
   - Gradle plugins: `curl -s https://plugins.gradle.org/m2/<group/path>/<id>.gradle.plugin/maven-metadata.xml`
   - Filter: `grep -oE '<version>[^<]+' | cut -d'>' -f2 | grep -viE 'alpha|beta|rc|dev|-M[0-9]' | sort -V | tail -1`
3. Add it to `gradle/libs.versions.toml` in its section; libraries only when a task uses them.
4. Needed by a whole module type? Add it in the `build-logic` convention plugin, not in each module.
5. Check compatibility with Kotlin, AGP, KSP and Hilt: build with warnings as errors and run the tests.
   If something breaks, find the documented fix, write it with a comment explaining it and when to remove it.
6. Record new libraries in `docs/architecture/decisions.md`.
