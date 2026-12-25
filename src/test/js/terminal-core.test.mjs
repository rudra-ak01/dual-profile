// Frontend tests for the allowlisted terminal. Run with: node --test src/test/js
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const T = require('../../main/resources/static/js/terminal-core.js');

const text = (lines) => lines.map((l) => l.map((s) => s.text).join('')).join('\n');
const links = (lines) => lines.flat().filter((s) => s.href).map((s) => s.href);

test('the allowlist is exactly the specified commands and is frozen', () => {
  assert.deepEqual([...T.COMMAND_NAMES].sort(), ['about', 'clear', 'contact', 'education', 'experience', 'github',
    'help', 'linkedin', 'projects', 'skills', 'whoami'].sort());
  assert.ok(Object.isFrozen(T.COMMANDS));
  assert.ok(Object.isFrozen(T.COMMANDS.help));
  assert.throws(() => { 'use strict'; T.COMMANDS.rm = { endpoint: '/x' }; });
});

test('valid commands parse case-insensitively with surrounding whitespace', () => {
  assert.deepEqual(T.parse('  WhoAmI  '), { ok: true, command: 'whoami', args: [] });
  assert.deepEqual(T.parse('help projects'), { ok: true, command: 'help', args: ['projects'] });
  assert.deepEqual(T.parse(''), { ok: true, empty: true });
});

test('shell-like and unknown input is never accepted', () => {
  for (const input of ['ls', 'rm -rf /', 'cat /etc/passwd', 'whoami; ls', '$(whoami)', '`id`', 'SELECT * FROM users',
    '<script>alert(1)</script>', 'eval', 'constructor', '__proto__', 'hasOwnProperty', 'toString']) {
    const r = T.parse(input);
    assert.equal(r.ok, false, input);
  }
});

test('arguments are refused for commands that take none', () => {
  const r = T.parse('projects --all');
  assert.equal(r.ok, false);
  assert.match(r.error, /does not take arguments/);
});

test('overlong input is rejected', () => {
  assert.equal(T.parse('a'.repeat(T.MAX_INPUT + 1)).ok, false);
  assert.equal(T.parse(42).ok, false);
});

test('typos get a suggestion', () => {
  assert.equal(T.parse('projcts').suggestion, 'projects');
  assert.equal(T.parse('skils').suggestion, 'skills');
  assert.equal(T.suggest('zzzzzzzz'), null);
});

test('tab completion returns allowlisted matches only', () => {
  assert.deepEqual(T.complete('pro'), ['projects']);
  assert.deepEqual(T.complete('e').sort(), ['education', 'experience']);
  assert.deepEqual(T.complete('x'), []);
  assert.deepEqual(T.complete('help p'), []);
});

test('safeHref allows only http(s), same-site paths and plain mailto', () => {
  assert.equal(T.safeHref('https://github.com/someone'), 'https://github.com/someone');
  assert.equal(T.safeHref('/work/order-service'), '/work/order-service');
  assert.equal(T.safeHref('mailto:person@example.org'), 'mailto:person@example.org');
  for (const bad of ['javascript:alert(1)', 'JAVASCRIPT:alert(1)', 'data:text/html,<b>', '//evil.example',
    'mailto:a@b.c?subject=x', 'https://x.example/"onmouseover="x', 'vbscript:x', null, 5]) {
    assert.equal(T.safeHref(bad), null, String(bad));
  }
});

test('renderers show honest empty states instead of invented content', () => {
  assert.match(text(T.render('projects', [])), /No projects have been published yet/);
  assert.match(text(T.render('experience', [])), /No experience records/);
  assert.match(text(T.render('skills', [])), /No technical profile/);
  assert.match(text(T.render('education', [])), /No education records/);
  assert.match(text(T.render('github', [])), /No GitHub profile/);
  assert.match(text(T.render('contact', { profiles: [], formEnabled: false })), /not been published/);
});

test('renderers keep API text as plain text and drop unsafe links', () => {
  const out = T.render('projects', [{
    title: '<img src=x onerror=alert(1)>', summary: 'Summary', technologies: ['Java'], path: 'javascript:alert(1)'
  }]);
  assert.match(text(out), /<img src=x onerror=alert\(1\)>/); // shown literally, rendered via textContent
  assert.deepEqual(links(out), []);

  const profiles = T.render('github', [{ platform: 'github', url: 'https://github.com/example' }]);
  assert.deepEqual(links(profiles), ['https://github.com/example']);
});

test('help lists every command', () => {
  const out = text(T.render('help', null, T.defaultTheme, []));
  for (const name of T.COMMAND_NAMES) { assert.ok(out.includes(name), name); }
});

test('whoami renders the summary fields', () => {
  const out = text(T.render('whoami', { name: 'Rudra Prasad Acharya', role: 'Role', introduction: 'Intro' }));
  assert.match(out, /Rudra Prasad Acharya/);
  assert.match(out, /Intro/);
});

test('every command except help and clear maps to a fixed public API suffix', () => {
  for (const name of T.COMMAND_NAMES) {
    const endpoint = T.COMMANDS[name].endpoint;
    if (name === 'help' || name === 'clear') { assert.equal(endpoint, null); continue; }
    assert.match(endpoint, /^(\/[a-z]+)?$/, name);
  }
});
