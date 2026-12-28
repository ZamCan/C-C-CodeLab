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
    if (l === curr) b.setAttribute('aria-current', 'page');
    b.append(l.title);
    b.onclick = () => choose(l);
  }
  $('prog').value = complete;
  $('prog').max = track().filter((l) => l.question).length;
  $('count').textContent = complete + '/' + $('prog').max;
  list.scrollTop = offset;
  list.querySelector('.chosen')?.scrollIntoView({ block: 'nearest' });
}
function lessonView(l) {
  const root = $('quiz'),
    g = guides[l.title];
  const lessonKey = 'learn-v2:' + l.key;
  const data = (state[lessonKey] ??= { stage: 0, attempts: 0, correct: 0, ms: 0 });
  let stage = data.stage,
    started = performance.now();
  function recordTime() {
    const now = performance.now();
    if (started !== null && stage < 4) data.ms += now - started;
    started = document.hidden ? null : now;
  }
  function leave() {
    recordTime();
    persist();
    document.removeEventListener('visibilitychange', visibility);
    window.removeEventListener('pagehide', leave);
  }
  function visibility() {
    recordTime();
    persist();
  }
  leaveLesson = leave;
  window.addEventListener('pagehide', leave, { once: true });
  document.addEventListener('visibilitychange', visibility);
  const titles = ['Read', 'Trace', 'Predict', 'Check', 'Review'];
  const rail = $('rail');
  rail.replaceChildren();
  for (const [i, name] of titles.entries()) {
    const b = item(rail, 'button', String(i + 1));
    b.title = name;
    b.setAttribute('aria-label', name);
    b.onclick = () => render(i);
  }
  function render(n) {
    recordTime();
    stage = n;
    data.stage = n;
    data.reached = Math.max(data.reached || 0, n);
    persist();
    $('which').textContent = n + 1 + ' / 5   ·   ' + titles[n];
    for (const [i, b] of Array.from(rail.children).entries()) {
      b.disabled = i > data.reached;
      b.setAttribute('aria-current', i === n ? 'step' : 'false');
      b.classList.toggle('past', i < n);
    }
    $('notes').hidden = n !== 0;
    $('task').hidden = n !== 1;
    $('task').textContent = 'Try it\n' + l.task;
    const sequence = track(),
      index = sequence.indexOf(l),
      next = sequence[index + 1];
    const back = $('back'),
      go = $('next');
    back.disabled = n === 0 && index === 0;
    back.textContent = n === 0 ? 'Previous' : '‹ Back';
    back.onclick = () => (n ? render(n - 1) : choose(sequence[index - 1]));
    go.textContent = 'Next ›';
    go.disabled = false;
    go.onclick = () => render(n + 1);
    root.replaceChildren();
    const pane = item(root, 'div', '', 'learn-stage');
    $('goal').textContent = g[0];
    if (n === 1) {
      item(pane, 'h2', 'Trace the starter program');
      const table = item(pane, 'table', '');
      table.setAttribute('aria-label', 'Worked example');
      for (const step of g.slice(1, 3)) {
        const line = item(table, 'tr', ''),
          [label, value] = step.split('|');
        item(line, 'th', label).scope = 'row';
        item(line, 'td', value);
      }
      item(
        pane,
        'p',
        'Run the original example, then try the change below. Reset restores the starter program after confirmation.',
        'hint',
      );
    }
    if (n === 2 || n === 3) {
      const predict = n === 2;
      const question = item(pane, 'h2', predict ? g[3] : l.question);
      const options = predict ? g.slice(4, 7) : [...l.choices, ...g.slice(8, 10)];
      const answer = predict ? 0 : l.answer,
        explanation = predict ? g[7] : l.why;
      const solved = predict ? 'predicted' : 'checked';
      const selectionKey = solved + 'Selection';
      const retryKey = solved + 'Retry';
      const buttons = [];
      const orderKey = solved + 'Order';
      const order = practice.order(options.length, data[orderKey]);
      let choice = order.includes(data[selectionKey]) ? data[selectionKey] : null;
      data[orderKey] = order;
      persist();
      function displaySelection() {
        for (const [p, button] of buttons.entries())
          button.setAttribute('aria-pressed', String(order[p] === choice));
        if (predict)
          question.textContent = g[3].replace('___', choice === null ? '___' : options[choice]);
        feedback.className = data[retryKey] ? 'error' : 'hint';
        feedback.textContent = data[retryKey] ? 'Try again. ' + explanation : '';
        go.disabled = choice === null || data[retryKey] === true;
      }
      for (const i of order) {
        const b = item(pane, 'button', options[i]);
        buttons.push(b);
        b.onclick = () => {
          choice = choice === i ? null : i;
          data[selectionKey] = choice;
          data[retryKey] = false;
          displaySelection();
          persist();
        };
      }
      const feedback = item(pane, 'p', '', 'hint');
      feedback.setAttribute('role', 'status');
      function review() {
        for (const [p, b] of buttons.entries()) {
          b.disabled = true;
          b.setAttribute('aria-pressed', String(order[p] === answer));
        }
        if (predict) question.textContent = g[3].replace('___', options[answer]);
        feedback.className = 'correct';
        feedback.textContent = 'Correct. ' + explanation;
        go.disabled = false;
        go.textContent = n === 3 ? 'Finish' : 'Next ›';
        go.onclick = () => render(n + 1);
      }
      go.textContent = 'Check';
      go.disabled = true;
      go.onclick = () => {
        if (choice === null) return;
        data.attempts++;
        if (choice === answer) {
          data.correct++;
          data[solved] = true;
          if (data.predicted && data.checked) {
            state[l.key] = true;
            sidebar();
          }
          review();
        } else {
          data[retryKey] = true;
          displaySelection();
        }
        persist();
        feedback.scrollIntoView({ block: 'nearest' });
      };
      if (data[solved]) review();
      else displaySelection();
    }
    if (n === 4) {
      item(pane, 'h2', 'Lesson complete');
      item(pane, 'p', g[0] + ' ' + g[7], 'summary');
      const seconds = Math.floor(data.ms / 1000);
      item(
        pane,
        'p',
        Math.round((100 * data.correct) / data.attempts) +
          '% accuracy · ' +
          data.correct +
          ' of ' +
          data.attempts +
          ' attempts · ' +
          Math.floor(seconds / 60) +
          'm ' +
          (seconds % 60) +
          's',
        'score',
      );
      item(pane, 'p', 'Up next · ' + next.title, 'hint');
      go.textContent = 'Next ›';
      go.onclick = () => choose(next);
    }
    $('reading').scrollTop = 0;
  }
  render(stage);
}
let leaveLesson;
function bookView(l) {
  const { book } = l;
  const pane = $('quiz');
  $('goal').textContent = book.goal;
  item(pane, 'h2', 'Work through the example');
  const steps = item(pane, 'ol', '');
  for (const step of book.steps) item(steps, 'li', step);
  item(pane, 'p', book.example);
  const table = item(pane, 'table', '');
  table.setAttribute('aria-label', 'Worked example');
  const head = item(table, 'tr', '');
  for (const label of book.headers) item(head, 'th', label).scope = 'col';
  for (const row of book.rows) {
    const tr = item(table, 'tr', '');
    for (const value of row) item(tr, 'td', value);
  }
  item(pane, 'p', book.takeaway);
  item(pane, 'h2', book.quiz);
  const key = 'book-order-v1:' + l.id;
  const order = (state[key] = practice.order(book.options.length, state[key]));
  const buttons = [];
  for (const id of order) {
    const b = item(pane, 'button', book.options[id]);
    buttons.push(b);
    b.setAttribute('aria-pressed', 'false');
    b.onclick = () => {
      for (const option of buttons) option.setAttribute('aria-pressed', String(option === b));
      const correct = id === book.answer;
      feedback.className = correct ? 'correct' : 'error';
      feedback.textContent = (correct ? 'Correct. ' : 'Try again. ') + book.feedback;
      feedback.scrollIntoView({ block: 'nearest' });
    };
  }
  const feedback = item(pane, 'p', '');
  feedback.setAttribute('role', 'status');
  item(pane, 'h2', 'Exam practice');
  item(pane, 'p', book.exam);
  const guide = item(pane, 'details', '');
  item(guide, 'summary', 'Compare with the marking guide');
  item(guide, 'p', book.model);
  item(pane, 'p', book.reference, 'hint');
}

