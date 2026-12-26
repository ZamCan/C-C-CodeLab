'use strict';
let port, worker, timer;
function stop() { clearTimeout(timer); if (worker) worker.terminate(); worker = null; }
function send(value) { if (port) port.postMessage(JSON.stringify(value)); }
function deadline(ms) { clearTimeout(timer); timer = setTimeout(() => { stop(); send({type:'failure', message:'Time limit exceeded'}); }, ms); }
function startWorker(request) {
  const active = worker = new Worker('worker.js');
  const build = request.checkStartup ? null : prepareBuild(request);
  deadline(120000);
  worker.onmessage = event => {
    if (worker !== active || build?.capture(event.data)) return;
    const value = event.data;
    if (value.type === 'phase' && value.phase === 'run') deadline(3000);
    send(value);
    if (value.type === 'ready' || value.type === 'result' || value.type === 'failure') stop();
  };
  worker.onerror = event => {
    if (worker !== active) return;
    stop();
    send({type:'failure', message:event.message || 'Compiler worker failed'});
  };
  worker.postMessage(build ? build.request : { checkStartup: true });
}
window.addEventListener('message', event => {
  if (port || event.data !== 'connect' || !event.ports[0]) return;
  port = event.ports[0];
  port.onmessage = event => {
    stop();
    const request = JSON.parse(event.data);
    if (request.cancel) {send({type:'cancelled'}); return;}
    startWorker(request);
  };
  startWorker({checkStartup:true});
});
