const { _electron: electron } = require('playwright'),
  path = require('path'),
  fs = require('fs'),
  assert = require('assert/strict');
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

      await pg.waitForSelector('#list button', { timeout: 12000 });
      for (const [lang, src, expected] of [
        [
          'c',
          '#include <stdio.h>\nint main(){int n;scanf("%d",&n);printf("%d",n*2);return 0;}',
          '42',
        ],
        ['cpp', '#include <iostream>\nint main(){std::cout<<"Desktop C++";}', 'Desktop C++'],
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
