%% ============================================================================
%% cvdsl.cls — the built-in LaTeX template of cv-dsl
%%
%% The look of the generated CV, written as a template on top of the contract in
%% cvdsl-base.sty. It uses only the commands that are documented there, so any
%% other class can replace it. LatexRenderer writes both files and the fonts/
%% directory next to the generated sources.
%%
%% A class that loads this one can replace single layouts, for example with
%% \cvdslObjectLayout{work}{…}.
%%
%% Class options:
%%   green | red | indigo | orange  – accent color themes
%%   monochrome                     – black accent (print-friendly)
%%   localFont                      – load Source Sans Pro from fonts/ instead
%%                                    of the system-installed family
%%   alternative                    – compact header: tagline under the name
%%                                    (default: centered tagline banner)
%%   showLinks                      – draw the default hyperlink borders
%% ============================================================================

\ProvidesClass{cvdsl}[2026/12/25 Built-in template of cv-dsl]

% Letter paper matches the fixed layout lengths used below.
\LoadClass[letterpaper]{article}

%% ─── Options ────────────────────────────────────────────────────────────────

\newif\if@showLinks \@showLinksfalse

\DeclareOption{green}      {\def\@green{green}}
\DeclareOption{red}        {\def\@red{red}}
\DeclareOption{indigo}     {\def\@indigo{indigo}}
\DeclareOption{orange}     {\def\@orange{orange}}
\DeclareOption{monochrome} {\def\@monochrome{monochrome}}
\DeclareOption{localFont}  {\def\@local{local}}
\DeclareOption{alternative}{\def\@alternative{alternate}}
\DeclareOption{showLinks}  {\@showLinkstrue}

\ProcessOptions

%% ─── Packages ───────────────────────────────────────────────────────────────

\RequirePackage[english]{babel}               % hyphenation patterns, dates
\RequirePackage{fontspec}                     % OpenType fonts (LuaLaTeX)
\RequirePackage{scrextend}                    % \changefontsizes (before hyperref)
\RequirePackage{parskip}                      % paragraph spacing instead of indent
\RequirePackage[dvipsnames]{xcolor}           % named colors + color mixing
\RequirePackage[margin=1.5cm]{geometry}       % page margins
\RequirePackage{fontawesome5}                 % \fa* icons for titles and contacts
\RequirePackage{hyperref}                     % clickable links, PDF metadata
\RequirePackage{titlesec}                     % \section format (rule under title)
\RequirePackage{enumitem}                     % compact bullet lists
\RequirePackage{longtable}                    % section body containers
\RequirePackage{tabularx}                     % full-width skills table
\RequirePackage{etoolbox}                     % \ifundef / \ifdef option tests
\RequirePackage{tikz}                         % \cv@tag chips
\RequirePackage{graphicx}                     % profile photo
\RequirePackage{fancyhdr}                     % footer (name / page number)
\RequirePackage{cvdsl-base}                   % data and layouts of the contract

\cvdslTemplate{cvdsl}{1}

%% ─── Accent color ───────────────────────────────────────────────────────────
%% One base color selected by the theme options (default: indigo-ish navy);
%% link, accent and symbol colors are tints of it.

\definecolor{basecolor}{HTML}{000066}

\ifundef{\@green}{%
  \ifundef{\@red}{%
    \ifundef{\@indigo}{%
      \ifundef{\@orange}{%
        \ifundef{\@monochrome}{}{\definecolor{basecolor}{HTML}{000000}}%
      }{\definecolor{basecolor}{HTML}{e68a00}}%
    }{\definecolor{basecolor}{rgb}{0.2,0.07,0.48}}%
  }{\definecolor{basecolor}{HTML}{b30000}}%
}{\definecolor{basecolor}{rgb}{0.0,0.62,0.38}}

\definecolor{darkGrey}{HTML}{989898}

\colorlet{linkcolor}  {basecolor}
\colorlet{accentcolor}{linkcolor!90}
\colorlet{symbolcolor}{linkcolor!85}

%% ─── Hyperref ───────────────────────────────────────────────────────────────
%% Links stay clickable either way; showLinks merely keeps the border boxes.

