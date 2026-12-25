'use strict';

// Without this script the page is a document with all sections, and the links to
// the sections are ordinary anchors. The class turns it into an application that
// shows one section at a time. The script is loaded in the head, so this happens
// before anything is painted.
document.documentElement.classList.add('js');

const find = selector => document.querySelector(selector);
const findAll = selector => [...document.querySelectorAll(selector)];

let currentView = 'portfolio'; // also read by pdf-viewer.js
let currentSection = 0;
let pressedButton = null; // the previous or next button that opens a section

/** Called at the end of the body. */
function init() {
  find('.menu-btn').addEventListener('click', () => toggleMenu());
  find('.sidebar-overlay').addEventListener('click', () => toggleMenu(false));
  findAll('.nav-item').forEach(link => link.addEventListener('click', () => toggleMenu(false)));
  find('.prev-btn').addEventListener('click', event => step(-1, event.currentTarget));
  find('.next-btn').addEventListener('click', event => step(1, event.currentTarget));
  findAll('.toggle-btn').forEach(button => button.addEventListener('click', () => {
    toggleMenu(false);
    showView(button.dataset.view);
  }));

  // A scrolling area needs the focus to be scrolled with the keyboard.
  findAll('.section-display, .viewer-container').forEach(area => { area.tabIndex = 0; });
  findAll('.portfolio-section').forEach(section => { section.tabIndex = -1; });

  document.addEventListener('keydown', onKey);
  window.addEventListener('hashchange', openAddress);
  // On a wide window the menu is the sidebar and must not block the section.
  window.matchMedia('(max-width: 900px)').addEventListener('change', () => toggleMenu(false));
  showSection(sectionInAddress());
  showView('portfolio');
}

/* ── Sections ─────────────────────────────────────────────────────────────
   The address names the section, so sections can be linked and the browser's
   back and forward buttons work. */

/** The first section if there is no address or an unknown one. */
function sectionInAddress() {
  const id = location.hash.slice(1);
  return Math.max(findAll('.portfolio-section').findIndex(section => section.id === id), 0);
}

function openAddress() {
  const index = sectionInAddress();
  toggleMenu(false);
  showView('portfolio');
  showSection(index);
  // The keyboard and screen readers continue in the new section. A pressed button
  // gets back the focus, which the new address removed, so it can be pressed again.
  const target = pressedButton?.disabled === false ? pressedButton : findAll('.portfolio-section')[index];
  pressedButton = null;
  target.focus({ preventScroll: true });
}

function step(direction, button = null) {
  const section = findAll('.portfolio-section')[currentSection + direction];
  if (!section) return;
  pressedButton = button;
  location.hash = section.id;
}

function showSection(index) {
  const sections = findAll('.portfolio-section');
  currentSection = index;
  sections.forEach((section, i) => section.classList.toggle('active', i === index));
  findAll('.nav-item').forEach((link, i) => {
    link.classList.toggle('active', i === index);
    if (i === index) link.setAttribute('aria-current', 'true');
    else link.removeAttribute('aria-current');
  });
  find('.prev-btn').disabled = index === 0;
  find('.next-btn').disabled = index === sections.length - 1;
  find('.nav-indicator').textContent =
    `${index + 1} / ${sections.length}  ·  ${sections[index].getAttribute('aria-label')}`;
  find('.section-display').scrollTop = 0;
}

/* ── Views ────────────────────────────────────────────────────────────── */

function showView(view) {
  currentView = view;
  find('.portfolio-view').classList.toggle('hidden', view !== 'portfolio');
  find('.pdf-view').classList.toggle('hidden', view !== 'pdf');
  find('.zoom-controls').classList.toggle('hidden', view !== 'pdf');
  findAll('.toggle-btn').forEach(button => {
    const active = button.dataset.view === view;
    button.classList.toggle('active', active);
    button.setAttribute('aria-pressed', String(active));
  });
  // Missing until pdf-viewer.js is loaded, which then checks the view itself.
  if (view === 'pdf' && window.showPDF) window.showPDF();
}

/* ── Menu on narrow screens ───────────────────────────────────────────── */

function toggleMenu(open = !find('.sidebar').classList.contains('open')) {
  if (open) showView('portfolio'); // the menu is a part of this view
  // The keyboard must not reach what the menu covers.
  findAll('.content-area, footer').forEach(element => { element.inert = open; });
  find('.sidebar').classList.toggle('open', open);
  find('.sidebar-overlay').classList.toggle('visible', open);
  find('.menu-btn').setAttribute('aria-expanded', String(open));
}

/* ── Keyboard ─────────────────────────────────────────────────────────── */

function onKey(event) {
  // Alt+Left, for example, is the back button of the browser.
  if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;

  if (event.key === 'Escape' && find('.sidebar').classList.contains('open')) {
    toggleMenu(false);
    find('.menu-btn').focus();
  } else if (currentView === 'portfolio' && event.key === 'ArrowLeft') {
    step(-1);
  } else if (currentView === 'portfolio' && event.key === 'ArrowRight') {
    step(1);
  } else {
    scrollWithKey(event);
  }
}

// The window itself does not scroll, so the browser scrolls the current view only
// while the focus is inside it. Otherwise this function does.
function scrollWithKey(event) {
  const area = find(currentView === 'pdf' ? '.viewer-container' : '.section-display');
  if (area.contains(document.activeElement) || find('.sidebar').classList.contains('open')) return;
  const page = area.clientHeight * 0.9;
  const distances = {
    ArrowUp: -40, ArrowDown: 40, PageUp: -page, PageDown: page, Home: -area.scrollHeight, End: area.scrollHeight,
  };
  if (!(event.key in distances)) return;
  event.preventDefault();
  area.scrollBy(0, distances[event.key]);
}
