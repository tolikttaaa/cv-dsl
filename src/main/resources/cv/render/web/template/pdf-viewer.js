'use strict';

let pdfDoc = null, pdfRendered = false, zoomIndex = 2, fitScale = 1;

const ZOOM_STEPS  = [0.5, 0.75, 1.0, 1.25, 1.5, 2.0];
const ZOOM_LABELS = ['50%', '75%', '100%', '125%', '150%', '200%'];

const pdfContainer = document.querySelector('.viewer-container');

async function initPDF() {
  document.querySelector('.zoom-out').addEventListener('click', () => zoomChange(-1));
  document.querySelector('.zoom-in').addEventListener('click', () => zoomChange(1));
  try {
    // Missing when the script of PDF.js could not be loaded.
    if (!window.pdfjsLib) throw new Error('PDF.js is not available');
    window.pdfjsLib.GlobalWorkerOptions.workerSrc =
      'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';
    pdfDoc = await window.pdfjsLib.getDocument('cv.pdf').promise;
    if (currentView === 'pdf') showPDF();
  } catch (error) {
    showPDFError(error);
  }
}

function showPDFError(error) {
  pdfRendered = false; // try again when the view is opened the next time
  const message = document.createElement('p');
  message.className = 'pdf-error';
  const link = document.createElement('a');
  link.href = 'cv.pdf';
  link.textContent = 'Open the PDF';
  message.append(`The PDF cannot be shown here: ${error.message}. `, link);
  pdfContainer.replaceChildren(message);
}

/** Renders the pages when they are shown for the first time, because the scale depends on the width. */
window.showPDF = async function() {
  if (!pdfDoc || pdfRendered) return;
  pdfRendered = true;
  try {
    const first = await pdfDoc.getPage(1);
    fitScale = (pdfContainer.clientWidth - 48) / first.getViewport({ scale: 1 }).width;
    await renderAllPages();
  } catch (error) {
    showPDFError(error);
  }
};

async function renderAllPages() {
  const scale = fitScale * ZOOM_STEPS[zoomIndex];
  pdfContainer.replaceChildren();
  for (let i = 1; i <= pdfDoc.numPages; i++) {
    const page = await pdfDoc.getPage(i);
    pdfContainer.appendChild(await renderPDFPage(page, scale, `Page ${i} of ${pdfDoc.numPages}`));
  }
  document.querySelector('.zoom-label').textContent = ZOOM_LABELS[zoomIndex];
  document.querySelector('.zoom-in').disabled  = zoomIndex >= ZOOM_STEPS.length - 1;
  document.querySelector('.zoom-out').disabled = zoomIndex <= 0;
}

async function renderPDFPage(page, scale, label) {
  const dpr   = window.devicePixelRatio || 1;
  const cssVp = page.getViewport({ scale });
  const hqVp  = page.getViewport({ scale: scale * dpr });

  const wrapper = document.createElement('div');
  wrapper.className = 'pdf-page';
  wrapper.style.width  = `${cssVp.width}px`;
  wrapper.style.height = `${cssVp.height}px`;

  const canvas = document.createElement('canvas');
  canvas.setAttribute('role', 'img');
  canvas.setAttribute('aria-label', label);
  canvas.width  = hqVp.width;
  canvas.height = hqVp.height;
  canvas.style.width  = `${cssVp.width}px`;
  canvas.style.height = `${cssVp.height}px`;
  await page.render({ canvasContext: canvas.getContext('2d'), viewport: hqVp }).promise;
  wrapper.appendChild(canvas);

  const annotations = await page.getAnnotations();
  const linkAnns = annotations.filter(a => a.subtype === 'Link' && a.url);
  if (linkAnns.length) {
    const layer = document.createElement('div');
    layer.className = 'links';
    for (const ann of linkAnns) {
      const [x1, y1, x2, y2] = cssVp.convertToViewportRectangle(ann.rect);
      const a = document.createElement('a');
      a.href = ann.url; a.target = '_blank'; a.rel = 'noopener noreferrer';
      a.setAttribute('aria-label', ann.url);
      a.style.left   = `${Math.min(x1, x2)}px`;
      a.style.top    = `${Math.min(y1, y2)}px`;
      a.style.width  = `${Math.abs(x2 - x1)}px`;
      a.style.height = `${Math.abs(y2 - y1)}px`;
      layer.appendChild(a);
    }
    wrapper.appendChild(layer);
  }
  return wrapper;
}

function zoomChange(direction) {
  const next = zoomIndex + direction;
  if (!pdfDoc || next < 0 || next >= ZOOM_STEPS.length) return;
  zoomIndex = next;
  renderAllPages().catch(showPDFError);
}

initPDF();