\if@showLinks
  \hypersetup{breaklinks}
\else
  \hypersetup{pdfborder={0 0 0}, breaklinks}
\fi

%% ─── Page style ─────────────────────────────────────────────────────────────
%% Empty header, footer filled by the document layout.

\fancyhf{}
\fancyhfoffset{0em}
\renewcommand{\headrulewidth}{0pt}
\pagestyle{fancy}

%% ─── Section formatting ─────────────────────────────────────────────────────
%% Large left-aligned titles with a full-width rule underneath, tight spacing.

\titleformat{\section}{\Large\raggedright}{}{0em}{}[\titlerule]
\titlespacing{\section}{0pt}{2pt}{2pt}

%% ─── List style ─────────────────────────────────────────────────────────────
%% Achievement bullets: angle-arrow markers, no extra vertical space.

\setlist[itemize,1]{label=\faAngleRight, nosep, leftmargin=2em}
\setlist[itemize,2]{label=\faAngleRight, nosep, leftmargin=1.5em}

%% ─── Fonts ──────────────────────────────────────────────────────────────────
%% Source Sans Pro; Light as the body weight, Regular as its bold companion.
%% With the localFont option the OTF files bundled under fonts/ are used, so
%% the document compiles without the family being installed system-wide.

\defaultfontfeatures{Ligatures=TeX}

\ifundef{\@local}{%
  \setmainfont{Source Sans Pro Light}[
    BoldFont   = SourceSansPro-Regular,
    ItalicFont = Source Sans Pro Light Italic]
}{%
  \setmainfont{SourceSansPro-Light}[
    Path       = fonts/,
    BoldFont   = SourceSansPro-Regular,
    ItalicFont = SourceSansPro-LightIt]
}

% The base font size, 10pt unless the CV sets another one. Every other size
% (\small, \Large, tags, …) scales with it. The paragraph skip is recomputed
% because parskip derived it from the old size.
\cvdslOnSettings{%
  \cvdslIfSetting{fontSize}{%
    \changefontsizes{\cvdslSetting{fontSize}}%
    \setlength{\parskip}{0.5\baselineskip plus 2pt}%
  }{}%
}

%% ─── Inline helpers ─────────────────────────────────────────────────────────

