'use strict';
const assert = require('node:assert/strict');
const prepare = require('../app/src/main/assets/compiler/build-cache.js');
const files = { 'main.cpp': '#include "n.h"\nint main(){return N;}', 'n.h': '#define N 0' };
const bytes = new Uint8Array([0, 97, 115, 109]);
const build = (source, stdin = '') => prepare({ files: source, stdin, linked: bytes });

assert.equal(build(files).request.linked, undefined);
assert.equal(build(files).capture({ type: 'output' }), false);
assert.equal(build(files).capture({ type: 'linked', bytes }), true);
const repeat = build({ ...files }, 'different input');
assert.equal(repeat.request.linked, bytes);
assert.equal(repeat.request.stdin, 'different input');
for (const change of [
  { ...files, 'n.h': '#define N 1' },
  { ...files, 'main.cpp': 'int main(){return 1;}' },
  { 'other.cpp': files['main.cpp'], 'n.h': files['n.h'] },
  { 'main.cpp': files['main.cpp'] },
  { 'n.h': files['n.h'], 'main.cpp': files['main.cpp'] }
]) {
  build(files).capture({ type: 'linked', bytes });
  assert.equal(build(change).request.linked, undefined);
  assert.equal(build(files).request.linked, undefined);
}
for (const token of ['__DATE__', '__TIME__', '__TIMESTAMP__', 'a ## b']) {
  const timeDependent = { 'main.c': token };
  build(timeDependent).capture({ type: 'linked', bytes });
  assert.equal(build(timeDependent).request.linked, undefined);
}
build(files).capture({ type: 'linked', bytes: new Uint8Array(4194305) });
assert.equal(build(files).request.linked, undefined);
console.log('PASS: input changes reuse linked code, source changes invalidate it and size is bounded');
