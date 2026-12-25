/* Cybersecurity identity: presentation layer for the shared terminal core.
   Same command allowlist and data contract; only formatting differs. */
(function () {
  'use strict';
  if (!window.PortfolioTerminal) { return; }
  var T = window.PortfolioTerminal;

  function pad(text, width) {
    text = String(text);
    while (text.length < width) { text += ' '; }
    return text;
  }

  T.mount('[data-terminal-root]', {
    theme: {
      promptSuffix: ' %',
      bullet: '·',
      heading: function (name) { return [{ text: '── ' + name + ' ' + new Array(Math.max(2, 30 - name.length)).join('─'), cls: 'heading' }]; },
      key: function (name) { return pad(name, 9); },
      index: function (n) { return (n < 10 ? '0' : '') + n + '  '; }
    }
  });
})();
