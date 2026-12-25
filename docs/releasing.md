# Releasing

The repository uses semantic versions, conventional commits and Release
Please. Normal releases do not require a developer to create tags manually.

## When to release

Every merged issue raises the patch number of the unreleased version in
`gradle/libs.versions.toml`. It is not released: the Release Please PR stays
open and collects the changes.

A minor version is released when a block of the
[roadmap](https://github.com/tolikttaaa/cv-dsl/issues/46) is done. Release
Please proposes the version from the commit types, so a block without `feat:`
commits needs the footer `Release-As: X.Y.0` in its last commit. An urgent fix
can still be released as a patch version at any time.

## Normal release flow

1. Merge conventional commits to `main` only after CI succeeds.
2. The release workflow opens or updates a Release Please PR containing the
   next version and changelog.
3. Review that PR like any code change. Confirm the proposed major/minor/patch
   bump matches compatibility impact.
4. Merge the release PR. Release Please creates the `vX.Y.Z` tag and GitHub
   Release.
5. The same workflow runs `check`, builds the simple demo with its PDF, injects
   the tag as the artifact version, and uploads library/demo artifacts to the
   GitHub Release.
6. The [publish workflow](../.github/workflows/publish.yml) signs the artifacts,
   tests them in a clean project and uploads them to Maven Central. It compares
   checksums before every upload, so only the tested files are published.
7. **Maintainer:** check the upload in the
   [Central Portal](https://central.sonatype.com/publishing/deployments) and
   click **Publish**. A published version can never be changed or removed.
8. As soon as Maven Central serves the version, the workflow tests it in a clean
   project again and publishes the plugin to the Gradle Plugin Portal. It waits
   30 minutes for step 7. After that it fails: publish first, then choose
   **Re-run failed jobs**.
9. JitPack builds its own artifact from the tag on first use.

The Plugin Portal reviews the first version of a plugin by hand, which can take
a few days, and sends the result by email. Until then its repository answers
`404` for the plugin, although Maven Central already has it. Users therefore
need `mavenCentral()` in `pluginManagement`, as the README describes. After the
approval, test a project without that block, then remove the note from the
README. The `404` may stay cached for up to 12 hours.

`feat:` creates a minor release and `fix:` creates a patch release. A breaking
change must include `BREAKING CHANGE:` in the commit footer and requires a major
release. Documentation-only and test-only commits normally do not trigger a
version bump.

## Test the publishing setup

Run the **Publish** workflow by hand from the Actions tab. It is a dry run by
default: it checks the secrets and the Maven Central token, signs the artifacts,
verifies the signatures against the public key, tests the artifacts in a clean
project and validates the plugin with the Plugin Portal. Nothing is uploaded.

The build runs with the real secrets, so the workflow accepts only `main` and
release tags. Keep **Use workflow from** on `main` as well.

| Repository secret | Content |
|---|---|
| `SIGNING_KEY` | ASCII-armored private key |
| `SIGNING_KEY_PASSWORD` | Passphrase of the key |
| `GRADLE_PUBLISH_KEY`, `GRADLE_PUBLISH_SECRET` | API key of the Plugin Portal account |
| `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD` | Maven Central user token, not the login |

The signing key is `FA644E6D4755CB5F5C6E963CC2B97A3F85D33CDB` and expires on
2029-12-23. After extending it, send the public key to the keyserver again and
update `SIGNING_KEY`. After replacing it, also update the fingerprint in the
publish workflow. The Maven Central token expires on the date chosen when it was
created.

## Release failure

Do not move or replace an existing tag. Fix the problem on `main`, let CI pass,
and create a patch release. If only the build or upload of the GitHub Release
artifacts failed, choose **Re-run failed jobs** in the same run. A new run, or
**Re-run all jobs**, skips these steps, because the release already exists.

If publishing failed, choose **Re-run failed jobs**. It repeats only the missing
steps and skips versions that are already released. If the upload itself failed,
first look for it in the Central Portal: it may have arrived although the
workflow lost the connection.

Start the publish workflow by hand, with the tag and without the dry run, only
if that is not possible. It cannot see an upload that still waits in the Central
Portal or a plugin that is still being reviewed, and would upload them again. So
publish or drop a waiting upload first, and do not start the workflow while the
Plugin Portal reviews the version.

An upload that must not be released can be dropped in the Central Portal before
anyone clicks **Publish**.

## First release

`v0.1.0` is bootstrapped once when the repository is created. The manifest then
records `0.1.0`, so Release Please owns every subsequent version.
