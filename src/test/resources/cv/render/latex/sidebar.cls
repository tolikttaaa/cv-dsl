%% A template for tests. It shares nothing with cvdsl.cls: a colored column holds
%% the name, the contacts and the skills, and the other sections follow in the
%% main column, which breaks between any two lines.

\ProvidesClass{sidebar}
\LoadClass{article}
\RequirePackage[a4paper, left=7.4cm, right=1.2cm, top=1.4cm, bottom=1.4cm]{geometry}
\RequirePackage{fontspec, enumitem, graphicx}
\RequirePackage{cvdsl-base}

\cvdslTemplate{sidebar}{1}

\setmainfont{SourceSansPro-Light}[
  Path       = fonts/,
  BoldFont   = SourceSansPro-Semibold,
  ItalicFont = SourceSansPro-LightIt]
\setlength\parindent{0pt}
\setlist{nosep, leftmargin=1.2em}
\pagestyle{empty}
\hypersetup{hidelinks}
\definecolor{side}{HTML}{12343B}
\definecolor{accentcolor}{HTML}{C8553D}

\AddToHook{shipout/background}{%
  \put(0,-\paperheight){\textcolor{side}{\rule{6.4cm}{\paperheight}}}}

\RenewDocumentCommand\cvdslLink{m +m}{\href{#1}{\underline{#2}}}
\cvdslSetIcon{email}{\faEnvelope}

%% The column has no size, so the main column starts at the top of the page too.
\cvdslDocumentLayout{%
  \raisebox{0pt}[0pt][0pt]{\makebox[0pt][r]{%
    \begin{minipage}[t]{5.2cm}\color{white}\raggedright
      \cvdslIfDocumentField{photo}
        {\includegraphics[width=\cvdslSetting{photoSize}]{\cvdslDocumentField{photo}}\par\medskip}{}%
      {\Huge\bfseries\cvdslDocumentField{firstName}\\\cvdslDocumentField{lastName}\par}%
      \medskip\cvdslDocumentField{tagline}\par\bigskip
      \cvdslUseContacts{\par}{\par}\par\bigskip
      \cvdslUseSection{skills}%
    \end{minipage}\hspace{1.6cm}}}%
  \cvdslUseRemainingSections}

\cvdslSectionLayout{*}{%
  {\Large\bfseries\color{accentcolor}\cvdslSectionField{title}\cvdslMark\par}%
  \nobreak\smallskip\cvdslObjects\bigskip}

\newcommand\sidebartag[1]{\textcolor{accentcolor}{\##1}}
\cvdslObjectLayout{contact}{\cvdslIcon{\cvdslField{kind}}\enspace
  \cvdslIfField{url}{\cvdslLink{\cvdslField{url}}{\cvdslField{text}}}{\cvdslField{text}}}
\cvdslObjectLayout{summary}{\cvdslField{description}\cvdslMark\par}
\cvdslObjectLayout{detail}{\textit{\cvdslField{label}} = \cvdslField{value}}
\newcommand\sidebardetails{\cvdslIfField{details}{\cvdslFieldItems{details}{}{ / }\par}{}}
\cvdslObjectLayout{skill}{%
  \textbf{\cvdslField{category}}\par\cvdslField{skills}\par\sidebardetails\cvdslMark\par\medskip}
\cvdslObjectLayout{work}{%
  \textbf{\cvdslField{company}}\cvdslMark\hfill\cvdslField{dates}\par
  \textit{\cvdslField{role}\cvdslIfField{location}{ in \cvdslField{location}}{}}\par
  \cvdslField{description}\par\sidebardetails
  \cvdslFieldItems{tags}{\sidebartag}{ \textbar{} }\cvdslMark\par\medskip}
\cvdslObjectLayout{project}{%
  \textbf{\cvdslField{name}}\cvdslIfField{company}{ for \cvdslField{company}}{}\cvdslMark
  \hfill\cvdslField{dates}\par
  \cvdslField{description}\par\sidebardetails
  \cvdslFieldItems{tags}{\sidebartag}{ \textbar{} }\cvdslMark\par\medskip}
\cvdslObjectLayout{education}{%
  \textbf{\cvdslField{degree}}\hfill\cvdslField{dates}\par
  \cvdslField{institution}\cvdslIfField{location}{ (\cvdslField{location})}{}\par
  \sidebardetails\cvdslMark\par\medskip}
\cvdslObjectLayout{referee}{%
  \textbf{\cvdslField{name}}\cvdslMark\cvdslIfField{role}{, \cvdslField{role}}{}\par
  \cvdslIfField{company}{\cvdslField{company} \cvdslField{dates}\par}{}%
  \sidebardetails\cvdslFieldItems{contacts}{}{\par}\cvdslMark\par\medskip}
\cvdslObjectLayout{item}{%
  \textbf{\cvdslField{title}}\cvdslIfField{subtitle}{ by \cvdslField{subtitle}}{}\cvdslMark
  \hfill\cvdslField{dates}\par
  \cvdslIfField{url}{\cvdslLink{\cvdslField{url}}{More}\par}{}%
  \cvdslField{description}\par\sidebardetails
  \cvdslFieldItems{tags}{\sidebartag}{ \textbar{} }\cvdslMark\par\medskip}
