'use strict';

// Without this script the page is a document with all sections, and the links to
// the sections are ordinary anchors. The class turns it into an application that
// shows one section at a time. The script is loaded in the head, so this happens
// before anything is painted.
document.documentElement.classList.add('js');

const find = selector => document.querySelector(selector);
const findAll = selector => [...document.querySelectorAll(selector)];

let currentView = 'portfolio'; // also read by pdf-viewer.js
let pages = []; // { id, title, link, parts }: what is shown together
let currentPage = 0;
let pressedButton = null; // the previous or next button that opens a page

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
  findAll('.portfolio-section, .profile').forEach(part => { part.tabIndex = -1; });

  document.addEventListener('keydown', onKey);
  window.addEventListener('hashchange', openAddress);
  // On a wide window the menu is the sidebar and must not block the section.
  window.matchMedia('(max-width: 900px)').addEventListener('change', () => toggleMenu(false));
  pages = findPages();
  showPage(pageInAddress());
  showView('portfolio');
}

/* ── Pages ────────────────────────────────────────────────────────────────
   Every section is a page. The address names it, so sections can be linked and
   the browser's back and forward buttons work. */

/** The profile is on the page of a summary at the start. Without one, it has a page of its own without a name. */
function findPages() {
  const profile = find('.profile');
  const sections = findAll('.portfolio-section').map(section => ({
    id: section.id,
    title: section.getAttribute('aria-label'),
    link: findAll('.nav-item').find(link => link.getAttribute('href') === `#${section.id}`),
    parts: [section],
  }));
  if (sections[0].parts[0].dataset.type === 'summary') {
    sections[0].parts.push(profile);
  } else if (profile.querySelector('.contact-list, .profile-photo')) {
    const link = find('.profile-link');
    link.classList.add('used');
    return [{ id: '', title: link.textContent.trim(), link, parts: [profile] }, ...sections];
  }
  return sections;
}

/** The first page if there is no address or an unknown one. */
function pageInAddress() {
  const id = location.hash.slice(1);
  return Math.max(pages.findIndex(page => page.id === id), 0);
}

function openAddress() {
  const index = pageInAddress();
  toggleMenu(false);
  showView('portfolio');
  showPage(index);
  // The keyboard and screen readers continue on the new page. A pressed button
  // gets back the focus, which the new address removed, so it can be pressed again.
  const target = pressedButton?.disabled === false ? pressedButton : pages[index].parts[0];
  pressedButton = null;
  target.focus({ preventScroll: true });
}

function step(direction, button = null) {
  const page = pages[currentPage + direction];
  if (!page) return;
  pressedButton = button;
  location.hash = page.id;
}

function showPage(index) {
  currentPage = index;
  const { title, link, parts } = pages[index];
  findAll('.portfolio-section, .profile').forEach(part => part.classList.toggle('active', parts.includes(part)));
  findAll('.nav-item').forEach(item => {
    item.classList.toggle('active', item === link);
    if (item === link) item.setAttribute('aria-current', 'true');
    else item.removeAttribute('aria-current');
  });
  find('.prev-btn').disabled = index === 0;
  find('.next-btn').disabled = index === pages.length - 1;
  find('.nav-indicator').textContent = `${index + 1} / ${pages.length}  ·  ${title}`;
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
