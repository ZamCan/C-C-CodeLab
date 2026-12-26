'use strict';
// One linked program in memory per editor. Never keep stdin, output, files
// created at run time or a running WebAssembly instance.
const prepareBuild = (() => {
  let previous;
  return ({ files, stdin }) => {
    const source = JSON.stringify(files);
    const reusable = source && source.length <= 1100000 &&
      !/__(?:DATE|TIME|TIMESTAMP)__|##/.test(source);
    if (!reusable || previous?.source !== source) previous = undefined;
    const request = { files, stdin, linked: previous?.bytes };
    function capture(event) {
      if (event.type !== 'linked') return false;
      if (reusable && event.bytes instanceof Uint8Array && event.bytes.byteLength <= 4194304) {
        previous = { source, bytes: event.bytes };
      }
      return true;
    }
    return { request, capture };
  };
})();
if (typeof module !== 'undefined') module.exports = prepareBuild;
