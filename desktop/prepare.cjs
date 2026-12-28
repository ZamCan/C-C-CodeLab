const fs = require('fs'),
  path = require('path'),
  cp = require('child_process'),
  sharp = require('sharp');
process.chdir(__dirname);
const read = (x) => fs.readFileSync(x, 'utf8'),
  write = (x, s) => fs.writeFileSync(x, s),
  copy = (x, y) => fs.cpSync(x, y, { recursive: true, dereference: true });
const make = (x) => fs.mkdirSync(x, { recursive: true });
const data = (x, d) => write(x, JSON.stringify(d));
async function prepare() {
  const { name, productName, version } = require('./package.json');
  const dir = 'build/app',
    ui = dir + '/ui',
    base = '../app/src/main/';
  fs.rmSync(dir, { recursive: true, force: true });
  make(ui);
  data(dir + '/package.json', { name, productName, version, main: 'main.cjs', private: true });
  copy('main.cjs', dir + '/main.cjs');
  copy('base.css', ui + '/base.css');
  copy('ui', ui);
  const icon = read(base + 'res/drawable/ic_codelab_brand.xml');
  let svg =
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="256" height="256">' + '';
  for (const [part] of icon.matchAll(/<path\b[^>]+>/gs)) {
    const a = Object.fromEntries(
      [...part.matchAll(/android:(\w+)="([^"]+)"/g)].map(([, k, v]) => [k, v]),
    );
    svg +=
      '<path d="' +
      a.pathData +
      '" fill="' +
      (a.fillColor || 'none') +
      '" stroke="' +
      (a.strokeColor || 'none') +
      '" stroke-width="' +
      (a.strokeWidth || 0) +
      '" stroke-linecap="round" stroke-linejoin="round"/>';
  }
  await sharp(Buffer.from(svg + '</svg>'))
    .png()
    .toFile(ui + '/icon.png');

  const assets = base + 'assets/',
    src = base + 'java/com/zamcan/codelab/';
  make('build/classes');
  cp.execFileSync('javac', [
    '-encoding',
    'UTF-8',
    '-d',
    'build/classes',
    src + 'Lesson.java',
    src + 'Curriculum.java',
    src + 'AcademicBook.java',
    'Export.java',
  ]);
  cp.execFileSync('java', [
    '-cp', 'build/classes', 'com.zamcan.codelab.Export', ui + '/lessons.json', 'build/book.json',
  ]);
  const units = JSON.parse(read('build/book.json'));
  const labs = JSON.parse(read(assets + 'projects/tests.json'));
  const extra = [];
  for (const lang of ['c', 'cpp']) {
    const directory = assets + 'curriculum/' + lang + '/';
    for (const file of fs
      .readdirSync(directory)
      .sort()
      .filter((f) => f.endsWith('.' + lang))) {
      const stem = file.split('.')[0],
        stdin = directory + stem + '.stdin';
      const code = read(directory + file).replaceAll('\r', '');
      extra.push({
        lang,
        group: 'Examples',
        title: stem
          .slice(3)
          .replaceAll('-', ' ')
          .replace(/^./, (s) => s.toUpperCase()),
        code: code.split('/* expect:')[0].trimEnd() + '\n',
        notes:
          'Run the program, change one value and compare your results.\n\nExpected output\n' +
          code.split('/* expect:')[1].split('*/')[0].trim(),
        stdin: fs.existsSync(stdin) ? read(stdin) : '',
      });
    }
    for (const { asset, ...unit } of units.filter((u) => u.lang === lang)) {
      extra.push({
        ...unit,
        group: 'Book labs',
        code: read(assets + asset).replaceAll('\r', ''),
      });
    }
    for (const lab of labs) {
      const p = assets + 'projects/' + lab.id;
      extra.push({
        lang,
        group: 'Project labs',
        title: lab.title,
        code: read(p + '-starter.' + lang),
        notes: read(p + '.txt'),
        solution: read(p + '.' + lang),
        stdin: lab.stdin,
      });
    }
  }
  data(ui + '/catalog.json', extra);
  copy(assets + 'mixed-practice.json', ui + '/mixed-practice.json');
  const c = ui + '/compiler';
  copy(assets + 'compiler', c);
  let worker = read(c + '/worker.js');
  if (!worker.includes('fetch(name,') || !worker.includes('await response.arrayBuffer()'))
    throw Error('Review changed compiler');
  worker = worker
    .replace('fetch(name,', "fetch(hashes[name]?name+'.gz':name,")
    .replace(
      'await response.arrayBuffer()',
      "hashes[name]?await new Response(response.body.pipeThrough(new DecompressionStream('gzip'))).arrayBuffer():await response.arrayBuffer()",
    );
  write(c + '/worker.js', worker);
}
prepare().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