% Links have the theme link color. The color is scoped to the text: a trailing
% \color{…} would swallow the space after the link and reset the surrounding
% text to black.
\RenewDocumentCommand\cvdslLink{m +m}{\textcolor{linkcolor}{\href{#1}{#2}}}

% \cv@tag{text} — small rounded-corner chip.
\newcommand{\cv@tag}[1]{%
  \tikz[baseline]\node[anchor=base, draw=darkGrey!70, rounded corners=0.5ex,
    inner xsep=1ex, inner ysep=0.55ex, text height=1.3ex, text depth=.25ex]{#1};%
}

% The tags of an entry. They must not be joined and split again: a tag can
% contain a comma or "...".
\newcommand\cv@tags{\cvdslFieldItems{tags}{\cv@tag}{ }}

% The fields that the CV adds to an entry, on one line that can wrap between them.
\cvdslObjectLayout{detail}{\textbf{\cvdslField{label}:} \cvdslField{value}}
\newcommand\cv@details{\cvdslFieldItems{details}{}{ \textperiodcentered\ }\strut}

% \cv@emptyline — the space below a box that takes the whole line.
\newcommand\cv@emptyline{\linebreak\null}

%% ─── Contacts ───────────────────────────────────────────────────────────────
%% The header and the referees show contacts differently, so the layout is a
%% macro that the referee layout replaces.

\cvdslObjectLayout{contact}{\cv@contact}

\newcommand\cv@contacticon{\textcolor{symbolcolor}{\cvdslIcon{\cvdslField{kind}}}}

% Header: an unbreakable box, so the rows wrap only between contacts.
\newcommand\cv@contact{%
  \mbox{\cv@contacticon\hspace{0.5em}%
    \cvdslIfField{url}{\cvdslLink{\cvdslField{url}}{\cvdslField{text}}}{\cvdslField{text}}\hspace{1em}}%
}

%% ─── Header ─────────────────────────────────────────────────────────────────

% First name in accent color, last name additionally bold small-caps.
\newcommand\cv@name{%
  \color{accentcolor}{\LARGE \MakeUppercase{\cvdslDocumentField{firstName}}
    \textsc{\textbf{\MakeUppercase{\cvdslDocumentField{lastName}}}}}\color{Black}%
}

% Tagline: centered banner by default, inline line in the alternative header.
\newcommand\cv@tagline{%
  \ifundef{\@alternative}{%
    \par{\bigskip\center{\Large\color{accentcolor}\textbf{\cvdslDocumentField{tagline}}\color{Black}}\par}\bigskip
  }{%
    \color{accentcolor}\textbf{\large{\cvdslDocumentField{tagline}}}\color{black}%
  }%
}

\newcommand\cv@contactrows{\small{\cvdslUseContacts{ }{\\}}}

% \cv@besidephoto{text} — the text, and the photo (if there is one) in a
% right-hand column of its own width.
\newcommand\cv@besidephoto[1]{%
  \cvdslIfDocumentField{photo}{%
    \begin{minipage}{\dimexpr\linewidth-\cvdslSetting{photoSize}-2em}#1\end{minipage}%
    \begin{minipage}{\cvdslSetting{photoSize}}%
      \includegraphics[width=\linewidth]{\cvdslDocumentField{photo}}%
    \end{minipage}%
  }{%
    \begin{minipage}{\linewidth}#1\end{minipage}%
  }%
}

% Name, tagline and contacts. Two layouts, see the `alternative' class option.
\newcommand\cv@header{%
  \ifundef{\@alternative}{%
    \cv@besidephoto{\color{accentcolor}\cv@name\color{black}\\\cv@contactrows}%
    \cv@tagline
  }{%
    \cv@besidephoto{\cv@name\\\cv@tagline\smallskip\\\cv@contactrows}%
    \bigskip
    \cvdslIfDocumentField{photo}{}{\cv@emptyline}%
  }%
}

\cvdslDocumentLayout{%
  \fancyfoot[C]{\textsc{\cvdslDocumentField{footer}}}%
  \fancyfoot[R]{\thepage}%
  \cv@header\par
  \cvdslUseRemainingSections
}

%% ─── Section title ──────────────────────────────────────────────────────────

% Accent-colored icon + small-caps title; the PDF bookmark gets the plain text.
\newcommand\cv@sectiontitle{%
  \section{\texorpdfstring
    {\color{accentcolor}\cvdslSectionField{icon}\enspace\textsc{\cvdslSectionField{title}}}
    {\cvdslSectionField{title}}}%
  \cvdslMark\nobreak
}

%% ─── Section body layout ────────────────────────────────────────────────────
%% Every section except skills and references is a single-column
%% longtable whose rows are minipages of width \linewidth - 1.5em. longtable
%% centers its content, which gives all these sections one common left edge —
%% keep that invariant when adding new section types.
%%
%% Page breaks are allowed between entries only: an entry never splits, and a
%% section title always stays with the first entry. longtable itself allows a
%% break right before the table (\penalty\z@ in \LT@start), and forces one if the
%% first row does not fit on the page (\vfil\break); every longtable here follows a
%% section title, so both are removed, and TeX breaks the page before the title.
%% \LT@start is defined under expl3 syntax, so it is edited as a token list rather
%% than retokenized with \patchcmd.

\ExplSyntaxOn
\cs_new_protected:Npn \cv@keepwithtitle #1#2
  {
    \tl_if_in:NnTF \LT@start {#1}
      { \tl_greplace_once:Nnn \LT@start {#1} {#2} }
      {
        \ClassError { cvdsl } { Cannot~keep~section~titles~with~their~first~entry }
          { The~installed~longtable~package~no~longer~defines~\token_to_str:N \LT@start~as~expected. }
      }
  }
\cv@keepwithtitle { \penalty \z@ } { \penalty \@M }
\cv@keepwithtitle { \vfil \break } { }
\ExplSyntaxOff

\cvdslSectionLayout{*}{%
  \cv@sectiontitle
  \begin{longtable}{l}\cvdslObjects\end{longtable}%
}

%% ─── Summary ────────────────────────────────────────────────────────────────

\cvdslObjectLayout{summary}{%
  \begin{minipage}[t]{\dimexpr(\linewidth) - 1.5em}\cvdslField{description}\cvdslMark\end{minipage}\\*%
}

%% ─── Skills ─────────────────────────────────────────────────────────────────
%% Categories right-aligned at their natural width; the values column takes
%% the rest of the line at any font size.

\cvdslSectionLayout{skills}{%
  \cv@sectiontitle
  \renewcommand{\arraystretch}{1.1}%
  \begin{tabularx}{\linewidth}{r X}\cvdslObjects\end{tabularx}%
  \cv@emptyline
}

\cvdslObjectLayout{skill}{%
  \textbf{\cvdslField{category}} & \cvdslField{skills}\cvdslIfField{details}{\newline\cv@details}{}\cvdslMark\\}

%% ─── Works (experience / teaching) ──────────────────────────────────────────
%% Header line: bold role, small-caps company, location — dates flushed right.
%% It is glued to the body row; breaks happen between entries. Without tags, the
%% entry ends with an empty line of their size, like an entry with tags.

\cvdslObjectLayout{work}{%
  \noindent
  \makebox[\dimexpr(\linewidth) - 1.5em][l]{\cvdslMark
    \textbf{\cvdslField{role}, \textsc{\cvdslField{company}}\cvdslIfField{location}{, \cvdslField{location}}{}}%
    \hfill\textbf{\cvdslField{dates}}}\\*
  \begin{minipage}[t]{\dimexpr(\linewidth) - 1.5em}
    \begin{minipage}[t]{\dimexpr(\linewidth)}\cvdslField{description}%
      \cvdslIfField{details}{\par\cv@details}{}\end{minipage}%
    \cvdslIfField{tags}{\\\footnotesize\cv@tags}{\footnotesize}\cvdslMark\\
  \end{minipage}\\%
}

%% ─── Projects ───────────────────────────────────────────────────────────────

\cvdslObjectLayout{project}{%
  \begin{minipage}[t]{\dimexpr(\linewidth) - 1.5em}
    \textbf{\textsc{\cvdslField{name}}}\cvdslIfField{company}{, \textbf{\cvdslField{company}}}{}%
    \hfill\textbf{\cvdslField{dates}}\smallskip\\
    \cvdslField{description}\par
    \cvdslIfField{details}{\cv@details\par}{}%
    \cvdslIfField{tags}{\smallskip\footnotesize\cv@tags\cvdslMark\\}{\cvdslMark\footnotesize\mbox{}}%
  \end{minipage}\\%
}

%% ─── Types that a CV defines itself ─────────────────────────────────────────
%% The layout for talks, certifications and so on, unless there is one for the
%% type. An entry with a heading only takes one line. After any other entry there
%% is an empty line of the size of tags, like after a position or a project.

\newcommand\cv@ifitembody[2]{%
  \cvdslIfField{description}{#1}{\cvdslIfField{details}{#1}{\cvdslIfField{tags}{#1}{#2}}}}

\cvdslObjectLayout{item}{%
  \begin{minipage}[t]{\dimexpr(\linewidth) - 1.5em}
    \textbf{\cvdslIfField{url}{\cvdslLink{\cvdslField{url}}{\cvdslField{title}}}{\cvdslField{title}}}%
    \cvdslIfField{subtitle}{, \cvdslField{subtitle}}{}%
    \hfill\textbf{\cvdslField{dates}}\cvdslMark\strut\par
    \cvdslIfField{description}{\cvdslField{description}\par}{}%
    \cvdslIfField{details}{\cv@details\par}{}%
    \cvdslIfField{tags}{\smallskip{\footnotesize\cv@tags\par}}{}%
    \cv@ifitembody{\cvdslMark\footnotesize\mbox{}}{}%
  \end{minipage}\\%
}

%% ─── Education ──────────────────────────────────────────────────────────────
%% Two-column rows inside the shared section layout: a right-aligned bold dates
%% column sized to exactly a "YYYY – YYYY" range (measured in bold at document
%% start, once the font is loaded), and a description column taking the rest.

\newlength{\educolumn}
\AtBeginDocument{\settowidth{\educolumn}{\textbf{0000 – 0000}}}

\cvdslObjectLayout{education}{%
  \begin{minipage}[t]{\educolumn}\raggedleft\textbf{\cvdslField{dates}}\end{minipage}\hspace{1em}%
  \begin{minipage}[t]{\dimexpr(\linewidth) - 1.5em - \educolumn - 1em}%
    \cvdslField{degree}%
    \cvdslIfField{institution}{: \textbf{\cvdslField{institution}}}{}%
    \cvdslIfField{location}{\cvdslIfField{institution}{, }{: }\cvdslField{location}}{}%
    \cvdslIfField{details}{\newline\cv@details}{}%
    \cvdslMark
  \end{minipage}\\%
}

%% ─── Referees ───────────────────────────────────────────────────────────────
%% Up to three references per row, in columns of equal width. The section has
%% the left edge and the gaps of the longtable sections. Every line of a
%% reference is a paragraph of its own, so an empty value leaves no line behind.

\newcount\cv@refereecolumn
\newlength{\cv@refereegap}
\newlength{\cv@refereewidth}

\cvdslSectionLayout{references}{%
  \cv@sectiontitle
  \par\nobreak\vskip\LTpre\nointerlineskip
  \parskip\z@
  \leftskip0.75em
  \cv@refereecolumn\z@
  \cv@refereegap2em
  \cv@refereewidth\dimexpr(\linewidth - 1.5em - 2\cv@refereegap)/3\relax
  \cvdslObjects
  \par\vskip\LTpost
}

\cvdslObjectLayout{referee}{%
  \ifnum\cv@refereecolumn=3
    \par\vskip\bigskipamount
    \cv@refereecolumn\z@
  \fi
  \ifnum\cv@refereecolumn>\z@\hspace{\cv@refereegap}\fi
  \advance\cv@refereecolumn\@ne
  \begin{minipage}[t]{\cv@refereewidth}
    \raggedright
    \let\cv@contact\cv@refereecontact
    \strut\textbf{\cvdslField{name}}\cvdslMark\par
    \small
    \cvdslIfField{role}{\emph{\cvdslField{role}}\par}{}%
    \cvdslIfField{company}
      {\textsc{\cvdslField{company}}\cvdslIfField{dates}{, \cvdslField{dates}}{}\par}
      {\cvdslIfField{dates}{\cvdslField{dates}\par}{}}%
    \cvdslIfField{details}{\cvdslFieldItems{details}{}{\par}\par}{}%
    \cvdslIfField{contacts}{\smallskip\cvdslField{contacts}}{}%
  \end{minipage}%
  \ignorespaces
}

% A contact of a referee is a paragraph. All icons take the same width, so that
% the texts start at the same position.
\newcommand\cv@refereecontact{%
  \cvdslGetField{text}{\cv@address}%
  \cv@fitaddress
  \hangindent1.6em\hangafter\@ne
  \hyphenpenalty\@M
  \makebox[1.6em][l]{\makebox[1.2em]{\cv@contacticon}}%
  \cvdslIfField{url}{\cvdslLink{\cvdslField{url}}{\cv@address}}{\cv@address}\par
}

% \cv@fitaddress — if \cv@address is too long for one line, it can continue on
% the next one: best after "@" or "/", then after ".", and only if there is no
% other way after any character. There is never a hyphen, because it would change
% the address.
\ExplSyntaxOn
\cs_new_protected:Npn \cv@fitaddress
  {
    \hbox_set:Nn \l_tmpa_box { \cv@address }
    \dim_compare:nNnT { \box_wd:N \l_tmpa_box } > { \linewidth - 1.6em }
      {
        \regex_replace_all:nnN { \c[LO][^@/\.] } { \0 \c{penalty}1000\c{relax} } \cv@address
        \regex_replace_all:nnN { \c[LO]\. }      { \0 \c{penalty}100\c{relax} }  \cv@address
        \regex_replace_all:nnN { \c[LO][@/] }    { \0 \c{penalty}0\c{relax} }    \cv@address
      }
  }
\ExplSyntaxOff
