# Published consumer

A project that installs cv-dsl the way a user does. It resolves the plugin and
the library from Maven repositories and never uses the sources of this
repository, so it catches mistakes in the published artifacts that
[`examples/simple`](../simple) cannot see.

Test a release:

```bash
./gradlew -p examples/published generateCv
```

Test the current sources before a release:

```bash
CV_DSL_VERSION=0.0.0-local ./gradlew publishAllPublicationsToReleaseCheckRepository
./gradlew -p examples/published generateCv \
    -PcvDslVersion=0.0.0-local -PcvDslRepository="file://$PWD/build/release-check"
```

Add `-PkotlinVersion=2.1.21` to test another Kotlin version.
