# Contributing

## Before changing code

1. Open an issue for behavior changes that affect the public DSL, generated
   HTML/LaTeX, plugin task names, or output layout.
2. Branch from `main` and use conventional commit subjects (`feat:`, `fix:`,
   `docs:`, `test:`, `refactor:`, `build:`). Release Please uses these to build
   the changelog and choose the next semantic version.
3. Keep the model renderer-independent. HTML and LaTeX decisions belong in
   their renderer packages, not in `cv.model` or `cv.dsl`.

## Required implementation sequence

For a new model element:

1. add the immutable type under `cv.model`;
2. expose it through the smallest appropriate builder under `cv.dsl`;
3. add its type or fields to `cv.contract` and fill them in `Cv.toDocument`.
   Read the rules for changes in [architecture.md](docs/architecture.md#the-contract)
   first, because templates of users depend on the names;
4. add it to both `ContractSamples`: with all optional fields and with none;
5. add a layout to `MarkdownLayouts`, to `cvdsl.cls` and to the web template
   (`objects/<type>.html`), and to the two test templates, `latex/sidebar.cls` and
   `web/sidebar`. A new kind of value also needs a function in `ValueFormat`;
6. extend the simple example so the feature can be inspected manually;
7. add focused model/DSL tests and assertions against every generated format;
8. update README/API documentation and architecture notes. When
   `ContractReferenceTest` fails, replace `docs/contract.md` with the generated
   `build/contract.md`.

For a new section type, update the sealed `Section` hierarchy and `SectionKind`.
Then `Cv.toDocument` and the entry listing of `LayoutManifest` do not compile until
they support it, and the contract tests fail until every output format has a layout
for its objects. Put `\cvdslMark` into the LaTeX layout so page rules can be
verified.

For a Gradle plugin change, test extension defaults, task registration and at
least one observable task behavior. Keep task inputs and outputs annotated so
Gradle caching and up-to-date checks remain correct.

## Test and coverage policy

Every behavior change needs a test that fails without the change. Choose the
lowest useful level:

- unit tests for builders, normalization, validation and escaping;
- renderer tests for exact fragments and edge cases;
- integration tests for generated directory/file contracts;
- Gradle plugin/task tests for build integration;
- PDF tests that compile a CV with the real LuaLaTeX and read the text of the
  PDF (`Cv.compilePdf` in `cv.testing`), for changes to `cvdsl.cls`,
  `cvdsl-base.sty` or the generated LaTeX. Pass a `TestTemplate` to use another
  template;
- browser tests that use the page in Chrome (`WebPageTest`, `cv.testing.Browser`),
  for changes to the page, its styles or scripts. They have no internet access;
- the `examples/simple` smoke build for the consumer experience.

PDF tests are skipped when LuaLaTeX is not installed. The LaTeX job in CI sets
`CV_DSL_REQUIRE_LATEX=true`, which makes them fail instead. It also uploads the
PDF of the simple example, so reviewers can look at it. A new package in
`cvdsl.cls` or `cvdsl-base.sty` must be added to
`.github/actions/setup-latex/packages.txt`.

Browser tests are skipped when Chrome is not installed. The `verify` job in CI sets
`CV_DSL_REQUIRE_BROWSER=true`, which makes them fail instead. Selenium downloads
the matching ChromeDriver on the first run.

axe-core finds only a part of all accessibility problems. After a change to the
page, also use it with the keyboard, print it and open it without JavaScript.

Changes to the published artifacts (dependencies, plugin ids, POM, supported
versions) are tested with `examples/published`, which resolves cv-dsl from a
Maven repository like a user does. Its README shows how to run it locally.

The simple example imports the root `gradle/libs.versions.toml`; do not pin a
second Kotlin plugin version in the example. This keeps its compiler metadata
compatible with the library during dependency upgrades.

Run before opening a pull request:

```bash
./gradlew clean check
./gradlew -p examples/simple clean generateWeb
```

CI enforces at least 70% line coverage across the repository. New or changed
production code should normally be at least 90% covered; do not satisfy the
global gate by testing unrelated lines. Inspect the HTML report at
`build/reports/jacoco/test/html/index.html` and mention intentionally uncovered
error paths in the pull request.

Generated output is test evidence, not source: do not commit `build/` files.
When markup changes intentionally, assert semantic anchors rather than copying
an entire brittle document snapshot.

## Version

Every pull request for an issue raises the patch number of `cv-dsl` in
`gradle/libs.versions.toml`, for example from `0.4.1-SNAPSHOT` to
`0.4.2-SNAPSHOT`. These versions are not released. See
[releasing.md](docs/releasing.md) for when a release is made.

## Pull request checklist

- [ ] Public behavior and compatibility impact are described.
- [ ] Both web and LaTeX paths are implemented where applicable.
- [ ] Tests reproduce the change and coverage remains above the gate.
- [ ] The simple example still generates and demonstrates new public behavior.
- [ ] README, KDoc and architecture are updated as needed. Changes that can need
      action from users are described in `docs/upgrading.md`.
- [ ] The unreleased version is raised.
- [ ] `./gradlew clean check` and the example smoke build pass locally.
