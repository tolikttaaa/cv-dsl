# Architecture

`cv-dsl` follows a one-way pipeline:

```text
Kotlin DSL → immutable model → objects with named fields → template → generated files
                                   (the contract)            ├── web
                                                             ├── LaTeX
                                                             └── Markdown
```

## Packages and ownership

| Package | Responsibility | Must not own |
|---|---|---|
| `cv.model` | Immutable document tree | HTML, LaTeX, filesystem behavior |
| `cv.dsl` | Type-safe builders and rich-text matching | Output formatting |
| `cv.contract` | Object types and fields that all templates share, and the objects of one CV | Layout, output formats |
| `cv.contract.check` | Sample CVs and the check that a template supports the contract | Output formats |
| `cv.render` | Format contracts, dispatch and validation | Consumer content |
| `cv.render.web` | Safe HTML and bundled browser assets | LaTeX behavior |
| `cv.render.latex` | The CV as escaped LaTeX data, `cvdsl-base.sty`, the built-in template and fonts | Browser behavior, layout in Kotlin |
| `cv.render.markdown` | Escaped single-file Markdown document | HTML and LaTeX behavior |
| `cv.layout` | PDF layout manifest, page marks and rule verification | LaTeX markup, Gradle lifecycle |
| `cv.generation` | Output selection and consumer asset copying | Gradle lifecycle |
| `cv.gradle` | Consumer tasks and local tool orchestration | CV content |

## The contract

A template never reads the model. It gets a `CvDocument`: objects with named
fields, for example a `work` with a `role` and a `company`.
[contract.md](contract.md) lists all types and fields.

- `CvContract` and the `ObjectType` objects are the only place with the names.
  Kotlin code uses the properties, such as `work[WorkType.role]`. A required
  field returns a value, an optional one can return `null`.
- `Cv.toDocument(target)` creates the objects for one render target. It drops
  empty values and elements that the target does not show, and fails if a
  required field is empty. `CvBuilder.build()` runs it for every target, so a
  mistake is found when the CV is built.
- `ContractCheck` checks that a template is complete: it needs a layout for every
  object type and has to show the two `ContractSamples`, one with all optional
  fields and one with none. The built-in templates must pass. A template without
  a layout for some type still works for every CV that does not use the type.
- `docs/contract.md` is generated from the code. `ContractReferenceTest` fails
  when it is outdated.

Changes to the contract follow these rules: an optional field or a new type keeps
`CvContract.VERSION`. Removing or renaming one, or making a field required,
raises it.

How the formats use it:

- **Markdown:** `MarkdownTemplate` is the document and `MarkdownLayouts` has one
  layout per object type.
