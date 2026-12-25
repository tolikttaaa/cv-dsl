package cv.render.web

// Scripts that WebPageTest runs in the page.

/** Loads a PDF with one empty page, but only the second attempt to get the page works. */
internal val failingPdfJs = """
    let attempts = 0;
    const viewport = ({ scale }) => ({ width: 600 * scale, height: 800 * scale });
    const page = {
      getViewport: viewport, render: () => ({ promise: Promise.resolve() }), getAnnotations: async () => [],
    };
    const pdf = { numPages: 1, getPage: async () => {
      if (attempts++ === 0) throw new Error('first attempt');
      return page;
    } };
    window.pdfjsLib = { GlobalWorkerOptions: {}, getDocument: () => ({ promise: Promise.resolve(pdf) }) };
""".trimIndent()

/**
 * Focuses every element and returns those whose outline is outside of a scrolling
 * or clipping parent, or has a contrast below 3:1, the minimum of WCAG 1.4.11.
 */
internal val badOutlines = """
    const luminance = color => color.match(/[\d.]+/g).slice(0, 3)
      .map(value => value / 255)
      .map(value => value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4)
      .reduce((sum, value, i) => sum + value * [0.2126, 0.7152, 0.0722][i], 0);
    const contrast = (a, b) => {
      const [dark, light] = [luminance(a), luminance(b)].sort((x, y) => x - y);
      return (light + 0.05) / (dark + 0.05);
    };
    const background = element => {
      const color = getComputedStyle(element).backgroundColor;
      return color.startsWith('rgb(') || !element.parentElement ? color : background(element.parentElement);
    };
    const outside = (inner, outer) => inner.left < outer.left - 0.5 || inner.right > outer.right + 0.5 ||
      inner.top < outer.top - 0.5 || inner.bottom > outer.bottom + 0.5;
    return [...document.querySelectorAll('a[href], button, [tabindex="0"]')].filter(element => {
      document.activeElement.blur();
      element.focus({ focusVisible: true });
      if (document.activeElement !== element) return false;
      const style = getComputedStyle(element);
      if (style.outlineStyle !== 'solid') return true;
      const grow = parseFloat(style.outlineOffset) + parseFloat(style.outlineWidth);
      const behind = background(grow > 0 ? element.parentElement : element);
      if (contrast(style.outlineColor, behind) < 3) return true;
      const box = element.getBoundingClientRect();
      const outline = new DOMRect(box.x - grow, box.y - grow, box.width + 2 * grow, box.height + 2 * grow);
      if (outside(outline, new DOMRect(0, 0, innerWidth, innerHeight))) return true;
      for (let parent = element.parentElement; parent; parent = parent.parentElement) {
        const clips = getComputedStyle(parent).overflow !== 'visible';
        if (clips && outside(outline, parent.getBoundingClientRect())) return true;
      }
      return false;
    }).map(element => element.outerHTML.slice(0, 120));
""".trimIndent()

/** Texts that are not completely inside of their card. */
internal val overflowingText = """
    const cards = '.work-card, .project-card, .item-card, .ref-card, .skills-table, .edu-entries, .summary-box, ' +
      '.contact-item, .contact-list, .tag, .portfolio-section';
    const texts = document.createTreeWalker(document.querySelector('main'), NodeFilter.SHOW_TEXT);
    const result = [];
    while (texts.nextNode()) {
      const text = texts.currentNode;
      if (!text.data.trim() || text.parentElement.closest('.profile + [data-type=summary] h2')) continue;
      const range = document.createRange();
      range.selectNodeContents(text);
      const box = range.getBoundingClientRect();
      if (box.width === 0) continue; // not shown
      for (let card = text.parentElement.closest(cards); card; card = card.parentElement.closest(cards)) {
        const outer = card.getBoundingClientRect();
        const inside = box.right <= outer.right + 0.5 && box.bottom <= outer.bottom + 0.5 && box.top >= outer.top - 0.5;
        if (!inside) result.push(card.className + ': ' + text.parentElement.outerHTML.slice(0, 120));
      }
    }
    return result;
""".trimIndent()
