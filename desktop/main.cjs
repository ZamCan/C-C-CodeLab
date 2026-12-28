const { app, BrowserWindow, protocol, session, net, dialog } = require('electron');
const path = require('node:path');
const fs = require('node:fs/promises');
const { pathToFileURL } = require('node:url');
const { name, productName } = require('./package.json');
app.setName(productName);
if (!app.commandLine.hasSwitch('user-data-dir')) {
  app.setPath('userData', path.join(app.getPath('appData'), name));
}
app.setAppUserModelId('com.zamcan.' + name);
protocol.registerSchemesAsPrivileged([
  {
    scheme: 'studio',
    privileges: { standard: true, secure: true, supportFetchAPI: true, stream: true },
  },
]);
let win;
app.whenReady().then(() => {
  const root = path.resolve(__dirname, 'ui');
  protocol.handle('studio', async (req) => {
    const u = new URL(req.url);
    if (u.host !== 'local' || req.method !== 'GET') return new Response(null, { status: 403 });
    const parts = u.pathname.slice(1).split('/');
    if (!parts.every((p) => /^[A-Za-z0-9_.-]+$/.test(p) && p !== '.' && p !== '..'))
      return new Response(null, { status: 403 });
    try {
      // Validate resolved paths, not only URL components: a symlink or junction
      // in packaged assets must not allow this privileged protocol to read elsewhere.
      const realRoot = await fs.realpath(root);
      const candidate = await fs.realpath(path.join(realRoot, ...parts));
      const relative = path.relative(realRoot, candidate);
      // Native path.relative performs case-insensitive comparison on Windows.
      if (!relative || relative === '..' || relative.startsWith('..' + path.sep) || path.isAbsolute(relative))
        return new Response(null, { status: 403 });
      if (!(await fs.stat(candidate)).isFile()) return new Response(null, { status: 404 });
      let r = await net.fetch(pathToFileURL(candidate).href);
      const headers = new Headers(r.headers);
      if (/\.(mjs|js)$/.test(u.pathname)) headers.set('Content-Type', 'text/javascript');
      if (u.pathname.endsWith('.wasm')) headers.set('Content-Type', 'application/wasm');
      return new Response(r.body, { status: r.status, headers });
    } catch {
      return new Response(null, { status: 404 });
    }
  });
  const ses = session.defaultSession;
  ses.setPermissionRequestHandler((wc, req, cb) => cb(false));
  ses.setPermissionCheckHandler(() => false);
  ses.webRequest.onBeforeRequest(
    { urls: ['http://*/*', 'https://*/*', 'ws://*/*', 'wss://*/*'] },
    (d, cb) => cb({ cancel: true }),
  );
  win = new BrowserWindow({
    width: 1330,
    height: 870,
    minWidth: 890,
    minHeight: 640,
    title: productName,
    icon: path.join(root, 'icon.png'),
    autoHideMenuBar: true,
    webPreferences: {
      sandbox: true,
      contextIsolation: true,
      nodeIntegration: false,
      webviewTag: false,
      spellcheck: false,
    },
  });
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (event) => event.preventDefault());
  win.webContents.on('will-prevent-unload', (e) => {
    if (
      dialog.showMessageBoxSync(win, {
        type: 'question',
        message: 'Close and discard unsaved changes?',
        buttons: ['Keep working', 'Discard'],
        defaultId: 0,
        cancelId: 0,
      }) === 1
    )
      e.preventDefault();
  });
  ses.on('will-download', (event, item) => {
    if (!item.getURL().startsWith('blob:studio://local/')) {
      event.preventDefault();
      return;
    }
    item.setSaveDialogOptions({
      title: 'Save a new copy',
      defaultPath: path.join(app.getPath('downloads'), path.basename(item.getFilename())),
      properties: ['showOverwriteConfirmation'],
    });
    item.once('done', (_, state) => {
      if (state === 'interrupted')
        dialog.showErrorBox('Save failed', 'Choose another destination and try again.');
    });
  });
  win.loadURL('studio://local/index.html');
});
app.on('window-all-closed', () => app.quit());
