'use strict';
const $ = (id) => document.getElementById(id),
  code = $('code'),
  stdin = $('stdin'),
  out = $('out');
let catalog = [],
  lang = 'c',
  curr,
  worker,
  timer,
  dirty = false;
const state = JSON.parse(localStorage.getItem('progress-v1') || '{}');
function persist() {
  try {
    localStorage.setItem('progress-v1', JSON.stringify(state));
  } catch {
    $('saved').textContent = 'Progress could not be saved';
  }
}
function draft() {
  if (!curr) return;
  try {
    localStorage.setItem(
      'draft:' + curr.key,
      JSON.stringify({ code: code.value, stdin: stdin.value }),
    );
    $('saved').textContent = 'Saved locally';
    dirty = false;
  } catch {
    dirty = true;
    $('saved').textContent = 'Storage full · save a copy';
  }
}
function position() {
  const before = code.value.slice(0, code.selectionStart);
  $('pos').textContent =
    'Ln ' + before.split('\n').length + ', Col ' + (before.length - before.lastIndexOf('\n'));
}
function lines() {
  $('lines').textContent = code.value
    .split('\n')
    .map((_, i) => i + 1)
    .join('\n');
  $('lines').scrollTop = code.scrollTop;
  position();
}
function item(parent, tag, text, cls) {
  const el = document.createElement(tag);
  el.textContent = text;
  if (cls) el.className = cls;
  parent.append(el);
  return el;
}
const track = () => catalog.filter((l) => l.lang === lang);
function sidebar() {
  const list = $('list'),
    offset = list.scrollTop;
  list.replaceChildren();
  let title = '',
    n = 0,
    complete = 0;
  for (const l of track()) {
    if (l.group !== title) {
      title = l.group;
      item(list, 'h3', title);
      n = 0;
    }
    const b = item(list, 'button', '', l === curr ? 'chosen' : '');
    const done = !!state[l.key];
    if (done && l.question) complete++;
    item(b, 'span', done ? '✓' : String(n + 1).padStart(2, '0'));
    n++;
    b.append(l.title);
    b.onclick = () => choose(l);
  }
  $('prog').value = complete;
  $('count').textContent = complete + '/10';
  list.scrollTop = offset;
  list.querySelector('.chosen')?.scrollIntoView({ block: 'nearest' });
}
function choose(l) {
  if (!l || (dirty && !confirm('Local storage is full. Discard unsaved edits?'))) return;
  finish('Ready');
  dirty = false;
  curr = l;
  lang = l.lang;
  out.textContent = '';
  out.className = '';
  const d = JSON.parse(localStorage.getItem('draft:' + l.key) || 'null');
  code.value = d?.code ?? l.code;
  stdin.value = d?.stdin ?? l.stdin ?? '';
  code.scrollTop = code.scrollLeft = 0;
  lines();
  $('saved').textContent = d ? 'Saved locally' : '';
  $('filename').textContent = l.file || 'main.' + lang;
  $('title').textContent = l.title;
  $('which').textContent = l.group;
  $('notes').textContent = l.notes;
  $('task').textContent = l.task ? 'Try it\n' + l.task : '';
  for (const k of ['c', 'cpp']) $(k).className = k === lang ? 'chosen' : 'flat';
  $('solution').hidden = !l.solution;
  const quiz = $('quiz');
  quiz.replaceChildren();
  if (l.question) {
    item(quiz, 'h2', l.question);
    const choices = l.choices.map((s, i) => [s, i]);
    if (catalog.indexOf(l) % 2) choices.reverse();
    for (const [s, i] of choices) {
      const b = item(quiz, 'button', s);
      b.onclick = () => {
        const ok = i === l.answer;
        feedback.textContent = (ok ? 'Correct. ' : 'Try again. ') + l.why;
        if (ok) {
          state[l.key] = true;
          persist();
          sidebar();
        }
      };
    }
    const feedback = item(quiz, 'p', state[l.key] ? 'Completed · ' + l.why : '');
  }
  const all = track();
  $('back').disabled = all.indexOf(l) <= 0;
  $('next').disabled = all.indexOf(l) === all.length - 1;
  $('reading').scrollTop = 0;
  state.last = l.key;
  state[lang] = l.key;
  persist();
  sidebar();
  $('run').disabled = false;
}
function finish(label) {
  clearTimeout(timer);
  worker?.terminate();
  worker = null;
  $('phase').textContent = label;
  $('run').textContent = '▶　Run';
  $('run').className = 'primary';
}
function start() {
  if (worker) {
    finish('Stopped');
    return;
  }
  out.textContent = '';
  out.className = '';
  const fail = (s) => {
    out.className = 'error';
    out.textContent += '\n' + s;
    finish('Stopped');
  };
  try {
    $('run').textContent = '■　Stop';
    $('run').className = 'busy';
    $('phase').textContent = 'Starting…';
    const w = (worker = new Worker('compiler/worker.js'));
    timer = setTimeout(() => fail('Build exceeded two minutes'), 120000);
    w.onerror = (e) => fail(e.message || 'Compiler could not load');
    w.onmessage = (e) => {
      if (w !== worker) return;
      const v = e.data;
      if (v.type === 'phase') {
        $('phase').textContent = { compile: 'Compiling…', link: 'Linking…', run: 'Running…' }[
          v.phase
        ];
        if (v.phase === 'run') {
          clearTimeout(timer);
          timer = setTimeout(() => fail('Program exceeded three seconds.'), 3000);
        }
      }
      if (v.type === 'output') {
        if (v.stream !== 'stdout') out.className = 'error';
        out.textContent += v.text;
        out.scrollTop = out.scrollHeight;
      }
      if (v.type === 'failure') fail(v.message || 'Build failed');
      if (v.type === 'result') {
        if (v.trap) fail(v.trap);
        else finish('Exit ' + v.exitCode);
      }
    };
    w.postMessage({ files: { ['main.' + lang]: code.value }, stdin: stdin.value });
  } catch (e) {
    fail(e.message);
  }
}
code.oninput = () => {
  lines();
  draft();
};
stdin.oninput = draft;
code.onscroll = () => ($('lines').scrollTop = code.scrollTop);
code.onkeyup = code.onclick = position;
code.onkeydown = (e) => {
  if (e.key === 'Tab' && !e.shiftKey) {
    e.preventDefault();
    document.execCommand('insertText', false, '    ');
  }
};
$('run').onclick = start;
$('save').onclick = () => {
  const a = document.createElement('a');
  a.download = $('filename').textContent;
  a.href = URL.createObjectURL(new Blob([code.value], { type: 'text/plain' }));
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 60000);
};
$('open').onclick = () => $('file').click();
$('file').onchange = async (e) => {
  const f = e.target.files[0];
  if (!f) return;
  e.target.value = '';
  if (f.size > 1048576 || !/\.(c|cpp)$/i.test(f.name))
    return alert('Choose a .c or .cpp file up to 1 MiB.');
  const text = await f.text(),
    l = {
      group: 'Local copies',
      file: f.name,
      title: f.name,
      lang: f.name.split('.').pop().toLowerCase(),
      key: 'local-' + crypto.randomUUID(),
      code: text,
      notes: 'Your original file stays unchanged. Save a copy before closing.',
    };
  const local = catalog.filter((x) => x.file);
  local.push(l);
  try {
    localStorage.setItem('imports', JSON.stringify(local));
  } catch {
    return alert('Local storage is full. Save your existing work and clear unused drafts first.');
  }
  catalog.push(l);
  choose(l);
};
$('reset').onclick = () => {
  if (confirm('Restore the starting code and input for this item?')) {
    localStorage.removeItem('draft:' + curr.key);
    dirty = false;
    choose(curr);
  }
};
$('solution').onclick = () => {
  if (confirm('Replace your draft with the reference solution?')) {
    code.value = curr.solution;
    lines();
    draft();
  }
};
$('clear').onclick = () => (out.textContent = '');
$('next').onclick = () => choose(track()[track().indexOf(curr) + 1]);
$('back').onclick = () => choose(track()[track().indexOf(curr) - 1]);
for (const k of ['c', 'cpp'])
  $(k).onclick = () =>
    choose(catalog.find((l) => l.key === state[k]) || catalog.find((l) => l.lang === k));
$('collapse').onclick = $('show').onclick = () => {
  const wide = document.querySelector('main').classList.toggle('wide');
  document.querySelector('article').hidden = wide;
  $('show').hidden = !wide;
};
window.onkeydown = (e) => {
  if (e.ctrlKey && e.key === 'Enter' && curr) {
    e.preventDefault();
    start();
  }
  if (e.ctrlKey && e.key === 's') {
    e.preventDefault();
    $('save').click();
  }
};
window.onbeforeunload = (e) => {
  if (dirty) {
    e.preventDefault();
    e.returnValue = '';
  }
};
(async () => {
  const [lessons, extra] = await Promise.all(
    ['lessons', 'catalog'].map((f) => fetch(f + '.json').then((r) => r.json())),
  );
  catalog = [...lessons, ...extra].map((l) => ({
    ...l,
    group: l.group || 'Lessons',
    key: l.lang + '-' + (l.group || 'lesson') + '-' + l.title,
  }));
  catalog.push(...JSON.parse(localStorage.getItem('imports') || '[]'));
  choose(catalog.find((l) => l.key === state.last) || catalog[0]);
})().catch((e) => {
  $('title').textContent = 'Course could not load';
  $('notes').textContent = e.message;
});
