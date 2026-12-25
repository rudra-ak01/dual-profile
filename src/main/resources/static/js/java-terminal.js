/* Java Backend identity: presentation layer for the shared terminal core. */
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
      promptSuffix: ':~$',
      bullet: '–',
      // Section headers read like a Javadoc comment: restrained, familiar to Java developers.
      heading: function (name) { return [{ text: '/** ' + name + ' */', cls: 'heading' }]; },
      key: function (name) { return pad(name + ':', 9); },
      index: function (n) { return '[' + n + '] '; }
    }
  });
})();
