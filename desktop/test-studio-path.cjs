// Exercise the actual privileged protocol handler without launching Electron.
const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const os = require('node:os');
const vm = require('node:vm');
const {fileURLToPath} = require('node:url');
const {createRequire} = require('node:module');
(async () => {
  const temp = await fs.mkdtemp(path.join(os.tmpdir(), 'studio-path-test-'));
  try {
    const root = path.join(temp, 'real-ui');
    const extra = path.join(temp, 'real-ui-sibling');
    const inner = path.join(root, 'assets');
    await fs.mkdir(inner, {recursive:true});
    await fs.mkdir(extra);
    await fs.writeFile(path.join(inner, 'inside.js'), 'fixture');
    await fs.writeFile(path.join(extra, 'outside.js'), 'outside synthetic fixture');
    const type = process.platform === 'win32' ? 'junction' : 'dir';
    await fs.symlink(root, path.join(temp, 'ui'), type);
    await fs.symlink(inner, path.join(root, 'inside-link'), type);
    await fs.symlink(extra, path.join(root, 'outside-link'), type);
    let registered, pending;
    const fetched=[];
    const noop=()=>{};
    const electron={
      app:{setName:noop, commandLine:{hasSwitch:()=>true}, setAppUserModelId:noop,
        whenReady:()=>({then(fn){pending=fn();}}), on:noop},
      BrowserWindow:class {webContents={setWindowOpenHandler:noop,on:noop}; loadURL(){}},
      protocol:{registerSchemesAsPrivileged:noop,handle(s,fn){assert.equal(s,'studio');registered=fn;}},
      session:{defaultSession:{setPermissionRequestHandler:noop,setPermissionCheckHandler:noop,
        webRequest:{onBeforeRequest:noop},on:noop}},
      net:{async fetch(url){const filename=fileURLToPath(url);fetched.push(filename);return new Response(await fs.readFile(filename));}},
      dialog:{}
    };
    const src=path.join(__dirname,'main.cjs'),realRequire=createRequire(src);
    vm.runInNewContext(await fs.readFile(src,'utf8'),{
      require(id){if(id==='electron')return electron;if(id==='./package.json')return {name:'test',productName:'Test'};return realRequire(id);},
      __dirname:temp, URL, Response, Headers
    },{filename:src});
    await pending;
    assert.equal(typeof registered, 'function');
    const req=(url,method='GET')=>registered({url,method});
    const ordinary=await req('studio://local/assets/inside.js');
    assert.equal(ordinary.status,200);assert.equal(await ordinary.text(),'fixture');
    const linked=await req('studio://local/inside-link/inside.js');
    assert.equal(linked.status,200);assert.equal(await linked.text(),'fixture');
    assert.equal((await req('studio://local/outside-link/outside.js')).status,403);
    assert.equal((await req('studio://local/assets')).status,404);
    assert.equal((await req('studio://local/no-file.js')).status,404);
    assert.equal((await req('studio://local/%2e%2e%2foutside.js')).status,403);
    assert.equal((await req('studio://other/assets/inside.js')).status,403);
    assert.equal((await req('studio://local/assets/inside.js','POST')).status,403);
    assert.equal(fetched.length,2);
    console.log('PASS actual studio handler: canonical root, internal junction, sibling escape, file-only, missing, URL and method guards');
  } finally {
    const absolute=path.resolve(temp),relative=path.relative(path.resolve(os.tmpdir()),absolute);
    assert(/^studio-path-test-[^\\/]+$/.test(relative));
    await fs.rm(absolute,{recursive:true,force:true});
  }
})().catch(err=>{console.error(err);process.exitCode=1;});
