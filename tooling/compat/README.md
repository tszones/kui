# Older Compose versions

A separate Gradle build that compiles and tests every registry item on its own, with a Compose version a project may still have. The components are developed with the newest version only; this build finds out how far back they go.

```bash
gradle -p tooling/compat -Pcompose=1.8.0 compiled test --continue
bun tooling/compat/report.ts 1.8.0
```

There is no Gradle wrapper here, because each row needs its own Gradle. `gradle` in the row says which one. An older Android Gradle Plugin does not run on the version in the root of the repository.

- `composeVersions` in `registry/registry.json` holds the rows: a Compose version, and the oldest Kotlin, `compileSdk`, and Android Gradle Plugin that this build uses with it. Each row is the first release of a minor version, so that "1.8.0 or later" is true for 1.8.0 too.
- Every item is a project for the JVM and, unless it is only for the desktop, one for Android, made from the files in `registry/` and the items in its `registryDependencies`. One component that does not compile does not hide the others, and a missing entry in `registryDependencies` shows up as well.
- The tests are those of `core/ui`, on the JVM, with every helper in `commonTest/kotlin/dev/kui`. Keep an `expect` declaration there on one line, because this build leaves those lines out. `together` holds the ones that look at several components at once; a file that uses a component which needs a newer Compose is left out. On Android the components are compiled and Compose's own requirements on the project are checked, but nothing runs.

[compat.yml](../../.github/workflows/compat.yml) runs every row on `main`, every two hours when there is something new. A pull request gets one row, the oldest `minCompose` of the components it changes; [versions.ts](versions.ts) decides. The newest version is not part of it, because CI tests that. A run fails when a component no longer works with the version in its `minCompose`.

A screen counts as an item too. It has no tests here: it is compiled with the components and icons it brings along.

A pull request fails while a component has no `minCompose`, because `kui add` would ask for the newest Compose. It runs with the oldest row, and says so when that is the version to write down. When the component does not work with it, run every row by hand: each run names what works with its version.

`differences.json` lists the tests that cannot pass on some versions because Compose itself behaves differently there, each with the reason. They still run, and the report shows them. Add one only after finding the cause in Compose. When a user would notice it, say so under Supported versions in the documentation.

## When a component stops working

Look for an API that the old version has too. An opt-in for something that was experimental then is fine. Do not make the code harder to read, and do not change what it does on the newest version. Never use `expect` / `actual` or a second copy.

If there is no such API, the component needs a newer Compose:

```bash
gh run download <id of a run of every version> --dir results
bun tooling/compat/report.ts --table results    # the whole matrix
bun tooling/compat/report.ts --write results    # sets minCompose of every item
```

A run of every version on a branch: `gh workflow run compat.yml --ref <branch>`.

## A new Compose version

Add a row at the end of `composeVersions`. The versions come from the [Compose Multiplatform releases](https://github.com/JetBrains/compose-multiplatform/releases), the [BOM mapping](https://developer.android.com/develop/ui/compose/bom/bom-mapping), and `META-INF/com/android/build/gradle/aar-metadata.properties` in the Android artifacts.
