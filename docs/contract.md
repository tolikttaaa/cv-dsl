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

Markdown and LaTeX work this way. HTML follows, see
[#27](https://github.com/tolikttaaa/cv-dsl/issues/27). The header of
[`cvdsl-base.sty`](../src/main/resources/cv/render/latex/template/cvdsl-base.sty)
describes the commands that a LaTeX template uses.

## Kinds of values

| Kind | What a template gets |
| --- | --- |
| text | Plain text on one line, escaped for the output format. |
| file | Path of a file, relative to the generated document. |
| URL | Address of a link, not meant to be shown. |
| icon | Font Awesome icon, named like its LaTeX command, for example `faCode`. |
| blocks | Paragraphs and bullet lists of rich text. |
| organization | Name of an organization as rich text: linked if it has a URL, and followed by the code host if it is a repository. |
| list | Several plain texts, in order. None of them is empty. |
| rich text | One run of text with links and styles such as bold. |
| contacts | Several `contact` objects, in order. |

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
| `type` | text | yes | One of the section types below. |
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

### `skill`

A category of skills.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `category` | text | yes | Name of the category. |
| `skills` | list | yes | The skills in it. |

### `project`

One project.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `name` | text | yes | Name of the project. |
| `company` | organization |  | Organization or repository it belongs to. |
| `dates` | text |  | Period, for example `2022`. |
| `description` | blocks |  | What the project is about. |
| `tags` | list |  | Keywords, for example technologies. |

### `education`

One education milestone.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `dates` | text | yes | Period, for example `2018 – 2022`. |
| `degree` | rich text | yes | Degree or course. An entry that is written as free text has the whole text here and no other fields. |
| `institution` | organization |  | School or university. |
| `location` | text |  | City or country of the institution. |

### `referee`

A person who can give a reference.

| Field | Kind | Required | Meaning |
| --- | --- | --- | --- |
| `name` | text | yes | Name of the person. |
| `role` | text |  | Job title of the person. |
| `company` | organization |  | Where you worked together. |
| `dates` | text |  | When you worked together. |
| `contacts` | contacts |  | How to reach the person, never an `address`. |
