/* cybersecurity-motion.js — "decrypt" effect for headings marked data-decode.
   Text scrambles through cipher glyphs and resolves left to right. The real
   text is server-rendered and exposed to assistive technology via aria-label
   for the duration, so nothing is lost without JavaScript or with motion off. */
(function () {
  'use strict';
  var body = document.body;
  var motionOff = body.getAttribute('data-motion') === 'none' ||
    (window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
  if (motionOff) { return; }

  var GLYPHS = 'ABCDEF0123456789#$%&*+<>/\\=';
  var FRAME_MS = 34;

  function decode(el, delay) {
    var finalText = el.textContent;
    if (!finalText || finalText.length > 80) { return; }
    var labelHost = el.closest('h1, h2') || el;
    if (!labelHost.hasAttribute('aria-label')) { labelHost.setAttribute('aria-label', labelHost.textContent.trim()); }

    var total = finalText.length;
    var settleFrames = Math.max(14, Math.min(36, total * 2));
    var frame = 0;
    el.classList.add('is-decoding');

    function tick() {
      var resolved = Math.floor((frame / settleFrames) * total);
      var out = '';
      for (var i = 0; i < total; i++) {
        var ch = finalText.charAt(i);
        out += (i < resolved || ch === ' ') ? ch : GLYPHS.charAt(Math.floor(Math.random() * GLYPHS.length));
      }
      el.textContent = out;
      if (frame++ < settleFrames) {
        window.setTimeout(tick, FRAME_MS);
      } else {
        el.textContent = finalText;
        el.classList.remove('is-decoding');
      }
    }
    window.setTimeout(tick, delay);
  }

  document.querySelectorAll('[data-decode]').forEach(function (el, index) {
    decode(el, 180 + index * 220);
  });
})();
