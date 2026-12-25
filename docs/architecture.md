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
| `cv.render.web` | The CV as escaped HTML values, the HTML templates and the built-in one with its browser assets | LaTeX behavior, layout in Kotlin |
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

A CV can add to the contract: extra fields (`fieldsOf`) and its own types of entries
(`objects`). `CvTypes` collects them from the whole CV and checks their names. An
object of such a type is an `item` with more fields, and `details` lists all added
fields with their labels. So a template that has a layout for `item` and shows
`details` supports every CV, whatever it adds.

Changes to the contract follow these rules: an optional field or a new type keeps
`CvContract.VERSION`. Removing or renaming one, or making a field required,
raises it.

How the formats use it:

- **Markdown:** `MarkdownTemplate` is the document and `MarkdownLayouts` has one
  layout per object type.
- **LaTeX:** Kotlin code only writes the data. `LatexValues` implements
  `ValueFormat`, which has one function per kind of value. The layouts are written
  in LaTeX, see [LaTeX templates](#latex-templates).
- **HTML:** `HtmlValues` implements `ValueFormat`, `HtmlTemplate` reads and checks
  the files of a template, and `HtmlPage` fills them with a CV. The layouts are
  HTML files, see [HTML templates](#html-templates).

LaTeX and HTML templates work the same way:

| | LaTeX | HTML |
|---|---|---|
| Layout of a type | `\cvdslObjectLayout{work}{…}` | `objects/work.html` |
| Insert a field | `\cvdslField{role}` | `{{role}}` |
| Optional field | `\cvdslIfField{location}{…}{}` | `{{#location}}…{{/location}}` |
| Items of a list | `\cvdslFieldItems{tags}{\tag}{, }` | `{{#tags}}<b>{{.}}</b>{{/tags}}` |
| Field of the section around an object | `\cvdslSectionField{title}` | `{{section.title}}` |
| Field of the document | `\cvdslDocumentField{lastName}` | `{{document.lastName}}` |
| Place a section | `\cvdslUseSection{skills}` | `{{section:skills}}` |
| All other sections | `\cvdslUseRemainingSections` | `{{sections:remaining}}` |
| Leave out a section | `\cvdslOmitSection{skills}` | `{{omit:skills}}` |
| Your own type `talk` with the field `venue` | `\cvdslObjectLayout{talk}{… \cvdslField{venue}}` | `objects/talk.html` with `{{venue}}` |
| Layout of all your types without their own one | `\cvdslObjectLayout{item}{…}` | `objects/item.html` |
| All fields that the CV adds | `\cvdslFieldItems{details}{}{, }` | `{{#details}}{{label}}: {{value}}{{/details}}` |

Element visibility is data, not renderer behavior: every section, entry and
contact carries a `RenderScope` (allow-list plus deny-list of `RenderTarget`s,
defaulting to "everywhere"). `Cv.toDocument(target)` contains only what the target
shows, so layouts never need to consult scopes.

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
| `cvdsl-base.lua` | A part of `cvdsl-base.sty`: lets a box or a table split at the places that the CV allows, and puts page marks into their text |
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
- `\cvdslKeepTogether{…}` keeps its content on one page, except for the places where
  the CV calls `allowPageBreak()`. The content can be a box or a table, which TeX
  itself never splits. The built-in template uses it for entries and for the skills
  table. `PageBreaksTest` also checks it with another template.
- The base size, the photo size and the hyphenation are settings and not part of
  the contract, because they matter only for the PDF. A template can ignore them.

`LatexContractTest` compiles the samples with `cvdsl.cls` and with `sidebar.cls`,
a test template that shares nothing with it.

## HTML templates

A template is a folder with HTML files:

| File | Layout of |
|---|---|
| `index.html` | The page |
| `objects/<type>.html` | One object of this type, for example `objects/work.html` |
| `objects/item.html` | One object of a type that the CV defines, unless there is a file for the type |
| `objects/contact.html` | A contact. Optional: without it, a contact is its text with its link |
| `objects/detail.html` | A field that the CV adds. Optional: without it, it is the label, a colon and the value |
| `sections/<type>.html` | A section of this type, for example `sections/works.html`. Optional |
| `sections/default.html` | All other sections. Optional: without it, a section has its `id`, its title and its objects |

This is a complete template for a CV that has only positions and skills:

```html
{{! index.html }}
<!DOCTYPE html>
<html lang="{{language}}">
<title>{{firstName}} {{lastName}}</title>
<aside>
  <ul>{{#contacts}}<li>{{.}}</li>{{/contacts}}</ul>
  {{#section:skills}}{{.}}{{/section:skills}}
</aside>
<main>
  {{sections:remaining}}
</main>
</html>
```

```html
{{! objects/work.html }}
<h3>{{role}} at {{company}}</h3>
{{#location}}<p>{{location}}</p>{{/location}}
{{description}}
{{?tags}}<ul>{{#tags}}<li>{{.}}</li>{{/tags}}</ul>{{/tags}}
```

```html
{{! objects/skill.html }}
<p>{{category}}: {{skills}}</p>
```

The syntax is a small part of [Mustache](https://mustache.github.io/mustache.5.html),
plus `{{?…}}`:

| Tag | Result |
|---|---|
| `{{role}}` | The value, or nothing if it is missing |
| `{{#tags}}…{{/tags}}` | The block for each item. A single value has one item, a missing one has none |
| `{{.}}` | The current item of the innermost `{{#…}}` block |
| `{{?tags}}…{{/tags}}` | The block once if there is a value, for example for an element around a list |
| `{{^tags}}…{{/tags}}` | The block once if the value is missing |
| `{{! … }}` | Nothing, it is a comment |

A name belongs to the current object: the document in `index.html`, the section in
`sections/*.html`, and the object in `objects/*.html`. In a `{{#…}}` block for
contacts, details or sections, it is the contact, the detail or the section. For an
object around the current one, put its type in front, for example `{{section.title}}`
or `{{document.lastName}}`. So a new field in the contract never changes the meaning
of a name in your template.

Besides the fields in [contract.md](contract.md), there are these names:

| Name | Belongs to | Meaning |
|---|---|---|
| `contacts` | The document | Its contacts. In `objects/work.html`, for example, they are `{{document.contacts}}`. Not in `objects/contact.html`, which is the layout of one of them |
| `icon:kind` | A contact | The icon for its `kind` |
| `objects` | The section, in `sections/*.html` | Its objects, each in the layout of its type |
| `sections` | The document, in `index.html` | All sections, each in the layout of its type |
| `section:<id>` | The document, in `index.html` | The section with this `id`. If a CV can lack it, use a block: `{{#section:skills}}{{.}}{{/section:skills}}` |
| `sections:remaining` | The document, in `index.html` | All sections that `index.html` does not name |
| `omit:<id>` | The document, in `index.html` | Nothing. The page leaves out this section on purpose. It cannot be inside a block |

Values:

- cv-dsl writes and escapes all values. They are inserted after the template was
  read, so `{{…}}` in the text of a CV is just text.
- Text, lists, URLs and files can also be used in attributes, but only between
  quotes: `title="{{role}}"`. All other values are HTML and belong between the
  elements.
- Values cannot be used in `<script>`, `<style>`, `<iframe>`, HTML comments, `srcdoc`
  and attributes for events such as `onclick`. They are escaped only for HTML, so do
  not use them in attributes with JavaScript of a framework either.
- A block ends at the same place in the HTML where it starts, for example both
  between the elements or both in the same attribute.

Mistakes stop the build. The message names the file, and also the line if there is
one:

- An unknown name, a value at a wrong place, a block without an end or an empty file.
  This is checked for all files in the table above, even if the CV does not use them.
  A field that the CV adds is known if at least one entry sets it, also to an empty text.
  Files with other names are ignored, so check the spelling if a layout has no effect.
- `{{section:<id>}}` for a section that the CV does not have. This is checked only if
  the page gets to this tag, so it can be inside `{{?section:<id>}}…{{/section:<id>}}`.
- A part of the CV that would be missing: a section that is not on the page and not
  omitted, an object without a layout, or an object without any value on the page, for
  example because its layout shows something only if there is a location. A section that
  is there twice is a mistake too.

Fields and contacts that a template does not use are not a mistake.

`HtmlContractTest` renders the samples with the built-in template and with
`sidebar`, a test template that shares nothing with it.

## Web page

The built-in template is in `src/main/resources/cv/render/web/template`. Its page is
a complete document: it has all sections, and the links in the navigation are
ordinary anchors. This is what readers without JavaScript, search engines and
printers get. `app.js` adds the class `js` to the `html` element, and the rules for
`.js` in `styles.css` turn the document into an application that shows one section
at a time.

- The address decides which section is shown. Links and buttons only change the
  part after `#`, and `app.js` reacts to the new address. So the back button and
  links to a section need no extra code.
- Only sections have an HTML `id`, because it comes from the CV and is part of the
  address. Everything else uses classes and cannot clash with it.
- The name, the contacts and the photo do not belong to a section, because a CV can
  have no summary. If the first section is a summary, `app.js` shows them together,
  and `styles.css` puts the text between the contacts and the photo. Otherwise, they
  have a page of their own.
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

The build fails if a page rule (`Cv.pdf.maxPages`, `PageFit` on sections and entries)
does not hold, or if something is cut off at the end of a page. Both are checked
against the compiled PDF in three steps:

1. `LatexRenderer` writes `layout.tsv` next to the sources: every tracked
   element with its key, label and rule. Section keys are their ids; entry
   keys extend them (`experience/2`), so an element's pages include its
   entries' pages. The sources pass the same keys to `\cvdslSection` and
   `\cvdslObject`.
2. `cvdsl-base.sty` records a line for every mark in `cv.pagemarks` while the PDF is
   shipped out, followed by the page count: `mark <key> <page> <text> <paper>`. The
   last two are the distances from the mark down to the end of the text area and of
   the paper. The template puts `\cvdslMark` into its layouts, so this works with
   every template that does.
3. `CompileCvPdfTask` combines both into a `PdfLayoutReport`, writes
   `cv-layout.txt` and fails on any problem.

An element is cut off if one of its marks is below the paper, or below the text area
of a page that is too short for its content. TeX reports such a page as an "Overfull
\vbox" in the log. Without this message, the template put the element there on
purpose.

A mark belongs to the text of its element before it. If there is none yet, it belongs
to the paragraph after it. `cvdsl-base.lua` moves the mark into this text, so a page
cannot break between them, and the mark adds neither a page breakpoint nor space.
Lua finds the text because every node of the document has the number of its section or
object as an attribute. After `\cvdslObjects`, marks belong to the section again. The
number of pages is written after the last page, so it includes pages that a template
adds at the end. `PageMarkPlacementTest` checks all of this with templates that place
their marks in different ways.

`cvdsl.cls` keeps every section title on the page of its first entry.
`CompiledCvTest` checks this for every type of section.

The class also decides in one place about the space between two entries: the
macros `\cv@entry` and `\cv@lineentry`. It does not depend on what an entry
contains, and `EntrySpacingTest` measures it. The layout of an entry must not add
space at its end.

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
