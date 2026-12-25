<!-- Generated from cv.contract by ContractReferenceTest. Do not edit. -->

# Template contract

Version 1.

A CV consists of objects with named fields. The DSL creates the objects, and
every output format gets the same types and names. A template decides how an
object looks and where it goes.

- The contract contains data only. Order, position, colors and separators belong
  to the template.
- Only required fields are always there. A template must expect that any other
  field is missing. An empty value counts as missing.
- Adding an optional field or a type does not change the version. A template must
  ignore fields that it does not know. Without a layout for a new type, it still
  works for every CV that does not use the type. For other CVs, the build fails
  and names the type. Removing or renaming a field or a type, or making a field
  required, needs a new version.

[HTML templates](architecture.md#html-templates) describes how a web template uses
the names. For LaTeX templates, the header of
[`cvdsl-base.sty`](../src/main/resources/cv/render/latex/template/cvdsl-base.sty)
lists the commands.

## Kinds of values

| Kind | What a template gets |
| --- | --- |
| text | Plain text on one line, escaped for the output format. |
| file | Path of a file, relative to the generated document. |
| URL | Address of a link, not meant to be shown. |
| icon | Font Awesome icon, named like its LaTeX command, for example `faCode`. |
| blocks | Paragraphs and bullet lists of rich text. None of them is empty. |
| organization | Name of an organization as rich text: linked if it has a URL, and followed by the code host if it is a repository. |
| list | Several plain texts, in order. None of them is empty. |
| details | Several `detail` objects, in order. |
| rich text | One run of text with links and styles such as bold. |
| contacts | Several `contact` objects, in order. |

## Page breaks

A CV can choose places where the PDF can continue on the next page: between the
parts of a value of the kind `blocks`, between the items of a bullet list, and
between the objects of a `skills` section. A LaTeX template gets them as
`\cvdslAllowPageBreak` inside the value or between the objects. It puts everything
that should not split anywhere else into `\cvdslKeepTogether{…}`. The build fails if
the end of an object is cut off, so a layout needs a `\cvdslMark` there. HTML
templates get nothing, because a web page has no pages.

## Document, contacts and sections

### `document`

The CV itself.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `firstName` | text | yes | Given name. |
| `lastName` | text | yes | Family name. |
| `tagline` | text |  | Short professional title. |
| `photo` | file |  | Profile photo. |
| `footer` | text |  | Text for the page footer. |
| `language` | text | yes | Language code of the content, for example `en`. |

### `contact`

One way to contact the person of the CV or a referee, for example an e-mail address.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `kind` | text | yes | What the entry is: `phone`, `telegram`, `email`, `linkedin`, `leetcode`, `github` or `address`. More kinds can be added. |
| `text` | text | yes | Text to show, for example `github.com/ada`. |
| `url` | URL |  | Where the entry links to. |

### `section`

A titled part of the CV with objects of one type.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `id` | text | yes | Unique name of the section in this CV, for example `experience`. |
| `type` | text | yes | One of the section types below, or the type of the objects if the CV defines it. |
| `title` | text | yes | Heading. The PDF and the other formats can have different ones. |
| `icon` | icon | yes | Icon that belongs to the heading. |

## Section types

| `type` | Objects | Content |
| --- | --- | --- |
| `summary` | `summary` | The introduction. It has one object, or none without a text. |
| `works` | `work` | Positions: work experience, teaching and so on. |
| `skills` | `skill` | Skills by category. |
| `projects` | `project` | Projects. |
| `education` | `education` | Education milestones. |
| `references` | `referee` | Professional references. |

## Object types

### `summary`

Introduction of the person.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `description` | blocks | yes | The introduction. |

### `work`

One position: employment, teaching and so on.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `role` | text | yes | Job title. |
| `company` | organization | yes | Employer. |
| `location` | text |  | City or country. |
| `dates` | text | yes | Period, for example `May 2021 – January 2023`. |
| `description` | blocks |  | What the position was about. |
| `tags` | list |  | Keywords, for example technologies. |
| `details` | details |  | Fields that the CV adds. |

### `skill`

A category of skills.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `category` | text | yes | Name of the category. |
| `skills` | list | yes | The skills in it. |
| `details` | details |  | Fields that the CV adds. |

### `project`

One project.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `name` | text | yes | Name of the project. |
| `company` | organization |  | Organization or repository it belongs to. |
| `dates` | text |  | Period, for example `2022`. |
| `description` | blocks |  | What the project is about. |
| `tags` | list |  | Keywords, for example technologies. |
| `details` | details |  | Fields that the CV adds. |

### `education`

One education milestone.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `dates` | text | yes | Period, for example `2018 – 2022`. |
| `degree` | rich text | yes | Degree or course. An entry that is written as free text has the whole text here and no institution or location. |
| `institution` | organization |  | School or university. |
| `location` | text |  | City or country of the institution. |
| `details` | details |  | Fields that the CV adds. |

### `referee`

A person who can give a reference.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `name` | text | yes | Name of the person. |
| `role` | text |  | Job title of the person. |
| `company` | organization |  | Where you worked together. |
| `dates` | text |  | When you worked together. |
| `contacts` | contacts |  | How to reach the person, never an `address`. |
| `details` | details |  | Fields that the CV adds. |

### `item`

An entry of a type that the CV defines, for example a talk.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `title` | text | yes | Name of the entry. |
| `subtitle` | rich text |  | Second part of the heading, for example who issued it. |
| `dates` | text |  | Date or period. |
| `url` | URL |  | Where the title links to. |
| `description` | blocks |  | What the entry is about. |
| `tags` | list |  | Keywords. |
| `details` | details |  | Fields that the CV adds. |

## What a CV adds

A CV can add fields to every type except `summary`, and it can define its own
types, see [Your own sections and fields](../README.md#your-own-sections-and-fields).

- An added field has the name that the CV gives it, for example `teamSize`, next
  to the fields above. It is a text, or a rich text if any entry of the CV uses a
  style in it. Like an optional field, it can be missing.
- `details` contains all added fields of an object with their labels. So a
  template can show them without knowing their names.
- An object of a type that the CV defines has all fields of `item` and the added
  ones. If a template has no layout for the type, it shows the object with the
  layout for `item`. The section has the same type as its objects.
- An added name starts with a lowercase letter and contains only letters and
  digits. An object cannot have two fields with the same name, but a field can have
  the name of a field of another type: a talk can have a `role`. The name of a type
  cannot be one of a type or a section type above, also not in another case.
  `document`, `section`, `sections`, `contact`, `contacts`, `objects`, `detail` and
  `details` have a meaning in templates, so they are not available. Neither is
  `default` for a type.
- If a new version of cv-dsl adds a field or a type with the same name, the build
  fails and names it.

### `detail`

A field that the CV adds to an object.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `name` | text | yes | Name of the field, for example `teamSize`. |
| `label` | text | yes | What to call it, for example `Team size`. |
| `value` | rich text | yes | The text of the field. |
