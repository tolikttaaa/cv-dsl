# Upgrading

Changes that can need action when you update cv-dsl. Everything else is in the
[changelog](../CHANGELOG.md).

## 0.5.0

- **Subprojects write to their own build directory.** A subproject that applies
  the plugin used to write to `build/` of the root project. It now uses its own
  build directory, for example `cv/build/site`. Update deployment scripts and
  CI steps that read the files from the old place. Single-project builds do not
  change.
- **`main` receives a third argument**, the build directory. Nothing changes if
  `main` passes its arguments to `CvApplication.run`. If it calls `generate`
  itself, use `generateInto` with that directory instead:

  ```kotlin
  fun main(args: Array<String>) =
      CvApplication(myCv).generateInto(Path.of(args[2]), GenerationTarget.parse(args[1]))
  ```