function displayReading(l) {
  leaveLesson?.();
  leaveLesson = null;
  $('notes').hidden = false;
  $('task').hidden = false;
  $('goal').hidden = !l.question && !l.book;
  $('rail').hidden = !l.question;
  $('quiz').replaceChildren();
  if (l.question) {
    lessonView(l);
    return;
  }
  if (l.book) bookView(l);
  const seq = track(),
    index = seq.indexOf(l);
  $('back').textContent = '‹ Back';
  $('next').textContent = 'Next ›';
  $('back').disabled = index === 0;
  $('next').disabled = index === seq.length - 1;
  $('back').onclick = () => choose(seq[index - 1]);
  $('next').onclick = () => choose(seq[index + 1]);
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
  stdin.value = d?.stdin ?? l.stdin ?? (guides[l.title]?.[10] || '');
  code.scrollTop = code.scrollLeft = 0;
  lines();
  $('saved').textContent = d ? 'Saved locally' : '';
  $('filename').textContent = l.file || 'main.' + lang;
  $('title').textContent = l.title;
  $('which').textContent = l.group;
  $('notes').textContent = l.notes;
  $('task').textContent = l.task ? 'Try it\n' + l.task : '';
  for (const k of ['c', 'cpp']) {
    $(k).className = k === lang ? 'chosen' : 'flat';
    $(k).setAttribute('aria-pressed', k === lang);
  }
  $('solution').hidden = !l.solution;
  displayReading(l);
  $('reading').scrollTop = 0;
  state.last = l.key;
  state[lang] = l.key;
  persist();
  sidebar();
  $('run').disabled = false;
}
let elapsedTimer;
function finish(label) {
  clearInterval(elapsedTimer);
  if (label === 'Ready') $('elapsed').textContent = '';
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
    finish('Error');
  };
  try {
    $('run').textContent = '■　Stop';
    $('run').className = 'busy';
    $('phase').textContent = 'Starting…';
    delete $('phase').dataset.reused;
    const started = performance.now();
    $('elapsed').textContent = '0 s';
    elapsedTimer = setInterval(() => {
      $('elapsed').textContent = Math.floor((performance.now() - started) / 1000) + ' s';
    }, 1000);
    const w = (worker = new Worker('compiler/worker.js'));
    const build = prepareBuild({ files: { ['main.' + lang]: code.value }, stdin: stdin.value });
    timer = setTimeout(() => fail('Build exceeded two minutes'), 120000);
    w.onerror = (e) => {
      if (w === worker) fail(e.message || 'Compiler could not load');
    };
    w.onmessage = (e) => {
      if (w !== worker) return;
      const v = e.data;
      if (build.capture(v)) return;
      if (v.type === 'phase') {
        $('phase').textContent = { compile: 'Compiling…', link: 'Linking…', run: 'Running…' }[
          v.phase
        ];
        if (v.phase === 'run') {
          $('phase').dataset.reused = String(v.reused);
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
    w.postMessage(build.request);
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
  practice.attach();
  const [lessons, extra] = await Promise.all(
    ['lessons', 'catalog'].map((f) => fetch(f + '.json').then((r) => r.json())),
  );
  catalog = [...lessons, ...extra].map((l) => ({
    ...l,
    group: l.group || 'Lessons',
    key: l.lang + '-' + (l.group || 'lesson') + '-' + (l.book ? l.id : l.title),
  }));
  catalog.push(...JSON.parse(localStorage.getItem('imports') || '[]'));
  choose(catalog.find((l) => l.key === state.last) || catalog[0]);
})().catch((e) => {
  $('title').textContent = 'Course could not load';
  $('notes').textContent = e.message;
});
