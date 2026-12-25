/* common.js — small progressive enhancements shared by both identities. */
(function () {
  'use strict';
  document.documentElement.classList.add('js');

  var body = document.body;
  var motionOff = body.getAttribute('data-motion') === 'none' ||
    (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);

  // Entrance animations start once the web fonts are in, so headings do not
  // animate in one face and then jump to another. A timeout guards slow fonts.
  var markReady = function () { document.documentElement.classList.add('is-ready'); };
  if (document.fonts && document.fonts.ready) {
    var readyTimer = window.setTimeout(markReady, 900);
    document.fonts.ready.then(function () { window.clearTimeout(readyTimer); markReady(); });
  } else {
    markReady();
  }

  // Reveal sections as they enter the viewport. Siblings get a stagger index
  // (CSSOM custom property, allowed by the style-src CSP) so grids cascade in.
  var revealables = document.querySelectorAll('.reveal');
  revealables.forEach(function (el) {
    var i = 0, sib = el.previousElementSibling;
    while (sib && i < 8) { if (sib.classList.contains('reveal')) { i++; } sib = sib.previousElementSibling; }
    if (i) { el.style.setProperty('--i', String(i)); }
  });
  if (!motionOff && 'IntersectionObserver' in window) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.05 });
    revealables.forEach(function (el) { observer.observe(el); });
  } else {
    revealables.forEach(function (el) { el.classList.add('is-visible'); });
  }

  // Reading progress bar and a "scrolled" state for the header.
  var header = document.querySelector('.site-header');
  var progress = document.createElement('div');
  progress.className = 'scroll-progress';
  progress.setAttribute('aria-hidden', 'true');
  body.appendChild(progress);
  var ticking = false;
  var onScroll = function () {
    ticking = false;
    var doc = document.documentElement;
    var max = doc.scrollHeight - window.innerHeight;
    var ratio = max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
    progress.style.setProperty('--progress', ratio.toFixed(4));
    if (header) { header.classList.toggle('is-scrolled', window.scrollY > 8); }
  };
  window.addEventListener('scroll', function () {
    if (!ticking) { ticking = true; window.requestAnimationFrame(onScroll); }
  }, { passive: true });
  window.addEventListener('resize', onScroll, { passive: true });
  onScroll();

  // Pointer-following highlight on cards (fine pointers only, motion allowed).
  if (!motionOff && window.matchMedia && window.matchMedia('(hover: hover) and (pointer: fine)').matches) {
    document.querySelectorAll('[data-spotlight], .case-card, .index-card, .record, .edu-card, .featured-list__item')
      .forEach(function (card) {
        card.addEventListener('pointermove', function (e) {
          var r = card.getBoundingClientRect();
          card.style.setProperty('--mx', (e.clientX - r.left) + 'px');
          card.style.setProperty('--my', (e.clientY - r.top) + 'px');
        });
      });
  }

  // Close the mobile menu with Escape and return focus to its toggle.
  var toggle = document.querySelector('[data-nav-toggle]');
  var menu = document.getElementById('site-menu');
  if (toggle && menu) {
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && menu.classList.contains('show') && window.bootstrap) {
        window.bootstrap.Collapse.getOrCreateInstance(menu).hide();
        toggle.focus();
      }
    });
  }

  // Character counter for long textareas (contact form).
  document.querySelectorAll('[data-maxlength-counter]').forEach(function (field) {
    var counter = document.getElementById(field.getAttribute('data-maxlength-counter'));
    var max = parseInt(field.getAttribute('maxlength'), 10);
    if (!counter || !max) { return; }
    var update = function () { counter.textContent = field.value.length + ' / ' + max; };
    field.addEventListener('input', update);
    update();
  });

  // Footer year.
  document.querySelectorAll('[data-current-year]').forEach(function (el) {
    el.textContent = String(new Date().getFullYear());
  });
})();