- **LaTeX:** Kotlin code only writes the data. `LatexValues` implements
  `ValueFormat`, which has one function per kind of value. The layouts are written
  in LaTeX, see [LaTeX templates](#latex-templates).
- **HTML** still reads the model through `RendererBundle<C>` until
  [#27](https://github.com/tolikttaaa/cv-dsl/issues/27) is done.
  `Section.renderWith` dispatches every type of the sealed `Section`, so a new
  section type does not compile until the web page supports it.

Element visibility is data, not renderer behavior: every section, entry and
contact carries a `RenderScope` (allow-list plus deny-list of `RenderTarget`s,
defaulting to "everywhere"). `Cv.visibleTo(target)` prunes the model once
before rendering, so layouts never need to consult scopes.

## LaTeX templates

The generated sources contain objects with named fields and no layout:

```latex
\cvdslObject{experience/1}{work}{
  role = {Mathematician},
  company = {\cvdslLink{https://example.com}{Analytical Engines}},
  dates = {1842 – 1843},
  tags = {\cvdslItems{{Algorithms}{Mathematics}}},
}
```

| File | Content |
|---|---|
| `cv.tex` | The document class, the settings of the PDF, the document fields, the contacts and the order of the sections |
| `sections/<id>.tex` | One section with its objects |
| `cvdsl-base.sty` | The contract in LaTeX: stores the data, runs the layouts, records page marks and reports errors. Its header documents all commands for templates |
| `cvdsl.cls` | The built-in template. It uses only the documented commands |

- A template is a document class. It defines a layout for the document, for the
  sections and for every object type, and it can place sections in any order.
- Every command of cv-dsl starts with `\cvdsl`, so it cannot clash with another
  class. Besides them, the sources use only standard LaTeX and the icons of
  `fontawesome5`.
- Mistakes stop the build with a message: a type without a layout, a section that
  the template neither shows nor omits with `\cvdslOmitSection`, or a template for
  another version of the contract. Fields that a template does not use are not a
  mistake.
- The base size, the photo size and the hyphenation are settings and not part of
  the contract, because they matter only for the PDF. A template can ignore them.

`LatexContractTest` compiles the samples with `cvdsl.cls` and with `sidebar.cls`,
a test template that shares nothing with it.

## Web page

`index.html` is a complete document: it has all sections, and the links in the
navigation are ordinary anchors. This is what readers without JavaScript, search
engines and printers get. `app.js` adds the class `js` to the `html` element, and
the rules for `.js` in `styles.css` turn the document into an application that
shows one section at a time.

- The address decides which section is shown. Links and buttons only change the
  part after `#`, and `app.js` reacts to the new address. So the back button and
  links to a section need no extra code.
- Only sections have an HTML `id`, because it comes from the CV and is part of the
  address. Everything else uses classes and cannot clash with it.
- The PDF viewer is separate. If PDF.js cannot be loaded, the rest of the page
  works, and the viewer shows a link to the PDF.

`WebPageTest` uses the page in Chrome and checks it with axe-core.

## Generated files

`CvApplication` renders every format into an empty staging directory and then
moves the files into the output directory. Their paths and checksums are kept in
`cv-dsl/<format>.files` of the build directory. The next run removes a file only
if it is on this list, is no longer generated and has not changed since. It
checks for conflicts before it changes anything, and it never follows symbolic
links below the output directory. Renderers only write files; they never clean
up.

## PDF layout verification

Page rules (`Cv.pdf.maxPages`, `PageFit` on sections and entries) are checked
against the compiled PDF in three steps:

1. `LatexRenderer` writes `layout.tsv` next to the sources: every tracked
   element with its key, label and rule. Section keys are their ids; entry
   keys extend them (`experience/2`), so an element's pages include its
   entries' pages. The sources pass the same keys to `\cvdslSection` and
   `\cvdslObject`.
2. `cvdsl-base.sty` records `mark <key> <page>` lines in `cv.pagemarks` while the
   PDF is shipped out, followed by the page count. The template puts `\cvdslMark`
   into its layouts, so the rules work with every template that does.
3. `CompileCvPdfTask` combines both into a `PdfLayoutReport`, writes
   `cv-layout.txt` and fails on any violated rule.

Marks sit inside an element's boxes, or right after a section title followed
by `\nobreak`, so they never add a page breakpoint or move a baseline.

## Public compatibility

The public API includes DSL methods, model constructors/properties, the types,
fields and version of `cv.contract`, `CvApplication`, renderer contracts, the plugin ids, the `cvGeneration`
extension properties, task names and documented output paths. Changes to these
surfaces require explicit compatibility notes and an appropriate semantic
version bump.

Generated HTML structure and LaTeX commands are observable behavior. Tests
should protect important classes, links, escaping, file names and section
ordering while avoiding full-document snapshots that obscure intentional
changes.

There are two plugin ids. `io.github.tolikttaaa.cv-dsl` is published: it applies
`CvGenerationPlugin` and adds the library in its own version. The older
`cv.dsl.generation` applies `CvGenerationPlugin` alone, for builds that take the
artifact from JitPack. It is a hand-written descriptor under
`META-INF/gradle-plugins`, because Maven Central and the Plugin Portal accept
only ids in the project's own namespace.

The artifact is compiled for an older Kotlin language level and standard library
(`artifact-kotlin` in the version catalog) than the build itself uses, so
consumers do not have to follow its Kotlin updates.

## Safety boundaries

All content text is escaped by the target renderer. Section IDs, icon command
names, photo paths and photo sizes are validated before files are written to
prevent directory traversal and generated-markup injection. Consumer assets
are copied only beneath their selected output directory.

External tools are intentionally kept at the edge: only PDF compilation needs
LuaLaTeX, and only local preview needs the JDK's `jwebserver`. Unit and web
generation tests do not depend on either process. Tests that compile a PDF are
skipped without LuaLaTeX, except in the LaTeX job of CI. Tests that use the page
are skipped without Chrome, except in the `verify` job.
