(() => {
  const body = document.body;
  const storageKey = 'studio-preferences-v1';
  const defaults = {
    theme: 'system',
    accent: 'brand',
    size: 'normal',
    motion: 'system',
    sounds: false,
  };
  const settings = document.createElement('button');
  settings.id = 'preferences';
  settings.textContent = 'Settings';
  settings.title = 'Appearance, text, sound and motion (Ctrl+,)';
  settings.setAttribute('aria-haspopup', 'dialog');
  document.querySelector('header').insertBefore(settings, document.getElementById('open'));
  const modal = document.createElement('dialog');
  modal.id = 'options';
  modal.setAttribute('aria-labelledby', 'settingsTitle');
  modal.innerHTML = `<form method="dialog">
    <div class="row"><h1 id="settingsTitle">Settings</h1><button class="push" value="close">Done</button></div>
    <p>Changes apply immediately on this device.</p>
    <label>Appearance<select id="theme"><option value="system">Follow system</option><option value="light">Light</option><option value="dark">Dark</option></select></label>
    <label>Accent<select id="accent"><option value="brand">Default</option><option value="sea">Teal</option><option value="blue">Cobalt</option><option value="berry">Berry</option></select></label>
    <label>Reading size<select id="sizePref"><option value="normal">Standard</option><option value="large">Large</option></select></label>
    <label>Motion<select id="motion"><option value="system">Follow system</option><option value="reduce">Reduced</option></select></label>
    <label><span>Button sounds</span><input id="sounds" type="checkbox"></label>
    <div class="row"><button type="button" id="previewSound">Preview sound</button><button class="push flat" type="button" id="defaults">Restore defaults</button></div>
    <p role="status" id="prefState"></p>
  </form>`;
  body.append(modal);
  const byId = (id) => modal.querySelector('#' + id);
  const controls = {
    theme: byId('theme'),
    accent: byId('accent'),
    size: byId('sizePref'),
    motion: byId('motion'),
    sounds: byId('sounds'),
  };
  const dark = matchMedia('(prefers-color-scheme: dark)'),
    quiet = matchMedia('(prefers-reduced-motion: reduce)');
  function render() {
    body.dataset.theme =
      controls.theme.value === 'system' ? (dark.matches ? 'dark' : 'light') : controls.theme.value;
    body.dataset.accent = controls.accent.value;
    body.dataset.size = controls.size.value;
    body.dataset.motion = controls.motion.value === 'reduce' || quiet.matches ? 'reduce' : 'normal';
  }
  function setValues(values) {
    for (const [key, el] of Object.entries(controls)) {
      if (el.type === 'checkbox') el.checked = values?.[key] === true;
      else {
        el.value = values?.[key];
        if (!el.value) el.value = defaults[key];
      }
    }
    render();
  }
  function save() {
    render();
    try {
      const prefs = Object.fromEntries(
        Object.entries(controls).map(([k, el]) => [
          k,
          el.type === 'checkbox' ? el.checked : el.value,
        ]),
      );
      localStorage.setItem(storageKey, JSON.stringify(prefs));
      byId('prefState').textContent = 'Preferences saved';
    } catch {
      byId('prefState').textContent =
        'Could not save preferences. Changes last until you close the app.';
    }
  }
  try {
    setValues(JSON.parse(localStorage.getItem(storageKey)));
  } catch {
    setValues(defaults);
  }
  dark.addEventListener('change', render);
  quiet.addEventListener('change', render);
  modal.onchange = save;
  byId('defaults').onclick = () => {
    setValues(defaults);
    save();
  };
  settings.onclick = () => {
    byId('prefState').textContent = '';
    modal.showModal();
  };
  let audio;
  async function tick() {
    try {
      audio ??= new AudioContext();
      if (audio.state === 'suspended') await audio.resume();
      const start = audio.currentTime,
        osc = audio.createOscillator(),
        gain = audio.createGain();
      osc.frequency.setValueAtTime(760, start);
      osc.frequency.exponentialRampToValueAtTime(390, start + 0.042);
      gain.gain.setValueAtTime(0.0001, start);
      gain.gain.exponentialRampToValueAtTime(0.045, start + 0.004);
      gain.gain.exponentialRampToValueAtTime(0.0001, start + 0.055);
      osc.connect(gain).connect(audio.destination);
      osc.onended = () => {
        osc.disconnect();
        gain.disconnect();
      };
      osc.start(start);
      osc.stop(start + 0.06);
    } catch {
      byId('prefState').textContent = 'Sound preview unavailable on this device.';
    }
  }
  byId('previewSound').onclick = tick;
  document.addEventListener(
    'click',
    (e) => {
      const target = e.target.closest('button:enabled');
      if (target && controls.sounds.checked && target.id !== 'previewSound') tick();
    },
    true,
  );
  document.addEventListener('keydown', (e) => {
    if (e.ctrlKey && e.key === ',' && !modal.open && !settings.closest('[inert]')) {
      e.preventDefault();
      settings.click();
    }
    if (modal.open) e.stopPropagation();
  });
})();
