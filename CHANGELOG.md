# Changelog

All notable changes to this project are documented here. Releases follow
[Semantic Versioning](https://semver.org/) and are automated by Release Please.

## [0.6.0](https://github.com/tolikttaaa/cv-dsl/compare/v0.5.0...v0.6.0) (2026-12-25)


### Features

* choose where an entry can split between pages ([#85](https://github.com/tolikttaaa/cv-dsl/issues/85)) ([6472e55](https://github.com/tolikttaaa/cv-dsl/commit/6472e5575d97c761be2a58b60f80c4dc3f22c0b2)), refs [#68](https://github.com/tolikttaaa/cv-dsl/issues/68)
* define one contract for the data that templates get ([#62](https://github.com/tolikttaaa/cv-dsl/issues/62)) ([de23c82](https://github.com/tolikttaaa/cv-dsl/commit/de23c82d712bf717349f42952540c61580e20915)), refs [#25](https://github.com/tolikttaaa/cv-dsl/issues/25)
* define your own section types and fields ([#67](https://github.com/tolikttaaa/cv-dsl/issues/67)) ([4f42091](https://github.com/tolikttaaa/cv-dsl/commit/4f42091a5e87cb051938ae50b9fac1a3e2bd0120)), refs [#29](https://github.com/tolikttaaa/cv-dsl/issues/29)
* implement the template contract in HTML ([#66](https://github.com/tolikttaaa/cv-dsl/issues/66)) ([f6f043d](https://github.com/tolikttaaa/cv-dsl/commit/f6f043dcf8a390eaa44504d91987803da71cf6eb)), refs [#27](https://github.com/tolikttaaa/cv-dsl/issues/27)
* implement the template contract in LaTeX ([#64](https://github.com/tolikttaaa/cv-dsl/issues/64)) ([6beac3d](https://github.com/tolikttaaa/cv-dsl/commit/6beac3d78b132e70b3f7a71225727cefbac40ded)), refs [#26](https://github.com/tolikttaaa/cv-dsl/issues/26)
* make the web page readable without JavaScript, printable and linkable ([#65](https://github.com/tolikttaaa/cv-dsl/issues/65)) ([0ee052d](https://github.com/tolikttaaa/cv-dsl/commit/0ee052d13a43e7fe057539cd2accd943c8e44908)), refs [#40](https://github.com/tolikttaaa/cv-dsl/issues/40)


### Bug Fixes

* leave out empty lists and sections ([#83](https://github.com/tolikttaaa/cv-dsl/issues/83)) ([6fb8c80](https://github.com/tolikttaaa/cv-dsl/commit/6fb8c80116d134a8a1b1207c6fba36c3f7aec1d4)), refs [#71](https://github.com/tolikttaaa/cv-dsl/issues/71)
* show contacts and photo without a summary on the web page ([#82](https://github.com/tolikttaaa/cv-dsl/issues/82)) ([339251e](https://github.com/tolikttaaa/cv-dsl/commit/339251e128c03a733c7597c1babf7828d9201ab5)), refs [#69](https://github.com/tolikttaaa/cv-dsl/issues/69)
* use the same space between all entries of the PDF ([#84](https://github.com/tolikttaaa/cv-dsl/issues/84)) ([2b94e36](https://github.com/tolikttaaa/cv-dsl/commit/2b94e36d0e5967d9a4d3bd58264483dcee637e52)), refs [#72](https://github.com/tolikttaaa/cv-dsl/issues/72)

## [0.5.0](https://github.com/tolikttaaa/cv-dsl/compare/v0.4.0...v0.5.0) (2026-12-25)


### Before you update

Subprojects now write to their own build directory, and files that are no longer
generated are removed from the output. Read the
[upgrade notes](https://github.com/tolikttaaa/cv-dsl/blob/v0.5.0/docs/upgrading.md#050).

### Bug Fixes

* keep tags intact and leave no gaps for empty fields ([#54](https://github.com/tolikttaaa/cv-dsl/issues/54)) ([de8f0ad](https://github.com/tolikttaaa/cv-dsl/commit/de8f0ad72c2101c2b98bb2a067b2c07d54cbea87)), refs [#21](https://github.com/tolikttaaa/cv-dsl/issues/21)
* remove and replace only files that cv-dsl generated ([#58](https://github.com/tolikttaaa/cv-dsl/issues/58)) ([913f735](https://github.com/tolikttaaa/cv-dsl/commit/913f73538f0dd21f94c100d8e57bbd1829822dd5))
* remove generated files that are no longer part of the CV ([#57](https://github.com/tolikttaaa/cv-dsl/issues/57)) ([2e7fc66](https://github.com/tolikttaaa/cv-dsl/commit/2e7fc667956c03122ccac4d1a1cf9e2269797f94)), refs [#23](https://github.com/tolikttaaa/cv-dsl/issues/23)
* use the build directory of the project that applies the plugin ([#55](https://github.com/tolikttaaa/cv-dsl/issues/55)) ([1d9e2e8](https://github.com/tolikttaaa/cv-dsl/commit/1d9e2e8d2a9bafd780ac3490605a5d827ae9d859)), refs [#22](https://github.com/tolikttaaa/cv-dsl/issues/22)

## [0.4.0](https://github.com/tolikttaaa/cv-dsl/compare/v0.3.0...v0.4.0) (2026-12-24)


### Features

* publish to Maven Central and the Gradle Plugin Portal ([#47](https://github.com/tolikttaaa/cv-dsl/issues/47)) ([7fcf5d2](https://github.com/tolikttaaa/cv-dsl/commit/7fcf5d22727eb0e64f0c2e7dde23283d31deff25))

## [0.3.0](https://github.com/tolikttaaa/cv-dsl/compare/v0.2.0...v0.3.0) (2026-10-04)


### Features

* configurable PDF font size and verified page layout rules ([19d0785](https://github.com/tolikttaaa/cv-dsl/commit/19d0785a1372bbbaeaab0e695c9d6c7d72239aca))
* show the code host of repository organizations ([#17](https://github.com/tolikttaaa/cv-dsl/issues/17)) ([c886322](https://github.com/tolikttaaa/cv-dsl/commit/c886322a4a3589b94ff060f4fa4d0531d283c968))


### Bug Fixes

* keep LaTeX entries and section titles together across page breaks ([19d0785](https://github.com/tolikttaaa/cv-dsl/commit/19d0785a1372bbbaeaab0e695c9d6c7d72239aca))
* keep the space after a LaTeX link ([#15](https://github.com/tolikttaaa/cv-dsl/issues/15)) ([8eb13c2](https://github.com/tolikttaaa/cv-dsl/commit/8eb13c209e40d2215a62ebacdcc31e214e08609a))

## [0.2.0](https://github.com/tolikttaaa/cv-dsl/compare/v0.1.3...v0.2.0) (2026-07-19)


### Features

* add Markdown render format with configurable generation formats ([#8](https://github.com/tolikttaaa/cv-dsl/issues/8)) ([b6e0b97](https://github.com/tolikttaaa/cv-dsl/commit/b6e0b9726dbfeca30e9f511123fca836f4ff4339))

## [0.1.3](https://github.com/tolikttaaa/cv-dsl/compare/v0.1.2...v0.1.3) (2026-07-16)


### Bug Fixes

* scope release version across artifact build ([#6](https://github.com/tolikttaaa/cv-dsl/issues/6)) ([14c7185](https://github.com/tolikttaaa/cv-dsl/commit/14c718586d169894add1e555531323baee9ee39e))

## [0.1.2](https://github.com/tolikttaaa/cv-dsl/compare/v0.1.1...v0.1.2) (2026-07-16)


### Bug Fixes

* version release artifacts from tag ([#4](https://github.com/tolikttaaa/cv-dsl/issues/4)) ([b4c555b](https://github.com/tolikttaaa/cv-dsl/commit/b4c555b1b3fd22024fdf6670359404eb54c907aa))

## [0.1.1](https://github.com/tolikttaaa/cv-dsl/compare/v0.1.0...v0.1.1) (2026-07-16)


### Bug Fixes

* resolve build plugins from Maven Central ([228c67c](https://github.com/tolikttaaa/cv-dsl/commit/228c67cc6e2eb8292842feb347a5bd6413969156))

## [0.1.0] - 2026-07-16

### Features

- type-safe Kotlin DSL and immutable CV model;
- static web and LuaLaTeX renderers from one source;
- bundled browser assets, LaTeX class and local fonts;
- Gradle generation, PDF, site assembly and preview tasks;
- standalone example, contributor documentation and automated releases.

[0.1.0]: https://github.com/tolikttaaa/cv-dsl/releases/tag/v0.1.0
