package cv.render.web

import cv.model.Cv
import cv.render.renderWith

/**
 * Renders the shared page chrome around the type-specific CV structures.
 *
 * The page is a complete document with all sections. `app.js` adds the navigation
 * that shows one section at a time. Only sections have an `id`, because it is part
 * of their address (`#projects`) and comes from the CV.
 */
@Suppress("LongMethod") // Keeping the static page shell together makes its HTML hierarchy readable.
internal fun Cv.renderWebDocument(): String {
    val fullName = "$firstName $lastName"
    val context = WebRenderContext(this)
    val navigation = sections.joinToString("\n") { section ->
        """
            |<a class="nav-item" href="#${section.id}">
            |  <i class="fa-solid fa-${section.webIcon()}" aria-hidden="true"></i>${h(section.webTitle)}
            |</a>
        """.trimMargin()
    }
    val sectionMarkup = sections.joinToString("\n") { section ->
        """
            |<section class="portfolio-section" id="${section.id}" aria-label="${h(section.webTitle)}">
            |  ${section.renderWith(WebRendererBundle, context)}
            |</section>
        """.trimMargin()
    }

    return """
        |<!DOCTYPE html>
        |<html lang="en">
        |<head>
        |  <meta charset="UTF-8">
        |  <meta name="viewport" content="width=device-width, initial-scale=1.0">
        |  <title>${h(fullName)} — Portfolio</title>
        |  <link rel="icon" type="image/png" href="favicon.png">
        |  <link rel="preconnect" href="https://fonts.googleapis.com">
        |  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
        |  <link href="https://fonts.googleapis.com/css2?family=Source+Sans+3:ital,wght@0,300;0,400;0,600;0,700;1,300;1,400&amp;display=swap" rel="stylesheet">
        |  <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css">
        |  <link rel="stylesheet" href="styles.css">
        |  <script src="app.js"></script>
        |</head>
        |<body>
        |  <div class="sidebar-overlay"></div>
        |
        |  <header class="app-header">
        |    <div class="h-left">
        |      <button class="menu-btn" type="button" title="Sections" aria-expanded="false">
        |        <i class="fa-solid fa-bars" aria-hidden="true"></i>
        |      </button>
        |      <div class="h-identity">
        |        <h1>${h(fullName)}</h1>
        |        <p class="h-tagline">${h(tagline)}</p>
        |      </div>
        |    </div>
        |    <div class="view-toggle" role="group" aria-label="View">
        |      <button class="toggle-btn" type="button" data-view="portfolio">Portfolio</button>
        |      <button class="toggle-btn" type="button" data-view="pdf">CV</button>
        |    </div>
        |    <div class="h-actions">
        |      <span class="zoom-controls hidden">
        |        <button class="zoom-btn zoom-out" type="button" title="Zoom out">−</button>
        |        <span class="zoom-label">100%</span>
        |        <button class="zoom-btn zoom-in" type="button" title="Zoom in">+</button>
        |      </span>
        |      <a class="download-btn" href="cv.pdf" download="CV.pdf" aria-label="Download PDF">
        |        <i class="fa-solid fa-download" aria-hidden="true"></i><span class="btn-label">PDF</span>
        |      </a>
        |    </div>
        |  </header>
        |
        |  <main>
        |    <div class="view-panel pdf-view hidden">
        |      <div class="viewer-container">
        |        <span class="pdf-loading">Loading…</span>
        |      </div>
        |    </div>
        |
        |    <div class="view-panel portfolio-view">
        |      <div class="sidebar">
        |        <nav class="sb-nav" aria-label="Sections">
        |          <div class="sb-nav-label" aria-hidden="true">Sections</div>
        |          $navigation
        |        </nav>
        |      </div>
        |      <div class="content-area">
        |        <div class="section-display">
        |          $sectionMarkup
        |        </div>
        |        <div class="section-nav-bar">
        |          <button class="nav-btn prev-btn" type="button">
        |            <i class="fa-solid fa-chevron-left" aria-hidden="true"></i> Previous
        |          </button>
        |          <span class="nav-indicator" aria-live="polite"></span>
        |          <button class="nav-btn next-btn" type="button">
        |            Next <i class="fa-solid fa-chevron-right" aria-hidden="true"></i>
        |          </button>
        |        </div>
        |      </div>
        |    </div>
        |  </main>
        |
        |  <footer>
        |    Generated from a Kotlin DSL via GitHub Actions &amp; deployed to GitHub Pages.
        |  </footer>
        |
        |  <script>init();</script>
        |  <script src="https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js"></script>
        |  <script src="pdf-viewer.js"></script>
        |</body>
        |</html>
    """.trimMargin()
}
