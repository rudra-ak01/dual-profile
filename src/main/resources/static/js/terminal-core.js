/*!
 * terminal-core.js — shared, allowlisted portfolio terminal.
 *
 * This is an application-level explorer, NOT a shell:
 *  - Only commands in the frozen COMMANDS table exist. Anything else gets a
 *    suggestion; nothing is ever evaluated, executed or sent to the server.
 *  - Each command maps to one fixed, read-only endpoint under the configured
 *    public API base. User input is never used to build a URL.
 *  - Output is written with textContent; links are only created for http(s)
 *    URLs or same-site paths returned by the public API.
 *
 * The pure helpers (parse, complete, suggest, render) are exported for tests.
 */
(function (root, factory) {
  'use strict';
  var api = factory();
  if (typeof module === 'object' && module.exports) {
    module.exports = api;
  } else {
    root.PortfolioTerminal = api;
  }
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  var MAX_INPUT = 64;
  var MAX_HISTORY = 50;

  /** The complete allowlist. endpoint is a fixed suffix of the public API base. */
  var COMMANDS = Object.freeze({
    help:       Object.freeze({ description: 'List the commands this terminal understands', endpoint: null }),
    whoami:     Object.freeze({ description: 'Who this portfolio belongs to', endpoint: '' }),
    about:      Object.freeze({ description: 'A short introduction and background', endpoint: '/about' }),
    skills:     Object.freeze({ description: 'Technical profile, grouped by area', endpoint: '/skills' }),
    projects:   Object.freeze({ description: 'Published projects and case studies', endpoint: '/projects' }),
    experience: Object.freeze({ description: 'Professional experience', endpoint: '/experience' }),
    education:  Object.freeze({ description: 'Academic background', endpoint: '/education' }),
    contact:    Object.freeze({ description: 'How to get in touch', endpoint: '/contact' }),
    github:     Object.freeze({ description: 'GitHub profile link', endpoint: '/profiles' }),
    linkedin:   Object.freeze({ description: 'LinkedIn profile link', endpoint: '/profiles' }),
    clear:      Object.freeze({ description: 'Clear the screen', endpoint: null })
  });
  var COMMAND_NAMES = Object.freeze(Object.keys(COMMANDS));

  function has(name) {
    return Object.prototype.hasOwnProperty.call(COMMANDS, name);
  }

  // ------------------------------------------------------------------ parsing

  function levenshtein(a, b) {
    var prev = [], cur = [], i, j;
    for (j = 0; j <= b.length; j++) { prev[j] = j; }
    for (i = 1; i <= a.length; i++) {
      cur = [i];
      for (j = 1; j <= b.length; j++) {
        cur[j] = Math.min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
      }
      prev = cur;
    }
    return prev[b.length];
  }

  /** Closest known command for a typo, or null. */
  function suggest(input) {
    var name = String(input || '').toLowerCase().slice(0, 24);
    if (!name) { return null; }
    var prefixed = COMMAND_NAMES.filter(function (c) { return c.indexOf(name) === 0; });
    if (prefixed.length === 1) { return prefixed[0]; }
    var best = null, bestScore = 3;
    COMMAND_NAMES.forEach(function (c) {
      var score = levenshtein(name, c);
      if (score < bestScore) { best = c; bestScore = score; }
    });
    return best;
  }

  /** Commands starting with the typed prefix (for Tab completion). */
  function complete(prefix) {
    var p = String(prefix || '').trim().toLowerCase();
    if (!p || /\s/.test(p)) { return []; }
    return COMMAND_NAMES.filter(function (c) { return c.indexOf(p) === 0; });
  }

  /**
   * Parses one line of input into a command request.
   * Returns { ok, empty, command, args, error, suggestion }.
   */
  function parse(raw) {
    if (typeof raw !== 'string') {
      return { ok: false, error: 'Input could not be read.' };
    }
    var trimmed = raw.trim();
    if (!trimmed) { return { ok: true, empty: true }; }
    if (trimmed.length > MAX_INPUT) {
      return { ok: false, error: 'That input is too long. Commands are single words; try "help".' };
    }
    var tokens = trimmed.split(/\s+/);
    var name = tokens[0].toLowerCase();
    if (!/^[a-z]{1,16}$/.test(name) || !has(name)) {
      return {
        ok: false,
        unknown: true,
        error: 'command not found: ' + tokens[0].slice(0, 24),
        suggestion: suggest(name)
      };
    }
    var args = tokens.slice(1);
    if (name === 'help') {
      if (args.length > 1) { return { ok: false, error: 'help takes at most one command name.' }; }
      if (args.length === 1 && !has(args[0].toLowerCase())) {
        return { ok: false, error: 'No help for "' + args[0].slice(0, 24) + '".', suggestion: suggest(args[0]) };
      }
      return { ok: true, command: 'help', args: args.map(function (a) { return a.toLowerCase(); }) };
    }
    if (args.length > 0) {
      return { ok: false, error: name + ' does not take arguments. Try "' + name + '" on its own.' };
    }
    return { ok: true, command: name, args: [] };
  }

  // ---------------------------------------------------------------- rendering
  // Renderers turn API JSON into lines of segments: { text, cls?, href? }.

  function line() { return Array.prototype.slice.call(arguments).filter(Boolean); }
  function seg(text, cls, href) { return { text: text == null ? '' : String(text), cls: cls, href: href }; }
  function blank() { return []; }

  function safeHref(url) {
    if (typeof url !== 'string') { return null; }
    if (/^https?:\/\/[^\s"<>]+$/i.test(url)) { return url; }
    if (/^\/(?!\/)[A-Za-z0-9\-._~\/]*$/.test(url)) { return url; }
    if (/^mailto:[^\s"<>@:\/]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$/.test(url)) { return url; }
    return null;
  }

  function linkSeg(text, url) {
    var href = safeHref(url);
    return href ? seg(text, 'link', href) : seg(text);
  }

  function paragraphs(list, indent) {
    var out = [];
    (list || []).forEach(function (p, i) {
      if (i > 0) { out.push(blank()); }
      out.push(line(seg((indent || '') + p)));
    });
    return out;
  }

  var renderers = {
    help: function (_data, theme, args) {
      if (args && args.length === 1) {
        return [line(seg(args[0], 'key'), seg('  ' + COMMANDS[args[0]].description))];
      }
      var out = [theme.heading('available commands')];
      COMMAND_NAMES.forEach(function (name) {
        out.push(line(seg('  ' + pad(name, 12), 'key'), seg(COMMANDS[name].description, 'dim')));
      });
      out.push(blank());
      out.push(line(seg('Tab completes a command, ↑ and ↓ recall history, Ctrl+L clears.', 'dim')));
      return out;
    },

    whoami: function (d, theme) {
      return [
        theme.heading('whoami'),
        line(seg(theme.key('name')), seg(d.name)),
        line(seg(theme.key('role')), seg(d.role)),
        blank(),
        line(seg(d.introduction))
      ];
    },

    about: function (d, theme) {
      var out = [theme.heading('about'), line(seg(d.introduction))];
      if (d.biography && d.biography.length) { out.push(blank()); out = out.concat(paragraphs(d.biography)); }
      if (d.interests && d.interests.length) {
        out.push(blank());
        out.push(line(seg('interests', 'accent')));
        d.interests.forEach(function (i) { out.push(line(seg('  ' + theme.bullet + ' ' + i))); });
      }
      if (out.length === 2) { out.push(blank(), line(seg('A longer introduction has not been published yet.', 'dim'))); }
      out.push(blank(), line(seg('Read more: ', 'dim'), linkSeg('/about', '/about')));
      return out;
    },

    skills: function (list, theme) {
      if (!list.length) { return [theme.heading('skills'), line(seg('No technical profile has been published yet.', 'dim'))]; }
      var out = [theme.heading('skills')];
      list.forEach(function (cat, i) {
        if (i > 0) { out.push(blank()); }
        out.push(line(seg(cat.name, 'accent')));
        cat.skills.forEach(function (s) {
          out.push(line(seg('  ' + theme.bullet + ' ' + pad(s.name, 26)), seg(s.evidence, 'dim')));
        });
      });
      return out;
    },

    projects: function (list, theme) {
      if (!list.length) { return [theme.heading('projects'), line(seg('No projects have been published yet.', 'dim'))]; }
      var out = [theme.heading('projects')];
      list.forEach(function (p, i) {
        if (i > 0) { out.push(blank()); }
        out.push(line(seg(theme.index(i + 1), 'dim'), seg(p.title, 'accent')));
        out.push(line(seg('   ' + p.summary)));
        if (p.technologies && p.technologies.length) {
          out.push(line(seg('   stack  ', 'key'), seg(p.technologies.join(', '), 'dim')));
        }
        out.push(line(seg('   read   ', 'key'), linkSeg(p.path, p.path)));
      });
      return out;
    },

    experience: function (list, theme) {
      if (!list.length) { return [theme.heading('experience'), line(seg('No experience records have been published yet.', 'dim'))]; }
      var out = [theme.heading('experience')];
      list.forEach(function (e, i) {
        if (i > 0) { out.push(blank()); }
        out.push(line(seg(e.position, 'accent'), seg(' · ' + e.organization)));
        out.push(line(seg('   ' + e.period + (e.location ? ' · ' + e.location : ''), 'dim')));
        (e.summary || []).forEach(function (p) { out.push(line(seg('   ' + p))); });
        if (e.highlight) { out.push(line(seg('   ' + theme.bullet + ' ' + e.highlight))); }
      });
      out.push(blank(), line(seg('Full timeline: ', 'dim'), linkSeg('/experience', '/experience')));
      return out;
    },

    education: function (list, theme) {
      if (!list.length) { return [theme.heading('education'), line(seg('No education records have been published yet.', 'dim'))]; }
      var out = [theme.heading('education')];
      list.forEach(function (e, i) {
        if (i > 0) { out.push(blank()); }
        out.push(line(seg(e.qualification + (e.fieldOfStudy ? ', ' + e.fieldOfStudy : ''), 'accent')));
        out.push(line(seg('   ' + e.institution + (e.period ? ' · ' + e.period : ''), 'dim')));
      });
      return out;
    },

    contact: function (d, theme) {
      var out = [theme.heading('contact')];
      if (d.publicEmail) { out.push(line(seg(theme.key('email')), linkSeg(d.publicEmail, 'mailto:' + d.publicEmail))); }
      (d.profiles || []).forEach(function (p) { out.push(line(seg(theme.key(p.platform)), linkSeg(p.url, p.url))); });
      if (d.formEnabled) { out.push(line(seg(theme.key('form')), linkSeg('/contact', '/contact'))); }
      if (out.length === 1) { out.push(line(seg('Contact details have not been published yet.', 'dim'))); }
      return out;
    },

    github: function (list, theme) { return profileLink(list, theme, 'github', 'GitHub'); },
    linkedin: function (list, theme) { return profileLink(list, theme, 'linkedin', 'LinkedIn'); }
  };

  function profileLink(list, theme, platform, label) {
    var match = (list || []).filter(function (p) { return p.platform === platform; })[0];
    if (!match) { return [line(seg('No ' + label + ' profile has been published.', 'dim'))]; }
    return [line(seg(theme.key(platform)), linkSeg(match.url, match.url))];
  }

  function pad(text, width) {
    text = String(text);
    return text.length >= width ? text + ' ' : text + new Array(width - text.length + 1).join(' ');
  }

  var defaultTheme = {
    bullet: '-',
    heading: function (name) { return line(seg('# ' + name, 'heading')); },
    key: function (name) { return pad(name, 8); },
    index: function (n) { return (n < 10 ? '0' : '') + n + ' '; }
  };

  function render(command, data, theme, args) {
    var r = renderers[command];
    return r ? r(data, theme || defaultTheme, args || []) : [];
  }

  // ------------------------------------------------------------------- widget

  function Terminal(rootEl, options) {
    this.root = rootEl;
    this.options = options || {};
    this.theme = Object.assign({}, defaultTheme, this.options.theme || {});
    this.apiBase = rootEl.getAttribute('data-api-base') || '/api/public/portfolio';
    this.promptText = (rootEl.getAttribute('data-prompt-user') || 'guest') + '@' +
      (rootEl.getAttribute('data-prompt-host') || 'portfolio') + (this.theme.promptSuffix || ':~$');
    this.welcome = rootEl.getAttribute('data-welcome') || 'Type "help" to get started.';
    this.animate = rootEl.getAttribute('data-animate') === 'true';
    this.history = [];
    this.historyIndex = 0;
    this.cache = {};
    this.busy = false;

    this.screen = rootEl.querySelector('[data-terminal-screen]');
    this.output = rootEl.querySelector('[data-terminal-output]');
    this.inputRow = rootEl.querySelector('[data-terminal-input-row]');
    this.field = rootEl.querySelector('[data-terminal-field]');
    this.input = rootEl.querySelector('[data-terminal-input]');
    this.mirrorBefore = rootEl.querySelector('[data-mirror-before]');
    this.mirrorCursor = rootEl.querySelector('[data-mirror-cursor]');
    this.mirrorAfter = rootEl.querySelector('[data-mirror-after]');
    this.announcer = rootEl.querySelector('[data-terminal-announcer]');
    rootEl.querySelectorAll('[data-terminal-prompt]').forEach(function (el) { el.textContent = this.promptText; }, this);

    this.bind();
    this.syncMirror();
    this.start();
  }

  Terminal.prototype.reducedMotion = function () {
    var prefers = typeof window.matchMedia === 'function' && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    return prefers || document.body.getAttribute('data-motion') === 'none';
  };

  Terminal.prototype.bind = function () {
    var self = this;
    this.input.addEventListener('keydown', function (e) { self.onKey(e); });
    ['input', 'select', 'click', 'keyup'].forEach(function (evt) {
      self.input.addEventListener(evt, function () { self.syncMirror(); });
    });
    this.input.addEventListener('focus', function () { self.field.classList.add('is-focused'); self.syncMirror(); });
    this.input.addEventListener('blur', function () { self.field.classList.remove('is-focused'); });
    this.screen.addEventListener('click', function (e) {
      var selection = window.getSelection && window.getSelection();
      if (e.target.closest('a') || (selection && String(selection).length)) { return; }
      self.input.focus({ preventScroll: true });
    });
    this.root.querySelectorAll('[data-terminal-command]').forEach(function (chip) {
      chip.addEventListener('click', function () {
        var cmd = chip.getAttribute('data-terminal-command');
        if (has(cmd)) { self.run(cmd); self.input.focus({ preventScroll: true }); }
      });
    });
  };

  Terminal.prototype.start = function () {
    var self = this;
    if (!this.animate || this.reducedMotion()) {
      this.print([line(seg(this.welcome, 'dim'))]);
      return;
    }
    var el = this.appendLine([seg('', 'dim')]);
    var span = el.firstChild;
    var text = this.welcome, i = 0;
    this.busy = true;
    (function tick() {
      i = Math.min(text.length, i + 2);
      span.textContent = text.slice(0, i);
      if (i < text.length) {
        self.typing = window.setTimeout(tick, 22);
      } else {
        self.busy = false;
        self.scroll();
      }
    })();
    this.input.addEventListener('keydown', function finishTyping() {
      if (self.busy) { window.clearTimeout(self.typing); span.textContent = text; self.busy = false; }
      self.input.removeEventListener('keydown', finishTyping);
    });
  };

  Terminal.prototype.onKey = function (e) {
    if (e.key === 'Enter') {
      e.preventDefault();
      var value = this.input.value;
      this.input.value = '';
      this.syncMirror();
      this.run(value);
    } else if (e.key === 'ArrowUp') {
      if (!this.history.length) { return; }
      e.preventDefault();
      this.historyIndex = Math.max(0, this.historyIndex - 1);
      this.setInput(this.history[this.historyIndex]);
    } else if (e.key === 'ArrowDown') {
      if (!this.history.length) { return; }
      e.preventDefault();
      this.historyIndex = Math.min(this.history.length, this.historyIndex + 1);
      this.setInput(this.history[this.historyIndex] || '');
    } else if (e.key === 'Tab' && !e.shiftKey) {
      // Only capture Tab while completing a word, so keyboard users can still tab out.
      var current = this.input.value;
      if (!current.trim()) { return; }
      e.preventDefault();
      var matches = complete(current);
      if (matches.length === 1) {
        this.setInput(matches[0]);
      } else if (matches.length > 1) {
        this.echo(current);
        this.print([line(seg(matches.join('   '), 'dim'))]);
      }
    } else if (e.key === 'l' && e.ctrlKey) {
      e.preventDefault();
      this.clear();
    } else if (e.key === 'c' && e.ctrlKey && !String(window.getSelection && window.getSelection())) {
      e.preventDefault();
      this.echo(this.input.value + '^C');
      this.setInput('');
    } else if (e.key === 'Escape') {
      this.setInput('');
    }
  };

  Terminal.prototype.setInput = function (value) {
    this.input.value = value;
    var end = value.length;
    try { this.input.setSelectionRange(end, end); } catch (ignored) { /* not focusable yet */ }
    this.syncMirror();
  };

  Terminal.prototype.syncMirror = function () {
    var v = this.input.value;
    var pos = typeof this.input.selectionStart === 'number' ? this.input.selectionStart : v.length;
    this.mirrorBefore.textContent = v.slice(0, pos);
    this.mirrorCursor.textContent = v.charAt(pos) || ' ';
    this.mirrorAfter.textContent = v.slice(pos + 1);
  };

  Terminal.prototype.run = function (raw) {
    var self = this;
    this.echo(raw);
    var trimmed = String(raw).trim();
    if (trimmed) {
      if (this.history[this.history.length - 1] !== trimmed) { this.history.push(trimmed.slice(0, MAX_INPUT)); }
      if (this.history.length > MAX_HISTORY) { this.history.shift(); }
    }
    this.historyIndex = this.history.length;

    var parsed = parse(raw);
    if (parsed.empty) { return; }
    if (!parsed.ok) {
      var lines = [line(seg(parsed.error, 'error'))];
      if (parsed.suggestion) { lines.push(line(seg('Did you mean ', 'dim'), seg(parsed.suggestion, 'key'), seg('? Type "help" for the full list.', 'dim'))); }
      else if (parsed.unknown) { lines.push(line(seg('Type "help" to list the available commands.', 'dim'))); }
      this.print(lines, true);
      return;
    }
    if (parsed.command === 'clear') { this.clear(); return; }
    var endpoint = COMMANDS[parsed.command].endpoint;
    if (endpoint === null) {
      this.print(render(parsed.command, null, this.theme, parsed.args), true);
      return;
    }
    this.fetchJson(endpoint).then(function (data) {
      self.print(render(parsed.command, data, self.theme, parsed.args), true);
    }).catch(function () {
      self.print([line(seg('That information could not be loaded right now. Please try again in a moment.', 'error'))], true);
    });
  };

  Terminal.prototype.fetchJson = function (endpoint) {
    if (!Object.prototype.hasOwnProperty.call(this.cache, endpoint)) {
      var url = this.apiBase + endpoint; // endpoint comes only from the COMMANDS table
      this.cache[endpoint] = window.fetch(url, {
        method: 'GET', credentials: 'same-origin', headers: { Accept: 'application/json' }
      }).then(function (res) {
        if (!res.ok) { throw new Error('HTTP ' + res.status); }
        return res.json();
      });
      var cache = this.cache;
      this.cache[endpoint].catch(function () { delete cache[endpoint]; });
    }
    return this.cache[endpoint];
  };

  Terminal.prototype.echo = function (text) {
    var row = document.createElement('div');
    row.className = 'terminal__line terminal__line--echo';
    var p = document.createElement('span');
    p.className = 'terminal__prompt';
    p.textContent = this.promptText;
    var t = document.createElement('span');
    t.textContent = String(text).slice(0, 200);
    row.appendChild(p);
    row.appendChild(t);
    this.output.appendChild(row);
    this.scroll();
  };

  Terminal.prototype.appendLine = function (segments) {
    var row = document.createElement('div');
    row.className = 'terminal__line';
    segments.forEach(function (s) {
      var el;
      if (s.href) {
        el = document.createElement('a');
        el.href = s.href;
        if (/^https?:/i.test(s.href)) { el.target = '_blank'; el.rel = 'noopener noreferrer'; }
      } else {
        el = document.createElement('span');
      }
      if (s.cls && s.cls !== 'link') { el.className = 't-' + s.cls; }
      el.textContent = s.text;
      row.appendChild(el);
    });
    this.output.appendChild(row);
    return row;
  };

  Terminal.prototype.print = function (lines, announce) {
    var self = this;
    lines.forEach(function (l) { self.appendLine(l); });
    if (announce && this.announcer) {
      // Screen readers get a plain-text summary of the newest output.
      this.announcer.textContent = lines.map(function (l) {
        return l.map(function (s) { return s.text; }).join('');
      }).join('\n').slice(0, 600);
    }
    this.scroll();
  };

  Terminal.prototype.clear = function () {
    this.output.textContent = '';
    if (this.announcer) { this.announcer.textContent = 'Screen cleared.'; }
  };

  Terminal.prototype.scroll = function () {
    this.screen.scrollTop = this.screen.scrollHeight;
  };

  function mount(selector, options) {
    if (typeof document === 'undefined') { return null; }
    var el = typeof selector === 'string' ? document.querySelector(selector) : selector;
    if (!el || el.getAttribute('data-terminal-ready') === 'true') { return null; }
    el.setAttribute('data-terminal-ready', 'true');
    return new Terminal(el, options);
  }

  return {
    COMMANDS: COMMANDS,
    COMMAND_NAMES: COMMAND_NAMES,
    MAX_INPUT: MAX_INPUT,
    parse: parse,
    complete: complete,
    suggest: suggest,
    render: render,
    safeHref: safeHref,
    defaultTheme: defaultTheme,
    mount: mount
  };
});
