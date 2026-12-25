/* admin.js — confirmation prompts for destructive or publishing actions.
   Server-side checks remain authoritative; this only prevents slips. */
(function () {
  'use strict';
  document.addEventListener('click', function (e) {
    var trigger = e.target.closest('[data-confirm]');
    if (!trigger) { return; }
    if (!window.confirm(trigger.getAttribute('data-confirm'))) {
      e.preventDefault();
      e.stopPropagation();
    }
  }, true);
})();
