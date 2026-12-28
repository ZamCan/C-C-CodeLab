const { _electron: electron } = require('playwright'),
  path = require('path'),
  fs = require('fs'),
  assert = require('assert/strict');
require('./test-practice.cjs');
const { name: target, productName, version } = require('./package.json');
const windows = process.platform === 'win32';
const platform = windows ? 'windows' : 'linux';
const packaged = path.join(
  __dirname,
  'build',
  'extracted',
  productName + '-' + version + '-' + platform + '-x64',
  productName + (windows ? '.exe' : ''),
);
assert(fs.existsSync(packaged), 'Run the packaging step on this platform first.');
const catalog = JSON.parse(fs.readFileSync(
  path.join(path.dirname(packaged), 'resources/app/ui/catalog.json'), 'utf8'));
for (const lang of ['c', 'cpp']) {
  const labs = catalog.filter(entry => entry.lang === lang && entry.book);
  assert.equal(labs.length, lang === 'c' ? 15 : 16);
  assert.equal(new Set(labs.map(lab => lab.id)).size, labs.length);
  for (const {book, code, stdin} of labs) {
    assert.equal(new Set(book.options).size, 3);
    assert(book.options[book.answer] && book.feedback && book.model);
    assert(book.rows.every(row => row.length === book.headers.length));
    assert(code.includes('main(') && typeof stdin === 'string');
  }
}
const qa = path.join(__dirname, 'build', 'qa');
fs.mkdirSync(qa, { recursive: true });
process.chdir(qa);
(async () => {
  const profile = fs.mkdtempSync(path.join(require('os').tmpdir(), 'zamcan-qa-'));
  try {
    const args = ['--user-data-dir=' + profile];
    const app = await electron.launch({
      executablePath: packaged,
      args,
      env: { ...process.env, APPDATA: profile, XDG_CONFIG_HOME: profile },
      timeout: 150000,
    });
    try {
      const pg = await app.firstWindow({ timeout: 90000 });
      const errors = [];
      pg.on('pageerror', (e) => errors.push(e.message));
      pg.on('console', (msg) => {
        if (msg.text().includes('Assertion failed:')) errors.push(msg.text());
        console.log(msg.type(), msg.text().slice(0, 200));
      });
      const get = (s) => pg.locator(s);
      await pg.waitForLoadState('domcontentloaded');
      await pg.waitForTimeout(1000);
      console.log(await pg.title(), (await get('body').innerText()).slice(0, 190));
      pg.setDefaultTimeout(90000);
      const prefs = await app.evaluate(({ BrowserWindow }) => {
        const { sandbox, contextIsolation, nodeIntegration } =
          BrowserWindow.getAllWindows()[0].webContents.getLastWebPreferences();
        return { sandbox, contextIsolation, nodeIntegration };
      });
      assert.deepEqual(prefs, { sandbox: true, contextIsolation: true, nodeIntegration: false });
      // Exercise the smallest supported window and restore the standard workspace.
      await app.evaluate(({ BrowserWindow }) => BrowserWindow.getAllWindows()[0].setSize(900, 680));
      await get('#preferences').click();
      await get('#theme').selectOption('dark');
      await get('#accent').selectOption('sea');
      await get('#motion').selectOption('reduce');
      await get('#sizePref').selectOption('large');
      assert.equal(await get('#sounds').isChecked(), false);
      await get('#sounds').check();
      await pg.keyboard.press('Escape');
      await pg.reload();
      await pg.waitForSelector('#preferences');
      assert.equal(await get('body').getAttribute('data-theme'), 'dark');
      assert.equal(await get('body').getAttribute('data-motion'), 'reduce');
      assert.equal(await get('body').getAttribute('data-size'), 'large');
      assert.equal(await get('#sounds').isChecked(), true);
      assert(await get('header').evaluate(el=>el.scrollWidth<=el.clientWidth));
      await pg.screenshot({path:'compact.png'});
      await get('#preferences').click();
      await get('#defaults').click();
      await get('#theme').selectOption('light');
      await pg.keyboard.press('Escape');
      await app.evaluate(({ BrowserWindow }) => BrowserWindow.getAllWindows()[0].setSize(1290, 840));
      console.log('PASS: saved appearance, size, sound and motion settings');
      await get('#openMixed').click();
      const rows = require('../app/src/main/assets/mixed-practice.json').items;
      const prompts = new Set();
      for(let step=0; step<5; step++) {
        const prompt = await get('#mixed h2').innerText();
        assert(!prompts.has(prompt));
        prompts.add(prompt);
        const row=rows.find(item=>item[0]===prompt);
        assert(row);
        const choices=get('#mixed .option');
        const labels=await choices.allTextContents();
        assert.equal(labels.length,4);
        assert(await get('#mixed .primary').isDisabled());
        const selected=labels.indexOf(row[1][row[2]]);
        await choices.nth(selected).click();
        if(step===0){
          await pg.reload();
          await get('#openMixed').click();
          await pg.waitForSelector('#mixed .option');
          assert.deepEqual(await choices.allTextContents(),labels);
          assert.equal(await choices.nth(selected).getAttribute('aria-pressed'),'true');
        }
        await get('#mixed .primary').click();
        assert((await get('#mixed .correct').innerText()).includes(row[3]));
        if(step===1){
          await get('#mixed form button').click();
          await get('#openMixed').click();
          assert.equal(await get('#mixed h2').innerText(),prompt);
          assert.equal(await get('#mixed .primary').innerText(),'Next');
          assert(await choices.nth(selected).isDisabled());
        }
        await get('#mixed .primary').click();
      }
      assert.equal(await get('#mixed h2').innerText(),'5 of 5 correct');
      await get('#mixed .primary').click();
      assert(!prompts.has(await get('#mixed h2').innerText()));
      await pg.keyboard.press('Escape');
      console.log('PASS: mixed practice, saved selection, scoring and fresh round');
      await pg.waitForSelector('#list button');
      await get('#next').click();
      assert.equal(await get('#quiz table tr').count(), 2);
      await pg.screenshot({path:'course.png'});
      await get('#next').click();
      assert(await get('#next').isDisabled());
      const answer = pg.getByRole('button',{name:'0',exact:true});
      await answer.click(); await answer.click();
      assert(await get('#next').isDisabled());
      await get('#quiz button').filter({hasText:/^42$/}).click();
      await get('#next').click();
      assert((await get('#quiz [role=status]').innerText()).includes('Try again'));
      await pg.reload();
      await pg.waitForSelector('#quiz button');
      assert(await get('#next').isDisabled());
      assert.equal(await get('#quiz button[aria-pressed=true]').innerText(),'42');
      await answer.click();
      await get('#next').click();
      await get('#next').click();
      const originalOrder=await get('#quiz button').allTextContents();
      await pg.reload();
      await pg.waitForSelector('#quiz button');
      assert.deepEqual(await get('#quiz button').allTextContents(),originalOrder);
      assert.equal(await get('#quiz button').count(),4);
      await get('#quiz button').filter({hasText:'Successful termination'}).click();
      await get('#next').click();await get('#next').click();
      assert((await get('#quiz .score').innerText()).includes('67%'));
      assert.equal(await get('#count').innerText(),'1/10');
      await get('#next').click();
      assert.equal(await get('#title').innerText(),'Values & types');
      console.log('PASS: retry, resume, measured accuracy and lesson continuity');

      await pg.waitForSelector('#list button', { timeout: 12000 });
      for (const [lang, src, expected] of [
        [
          'c',
          '#include <stdio.h>\nint main(){int n;scanf("%d",&n);printf("%d",n*2);return 0;}',
          '42',
        ],
        ['cpp', '#include <iostream>\nint main(){int n;std::cin>>n;std::cout<<"Desktop C++ "<<n;}', 'Desktop C++ 21'],
        ['c', 'int main(){ return missing_symbol; }', 'missing_symbol'],
      ]) {
        await get('#' + lang).click();
        await get('#code').fill(src);
        await get('#stdin').fill('21\n');
        await get('#run').click();
        await pg.waitForFunction(
          () => !document.querySelector('#run').classList.contains('busy'),
          null,
          { timeout: 130000 },
        );
        const output = await get('#out').innerText();
        console.log(lang, await get('#phase').innerText(), output.slice(0, 250));
        assert(output.includes(expected));
        if (expected !== 'missing_symbol') assert.equal(await get('#phase').innerText(), 'Exit 0');
        if (lang === 'cpp') {
          await get('#stdin').fill('37\n');
          await get('#run').click();
          await pg.waitForFunction(() => !document.querySelector('#run').classList.contains('busy'));
          assert.equal(await get('#phase').innerText(), 'Exit 0');
          assert.equal((await get('#out').innerText()).trim(), 'Desktop C++ 37');
          assert.equal(await get('#phase').getAttribute('data-reused'), 'true');
        }
      }
      await pg.reload();
      await pg.waitForSelector('#list button');
      assert((await get('#code').inputValue()).includes('missing_symbol'));
      console.log('Draft persisted');
      await get('#run').click();
      await get('#run').click();
      assert.equal(await get('#phase').innerText(), 'Stopped');

      const input = path.resolve('source.cpp'),
        output = path.resolve('saved-copy.cpp');
      const original = 'int main(){return 0;}';
      fs.writeFileSync(input, original);
      fs.rmSync(output, { force: true });
      await get('#file').setInputFiles(input);
      await pg.waitForFunction((src) => document.getElementById('code').value === src, original);
      await get('#code').fill(original + ' // edited');
      await app.evaluate(
        ({ session }, output) =>
          session.defaultSession.once('will-download', (_, item) => item.setSavePath(output)),
        output,
      );
      await get('#save').click();
      for (let i = 0; i < 200 && !fs.existsSync(output); i++) await pg.waitForTimeout(100);
      assert.equal(fs.readFileSync(output, 'utf8'), original + ' // edited');
      assert.equal(fs.readFileSync(input, 'utf8'), original);
      console.log('Opened and edited a local file, saved a copy, verified original');

      for (const track of ['cpp', 'c']) {
        await get('#' + track).click();
        await get('#list button').filter({hasText:'Problem definition and analysis'}).click();
        assert.equal(await get('#stdin').inputValue(), '6\n');
        assert.equal(await get('#quiz table tr').count(), 4);
        assert(await get('#reading').evaluate(pane => pane.scrollWidth <= pane.clientWidth));
        const choices = get('#quiz button');
        const order = await choices.allTextContents();
        assert.equal(new Set(order).size, 3);
        await choices.filter({hasText:'Display shillings'}).click();
        assert.match(await get('#quiz [role=status]').innerText(), /^Try again/);
        await pg.reload();
        await pg.waitForSelector('#quiz button');
        assert.deepEqual(await choices.allTextContents(), order);
        await choices.filter({hasText:'Reject a negative'}).click();
        assert.match(await get('#quiz [role=status]').innerText(), /^Correct/);
        assert.equal(await get('#count').innerText(), track === 'c' ? '1/10' : '0/10');
        assert(await get('#quiz details p').isHidden());
        await get('#quiz summary').click();
        assert(await get('#quiz details p').isVisible());
        await get('#run').click();
        await pg.waitForFunction(() => !document.querySelector('#run').classList.contains('busy'),
          null, {timeout:130000});
        assert.match(await get('#out').innerText(), /Printing cost: 500 shillings/);
        if (track === 'c') {
          await get('#quiz table').evaluate(table => table.scrollIntoView({block:'start'}));
          await pg.screenshot({path:'book.png'});
        }
      }
      console.log('PASS: book lab retries, saved order, marking guide, C and C++ with sample input');

      assert.deepEqual(errors, []);
      console.log('PASS:', process.platform, target, 'no page errors or failed assertions');
    } finally {
      await app.close({ timeout: 15000 });
    }
  } finally {
    fs.rmSync(profile, { recursive: true, force: true, maxRetries: 5, retryDelay: 300 });
  }
})().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
