(() => {
  'use strict';

  const DATA = window.SHANVI_DATA;
  const STORAGE_KEY = 'shanvi_panel_pwa_prefs_v1';
  const SVG_NS = 'http://www.w3.org/2000/svg';
  const RING_CIRCUMFERENCE = 2 * Math.PI * 42;

  const defaultPrefs = {
    autoAimTrainingEnabled: false,
    hapticFeedbackEnabled: true,
    showGhostGuide: true,
    selectedPresetId: 'preset_6gb',
    sensitivity: { ...DATA.presets[1].sensitivity },
    fireButtonSize: 48,
    crosshairStyle: 'CLASSIC',
    crosshairColor: 'CYAN',
  };

  function loadPrefs() {
    try {
      const raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) return { ...defaultPrefs, sensitivity: { ...defaultPrefs.sensitivity } };
      const parsed = JSON.parse(raw);
      return {
        ...defaultPrefs,
        ...parsed,
        sensitivity: { ...defaultPrefs.sensitivity, ...(parsed.sensitivity || {}) },
      };
    } catch {
      return { ...defaultPrefs, sensitivity: { ...defaultPrefs.sensitivity } };
    }
  }

  function savePrefs() {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state.prefs));
    } catch {
      // Ignore storage quota or private-browsing errors.
    }
  }

  const state = {
    route: 'panel',
    prefs: loadPrefs(),
    tipCategory: 'ALL',
    completedIds: new Set(),
    activeExercise: null,
    timerRemaining: 0,
    timerRunning: false,
    timerInterval: null,
    deferredInstallPrompt: null,
    isInstalled:
      window.matchMedia('(display-mode: standalone)').matches ||
      window.navigator.standalone === true,
    practice: {
      mode: 'STRAIGHT',
      attempts: 0,
      headshots: 0,
      streak: 0,
      lastSpeed: 0,
      targetX: 0.5,
      targetY: 0.27,
      strafePhase: 0,
      isDragging: false,
      activePointerId: null,
      dragStart: null,
      dragStartMs: 0,
      maxDip: 0,
      totalDist: 0,
      reticle: null,
      trail: [],
      flash: null,
      flashTimeout: null,
    },
  };

  const $ = (id) => document.getElementById(id);
  let toastTimeout = null;

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
  }

  function showToast(message) {
    const toast = $('toast');
    toast.textContent = message;
    toast.classList.remove('hidden');
    clearTimeout(toastTimeout);
    toastTimeout = setTimeout(() => toast.classList.add('hidden'), 2600);
  }

  function haptic(ms = 14) {
    if (state.prefs.hapticFeedbackEnabled && typeof navigator.vibrate === 'function') {
      try {
        navigator.vibrate(ms);
      } catch {
        // Ignore unsupported vibration.
      }
    }
  }

  function getReticleHex() {
    const found = DATA.crosshairColors.find((c) => c.id === state.prefs.crosshairColor);
    return found ? found.hex : '#00F0FF';
  }

  // ---- Service Worker & Android Browser Install Flow ----
  function registerServiceWorker() {
    if (!('serviceWorker' in navigator)) return;
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js', { scope: './' }).catch(() => {
        // Service workers require HTTPS or localhost.
      });
    });
  }

  function updateInstallUI() {
    const heroBtn = $('hero-install-btn');
    const heroBadge = $('hero-installed-badge');
    const setupBtn = $('setup-install-btn');
    const setupLabel = $('setup-install-label');
    const setupDesc = $('setup-install-desc');

    if (state.isInstalled) {
      heroBtn.classList.add('hidden');
      heroBadge.classList.remove('hidden');
      setupBtn.disabled = true;
      setupLabel.textContent = 'Already Installed';
      setupDesc.textContent = 'Shanvi Panel is running as an installed app on your device and works offline.';
      return;
    }

    heroBtn.classList.remove('hidden');
    heroBadge.classList.add('hidden');
    setupBtn.disabled = false;

    if (state.deferredInstallPrompt) {
      heroBtn.classList.add('ready');
      $('hero-install-label').textContent = 'Install App';
      setupLabel.textContent = 'Install App';
      setupDesc.textContent = 'Ready to install! Tap below to launch your browser’s Android installation prompt — no USB or computer needed.';
    } else {
      heroBtn.classList.remove('ready');
      $('hero-install-label').textContent = 'Install App';
      setupLabel.textContent = 'Install App';
      setupDesc.textContent = 'Add Shanvi Panel to your home screen directly from Chrome or Edge on Android (requires HTTPS hosting).';
    }
  }

  function openInstallModal() {
    const modal = $('install-modal');
    const text = $('install-modal-text');
    const list = $('install-modal-steps');
    list.textContent = '';

    const isSecure = window.isSecureContext;
    const ua = navigator.userAgent || '';
    const isIOS = /iPhone|iPad|iPod/i.test(ua);

    let steps;
    if (!isSecure) {
      text.textContent = 'Android browsers only allow direct PWA installation when this page is served over HTTPS (not from a local file).';
      steps = [
        'Host the PWA folder on any HTTPS web host (such as GitHub Pages, Netlify, or Cloudflare Pages).',
        'Open the HTTPS link in Chrome, Edge, or Samsung Internet on your Android phone.',
        'Tap Install App when it activates, or choose Install app from the browser menu.',
      ];
    } else if (isIOS) {
      text.textContent = 'Your browser does not support automatic install prompts. You can still add Shanvi Panel manually:';
      steps = [
        'Tap the Share button in Safari.',
        'Scroll down and tap Add to Home Screen.',
        'Tap Add to save Shanvi Panel with its app icon.',
      ];
    } else {
      text.textContent = 'Your browser has not triggered the automatic install prompt yet. You can install directly from the browser menu:';
      steps = [
        'Open this page in Chrome, Edge, or Samsung Internet on Android.',
        'Tap the menu button (⋮) in the top-right corner of the browser.',
        'Tap Install app (or Add to Home screen) and confirm.',
      ];
    }

    steps.forEach((step, idx) => {
      const li = el('li', 'step-item');
      li.append(el('span', 'step-num', String(idx + 1)), el('span', '', step));
      list.appendChild(li);
    });
    modal.classList.remove('hidden');
  }

  async function handleInstallClick() {
    haptic(16);
    if (state.isInstalled) {
      showToast('Shanvi Panel is already installed.');
      return;
    }
    const promptEvent = state.deferredInstallPrompt;
    if (!promptEvent) {
      openInstallModal();
      return;
    }
    state.deferredInstallPrompt = null;
    updateInstallUI();
    try {
      await promptEvent.prompt();
      const choice = await promptEvent.userChoice;
      if (choice && choice.outcome === 'accepted') {
        showToast('Installing SHANVI HEADSHOT PANEL…');
      } else {
        showToast('Install dismissed. You can install anytime from here.');
      }
    } catch {
      openInstallModal();
    }
  }

  window.addEventListener('beforeinstallprompt', (event) => {
    event.preventDefault();
    state.deferredInstallPrompt = event;
    updateInstallUI();
  });

  window.addEventListener('appinstalled', () => {
    state.deferredInstallPrompt = null;
    state.isInstalled = true;
    updateInstallUI();
    showToast('Shanvi Panel installed on your home screen!');
  });

  // ---- Navigation ----
  function navigate(route, updateHash = true) {
    if (!['panel', 'practice', 'setup'].includes(route)) route = 'panel';
    state.route = route;
    document.querySelectorAll('.view').forEach((v) => {
      v.classList.toggle('active', v.id === `view-${route}`);
    });
    document.querySelectorAll('.nav-item').forEach((btn) => {
      const active = btn.dataset.route === route;
      btn.classList.toggle('active', active);
      if (active) btn.setAttribute('aria-current', 'page');
      else btn.removeAttribute('aria-current');
    });
    if (updateHash && window.location.hash !== `#${route}`) {
      window.history.replaceState(null, '', `#${route}`);
    }
    if (route === 'practice') {
      resizePracticeCanvas();
      drawPracticeCanvas();
    } else if (route === 'setup') {
      drawReticlePreview();
    }
    window.scrollTo(0, 0);
  }

  // ---- SVG Drag Pattern Diagrams ----
  let gradCounter = 0;
  function createDiagramSvg(pattern, animate) {
    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('viewBox', '0 0 50 64');

    const gradId = `dg_${++gradCounter}`;
    const defs = document.createElementNS(SVG_NS, 'defs');
    const grad = document.createElementNS(SVG_NS, 'linearGradient');
    grad.setAttribute('id', gradId);
    grad.setAttribute('x1', '0%');
    grad.setAttribute('y1', '0%');
    grad.setAttribute('x2', '0%');
    grad.setAttribute('y2', '100%');
    const s1 = document.createElementNS(SVG_NS, 'stop');
    s1.setAttribute('offset', '0%');
    s1.setAttribute('stop-color', '#FF2A85');
    const s2 = document.createElementNS(SVG_NS, 'stop');
    s2.setAttribute('offset', '100%');
    s2.setAttribute('stop-color', '#00F0FF');
    grad.append(s1, s2);
    defs.appendChild(grad);
    svg.appendChild(defs);

    const glow = document.createElementNS(SVG_NS, 'circle');
    glow.setAttribute('cx', '25');
    glow.setAttribute('cy', '16');
    glow.setAttribute('r', '7.5');
    glow.setAttribute('fill', 'rgba(255,42,133,0.22)');
    svg.appendChild(glow);

    const head = document.createElementNS(SVG_NS, 'circle');
    head.setAttribute('cx', '25');
    head.setAttribute('cy', '16');
    head.setAttribute('r', '5');
    head.setAttribute('fill', 'none');
    head.setAttribute('stroke', '#FF2A85');
    head.setAttribute('stroke-width', '1.8');
    svg.appendChild(head);

    const d = DATA.patternPaths[pattern] || DATA.patternPaths.STRAIGHT_UP;
    const dash = document.createElementNS(SVG_NS, 'path');
    dash.setAttribute('d', d);
    dash.setAttribute('class', 'diag-dash');
    svg.appendChild(dash);

    const active = document.createElementNS(SVG_NS, 'path');
    active.setAttribute('d', d);
    active.setAttribute('class', animate ? 'diag-stroke diag-animated' : 'diag-stroke');
    active.style.stroke = `url(#${gradId})`;
    svg.appendChild(active);

    return svg;
  }

  function createSvgIcon(pathD, className) {
    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('aria-hidden', 'true');
    if (className) svg.setAttribute('class', className);
    const p = document.createElementNS(SVG_NS, 'path');
    p.setAttribute('d', pathD);
    svg.appendChild(p);
    return svg;
  }

  // ---- Panel Rendering ----
  function syncToggleControls() {
    const on = state.prefs.autoAimTrainingEnabled;
    const toggle = $('auto-aim-toggle');
    toggle.classList.toggle('on', on);
    toggle.setAttribute('aria-checked', String(on));
    $('auto-aim-sub').textContent = on
      ? 'Active — Exercises & drag-headshot tips unlocked'
      : 'Tap to reveal aiming drills & drag-headshot tips';
    $('auto-aim-status').textContent = on ? 'ON' : 'OFF';

    $('training-standby').classList.toggle('hidden', on);
    $('training-active').classList.toggle('hidden', !on);

    const hOn = state.prefs.hapticFeedbackEnabled;
    $('quick-haptics').classList.toggle('active', hOn);
    $('quick-haptics').setAttribute('aria-checked', String(hOn));
    $('quick-haptics-status').textContent = hOn ? 'ON' : 'OFF';

    const gOn = state.prefs.showGhostGuide;
    $('quick-ghost').classList.toggle('active', gOn);
    $('quick-ghost').setAttribute('aria-checked', String(gOn));
    $('quick-ghost-status').textContent = gOn ? 'ON' : 'OFF';
    $('pad-ghost-btn').classList.toggle('active', gOn);
    $('pad-ghost-btn').setAttribute('aria-pressed', String(gOn));

    $('pref-training').checked = on;
    $('pref-haptics').checked = hOn;
    $('pref-ghost').checked = gOn;
  }

  function setAutoAimEnabled(enabled) {
    state.prefs.autoAimTrainingEnabled = enabled;
    savePrefs();
    syncToggleControls();
    haptic(18);
    showToast(enabled ? 'Auto Aim Training enabled — drills unlocked.' : 'Auto Aim Training switched off.');
  }

  function renderExercises() {
    const grid = $('exercises-grid');
    grid.textContent = '';
    $('drills-progress-val').textContent = `${state.completedIds.size} / ${DATA.exercises.length}`;

    DATA.exercises.forEach((ex) => {
      const done = state.completedIds.has(ex.id);
      const card = el('button', `hud-card exercise-card${done ? ' done' : ''}`);
      card.type = 'button';

      const diag = el('span', 'diagram-box diagram-sm');
      diag.setAttribute('aria-hidden', 'true');
      diag.appendChild(createDiagramSvg(ex.pattern, false));

      const body = el('span', 'exercise-body');
      const meta = el('span', 'meta-row');
      meta.appendChild(el('span', `diff-tag diff-${ex.difficulty.toLowerCase()}`, ex.difficulty));
      const dur = ex.durationSeconds % 60 === 0 ? `${ex.durationSeconds / 60} min` : `${ex.durationSeconds}s`;
      meta.appendChild(el('span', 'duration-tag', dur));

      body.append(meta, el('span', 'card-title', ex.title), el('span', 'card-sub', ex.summary));

      const iconPath = done
        ? 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z'
        : 'M8.59 16.59L13.17 12 8.59 7.41 10 6l6 6-6 6z';
      card.append(diag, body, createSvgIcon(iconPath, 'chevron'));
      card.addEventListener('click', () => {
        haptic(12);
        openExerciseSheet(ex);
      });
      grid.appendChild(card);
    });
  }

  function renderTipFilters() {
    const row = $('tip-filters');
    row.textContent = '';
    DATA.tipCategories.forEach((cat) => {
      const btn = el('button', `chip${state.tipCategory === cat.id ? ' selected-magenta' : ''}`, cat.label);
      btn.type = 'button';
      btn.setAttribute('role', 'tab');
      btn.setAttribute('aria-selected', String(state.tipCategory === cat.id));
      btn.addEventListener('click', () => {
        state.tipCategory = cat.id;
        renderTipFilters();
        renderTips();
      });
      row.appendChild(btn);
    });
  }

  function renderTips() {
    const grid = $('tips-grid');
    grid.textContent = '';
    const list =
      state.tipCategory === 'ALL'
        ? DATA.tips
        : DATA.tips.filter((t) => t.category === state.tipCategory);

    list.forEach((tip) => {
      const card = el('article', 'hud-card tip-card');
      const top = el('div', 'tip-top');
      const diag = el('div', 'diagram-box diagram-md');
      diag.setAttribute('aria-hidden', 'true');
      diag.appendChild(createDiagramSvg(tip.pattern, true));

      const copy = el('div', 'exercise-body');
      const catLabel = DATA.tipCategories.find((c) => c.id === tip.category)?.label || '';
      copy.append(
        el('span', 'tip-cat', catLabel.toUpperCase()),
        el('h3', 'card-title', tip.title),
        el('p', 'card-sub', tip.body),
      );
      top.append(diag, copy);

      const guidance = el('div', 'tip-guidance');
      const doRow = el('div', 'guide-row guide-do');
      doRow.append(el('strong', '', 'DO'), el('span', '', tip.doText));
      const avoidRow = el('div', 'guide-row guide-avoid');
      avoidRow.append(el('strong', '', 'AVOID'), el('span', '', tip.avoidText));
      guidance.append(doRow, avoidRow);

      card.append(top, guidance);
      grid.appendChild(card);
    });
  }

  // ---- Exercise Detail Sheet & Timer ----
  function formatTime(sec) {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${String(s).padStart(2, '0')}`;
  }

  function stopTimer() {
    clearInterval(state.timerInterval);
    state.timerInterval = null;
    state.timerRunning = false;
  }

  function updateTimerUI() {
    const ex = state.activeExercise;
    if (!ex) return;
    $('timer-readout').textContent = formatTime(state.timerRemaining);
    const ratio = ex.durationSeconds > 0 ? state.timerRemaining / ex.durationSeconds : 0;
    const ring = $('timer-progress-ring');
    ring.style.strokeDashoffset = String(RING_CIRCUMFERENCE * (1 - ratio));
    ring.classList.toggle('done', state.timerRemaining === 0);

    const btn = $('timer-toggle-btn');
    btn.textContent = state.timerRunning ? 'PAUSE' : 'START';
    btn.classList.toggle('running', state.timerRunning);

    const done = state.completedIds.has(ex.id);
    const cBtn = $('sheet-complete-btn');
    cBtn.textContent = done ? 'COMPLETED' : 'MARK COMPLETE';
    cBtn.classList.toggle('completed', done);
  }

  function openExerciseSheet(ex) {
    stopTimer();
    state.activeExercise = ex;
    state.timerRemaining = ex.durationSeconds;
    $('sheet-meta').textContent = `${ex.weapon} · ${ex.range}`.toUpperCase();
    $('sheet-title').textContent = ex.title;
    $('sheet-reps').textContent = `Goal: ${ex.reps}`;
    $('sheet-summary').textContent = ex.summary;

    const diag = $('sheet-diagram');
    diag.textContent = '';
    diag.appendChild(createDiagramSvg(ex.pattern, true));

    const steps = $('sheet-steps');
    steps.textContent = '';
    ex.steps.forEach((step, idx) => {
      const li = el('li', 'step-item');
      li.append(el('span', 'step-num', String(idx + 1)), el('span', '', step));
      steps.appendChild(li);
    });

    updateTimerUI();
    $('sheet-backdrop').classList.remove('hidden');
  }

  function closeExerciseSheet() {
    stopTimer();
    state.activeExercise = null;
    $('sheet-backdrop').classList.add('hidden');
  }

  // ---- Crosshair Drawing Helper ----
  function drawCrosshair(ctx, x, y, style, color, r, strokeW) {
    const gap = r * 0.36;
    ctx.save();
    ctx.strokeStyle = color;
    ctx.fillStyle = color;
    ctx.lineWidth = strokeW;
    ctx.lineCap = 'round';

    if (style === 'DOT') {
      ctx.globalAlpha = 0.28;
      ctx.beginPath();
      ctx.arc(x, y, r * 0.52, 0, Math.PI * 2);
      ctx.fill();
      ctx.globalAlpha = 1;
      ctx.beginPath();
      ctx.arc(x, y, strokeW * 1.9, 0, Math.PI * 2);
      ctx.fill();
    } else if (style === 'CLASSIC' || style === 'T_CROSS') {
      ctx.beginPath();
      if (style === 'CLASSIC') {
        ctx.moveTo(x, y - r);
        ctx.lineTo(x, y - gap);
      }
      ctx.moveTo(x, y + gap);
      ctx.lineTo(x, y + r);
      ctx.moveTo(x - r, y);
      ctx.lineTo(x - gap, y);
      ctx.moveTo(x + gap, y);
      ctx.lineTo(x + r, y);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(x, y, strokeW * 0.9, 0, Math.PI * 2);
      ctx.fill();
    } else if (style === 'DIAMOND') {
      ctx.beginPath();
      ctx.moveTo(x, y - r);
      ctx.lineTo(x + r, y);
      ctx.lineTo(x, y + r);
      ctx.lineTo(x - r, y);
      ctx.closePath();
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(x, y, strokeW * 1.2, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }

  // ---- Interactive 100% Manual Practice Pad ----
  const padCanvas = $('practice-canvas');
  const padCtx = padCanvas.getContext('2d');
  let padCssW = 320;
  let padCssH = 380;

  function resetTarget() {
    const p = state.practice;
    if (p.mode === 'STRAIGHT') {
      p.targetX = 0.5;
      p.targetY = 0.27;
    } else if (p.mode === 'J_DRAG') {
      p.targetX = Math.random() > 0.5 ? 0.58 : 0.42;
      p.targetY = 0.29;
    } else if (p.mode === 'STRAFE') {
      p.targetX = 0.5;
      p.targetY = 0.29;
    } else {
      p.targetX = Math.random() * 0.56 + 0.22;
      p.targetY = Math.random() * 0.16 + 0.20;
    }
  }

  function setFeedback(text, kind) {
    const box = $('pad-feedback');
    box.textContent = text;
    box.className = `hud-card pad-feedback feedback-${kind}`;
  }

  function updateTelemetry() {
    const p = state.practice;
    const pct = p.attempts === 0 ? 0 : Math.round((p.headshots * 100) / p.attempts);
    $('stat-head-pct').textContent = `${pct}%`;
    $('stat-hits').textContent = `${p.headshots}/${p.attempts}`;
    $('stat-streak').textContent = String(p.streak);
    $('stat-speed').textContent = String(p.lastSpeed);
  }

  function updateFireButtonVisuals() {
    const px = Math.round(state.prefs.fireButtonSize * 1.18);
    const padRing = $('pad-anchor-ring');
    padRing.style.width = `${px}px`;
    padRing.style.height = `${px}px`;
    const previewRing = $('preview-fire-ring');
    previewRing.style.width = `${px}px`;
    previewRing.style.height = `${px}px`;
  }

  function renderPracticeModes() {
    const row = $('practice-modes');
    row.textContent = '';
    DATA.modes.forEach((m) => {
      const btn = el('button', `chip${state.practice.mode === m.id ? ' selected-cyan' : ''}`, m.label);
      btn.type = 'button';
      btn.setAttribute('role', 'tab');
      btn.setAttribute('aria-selected', String(state.practice.mode === m.id));
      btn.addEventListener('click', () => selectPracticeMode(m.id));
      row.appendChild(btn);
    });
  }

  function selectPracticeMode(mode) {
    const p = state.practice;
    p.mode = mode;
    p.trail = [];
    p.reticle = null;
    p.flash = null;
    clearTimeout(p.flashTimeout);
    $('pad-container').classList.remove('flash-head', 'flash-body', 'flash-miss', 'dragging');
    resetTarget();
    renderPracticeModes();
    setFeedback(
      mode === 'J_DRAG'
        ? 'Dip slightly down, then curve up into the magenta head ring'
        : 'Touch inside the range and drag upward to the magenta head ring',
      'idle',
    );
    drawPracticeCanvas();
  }

  function resizePracticeCanvas() {
    const rect = padCanvas.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) return;
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    padCssW = rect.width;
    padCssH = rect.height;
    padCanvas.width = Math.round(rect.width * dpr);
    padCanvas.height = Math.round(rect.height * dpr);
    padCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function drawPracticeCanvas() {
    const ctx = padCtx;
    const w = padCssW;
    const h = padCssH;
    const p = state.practice;
    ctx.clearRect(0, 0, w, h);

    // Tactical grid
    ctx.strokeStyle = 'rgba(20, 29, 50, 0.7)';
    ctx.lineWidth = 1;
    for (let x = 32; x < w; x += 32) {
      ctx.beginPath();
      ctx.moveTo(x, 0);
      ctx.lineTo(x, h);
      ctx.stroke();
    }
    for (let y = 32; y < h; y += 32) {
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(w, y);
      ctx.stroke();
    }

    const headX = w * p.targetX;
    const headY = h * p.targetY;
    const headR = Math.min(w, h) * 0.115;

    // Head-level horizon
    ctx.save();
    ctx.setLineDash([8, 8]);
    ctx.strokeStyle = 'rgba(255, 42, 133, 0.2)';
    ctx.beginPath();
    ctx.moveTo(0, headY);
    ctx.lineTo(w, headY);
    ctx.stroke();
    ctx.restore();

    // Torso silhouette
    const bodyTop = headY + headR * 1.25;
    const bodyW = headR * 2.5;
    const bodyH = headR * 2.75;
    ctx.fillStyle = 'rgba(0, 240, 255, 0.12)';
    ctx.strokeStyle = 'rgba(0, 240, 255, 0.55)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    if (typeof ctx.roundRect === 'function') {
      ctx.roundRect(headX - bodyW / 2, bodyTop, bodyW, bodyH, 16);
    } else {
      ctx.rect(headX - bodyW / 2, bodyTop, bodyW, bodyH);
    }
    ctx.fill();
    ctx.stroke();

    // Head ring
    const headColor = p.flash === 'head' ? '#39FF88' : '#FF2A85';
    const glow = ctx.createRadialGradient(headX, headY, 2, headX, headY, headR * 1.65);
    glow.addColorStop(0, p.flash === 'head' ? 'rgba(57,255,136,0.34)' : 'rgba(255,42,133,0.34)');
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(headX, headY, headR * 1.65, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = p.flash === 'head' ? 'rgba(57,255,136,0.18)' : 'rgba(255,42,133,0.18)';
    ctx.strokeStyle = headColor;
    ctx.lineWidth = 2.4;
    ctx.beginPath();
    ctx.arc(headX, headY, headR, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = headColor;
    ctx.beginPath();
    ctx.arc(headX, headY, 4, 0, Math.PI * 2);
    ctx.fill();

    // Static reference guide curve (never moves reticle automatically)
    const startX = p.mode === 'J_DRAG' ? w * 0.5 : headX;
    const startY = h * 0.54;
    if (state.prefs.showGhostGuide) {
      ctx.save();
      ctx.setLineDash([10, 9]);
      ctx.strokeStyle = 'rgba(101, 120, 155, 0.75)';
      ctx.lineWidth = 2;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(startX, startY);
      if (p.mode === 'J_DRAG') {
        const sign = headX >= startX ? 1 : -1;
        ctx.bezierCurveTo(
          startX - sign * headR * 0.4,
          startY + headR * 1.15,
          headX + sign * headR * 0.7,
          startY + headR * 0.55,
          headX,
          headY,
        );
      } else {
        ctx.lineTo(headX, headY);
      }
      ctx.stroke();
      ctx.restore();
    }

    // Manual drag trail
    if (p.trail.length >= 2) {
      const grad = ctx.createLinearGradient(0, headY, 0, h * 0.75);
      grad.addColorStop(0, p.flash === 'head' ? '#39FF88' : '#FF2A85');
      grad.addColorStop(1, '#00F0FF');
      ctx.strokeStyle = grad;
      ctx.lineWidth = 4;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.beginPath();
      ctx.moveTo(p.trail[0].x, p.trail[0].y);
      for (let i = 1; i < p.trail.length; i++) {
        ctx.lineTo(p.trail[i].x, p.trail[i].y);
      }
      ctx.stroke();
    }

    // Reticle (follows only user's exact finger movement)
    const rx = p.reticle ? p.reticle.x : startX;
    const ry = p.reticle ? p.reticle.y : startY;
    drawCrosshair(ctx, rx, ry, state.prefs.crosshairStyle, getReticleHex(), 15, 2.4);
  }

  function pointerToLocal(event) {
    const rect = padCanvas.getBoundingClientRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top };
  }

  let lastPointer = null;
  padCanvas.addEventListener('pointerdown', (event) => {
    const p = state.practice;
    if (p.isDragging) return;
    padCanvas.setPointerCapture(event.pointerId);
    const pos = pointerToLocal(event);
    p.isDragging = true;
    p.activePointerId = event.pointerId;
    p.dragStart = pos;
    p.dragStartMs = performance.now();
    p.maxDip = 0;
    p.totalDist = 0;
    p.flash = null;
    clearTimeout(p.flashTimeout);
    lastPointer = pos;
    $('pad-container').classList.remove('flash-head', 'flash-body', 'flash-miss');
    $('pad-container').classList.add('dragging');

    const initX = p.mode === 'J_DRAG' ? padCssW * 0.5 : padCssW * p.targetX;
    const initY = padCssH * 0.54;
    p.reticle = { x: initX, y: initY };
    p.trail = [{ x: initX, y: initY }];
    drawPracticeCanvas();
  });

  padCanvas.addEventListener('pointermove', (event) => {
    const p = state.practice;
    if (!p.isDragging || event.pointerId !== p.activePointerId || !lastPointer) return;
    const pos = pointerToLocal(event);
    const dx = pos.x - lastPointer.x;
    const dy = pos.y - lastPointer.y;
    lastPointer = pos;

    p.totalDist += Math.hypot(dx, dy);
    const dip = pos.y - p.dragStart.y;
    if (dip > p.maxDip) p.maxDip = dip;

    const nx = Math.max(16, Math.min(padCssW - 16, p.reticle.x + dx * 1.15));
    const ny = Math.max(16, Math.min(padCssH - 16, p.reticle.y + dy * 1.15));
    p.reticle = { x: nx, y: ny };
    p.trail.push({ x: nx, y: ny });
    if (p.trail.length > 80) p.trail.shift();
    drawPracticeCanvas();
  });

  function finishDrag(cancelled) {
    const p = state.practice;
    if (!p.isDragging) return;
    p.isDragging = false;
    p.activePointerId = null;
    lastPointer = null;
    $('pad-container').classList.remove('dragging');

    if (cancelled || !p.reticle || p.trail.length < 2) {
      p.trail = [];
      p.reticle = null;
      drawPracticeCanvas();
      return;
    }

    const elapsedSec = Math.max(0.04, (performance.now() - p.dragStartMs) / 1000);
    const speed = Math.min(9999, Math.round(p.totalDist / elapsedSec));
    const headX = padCssW * p.targetX;
    const headY = padCssH * p.targetY;
    const headR = Math.min(padCssW, padCssH) * 0.115;
    const bodyY = padCssH * (p.targetY + 0.19);
    const start = p.trail[0];
    const dx = p.reticle.x - start.x;
    const dy = start.y - p.reticle.y;
    const angle = Math.hypot(dx, dy) > 4 ? Math.abs(Math.round((Math.atan2(dx, dy) * 180) / Math.PI)) : 0;

    const distToHead = Math.hypot(p.reticle.x - headX, p.reticle.y - headY);
    const inBody = Math.abs(p.reticle.x - headX) <= headR * 1.45 && Math.abs(p.reticle.y - bodyY) <= headR * 1.75;
    const didJCurve = p.maxDip >= headR * 0.28;

    let kind = 'miss';
    let msg = `OFF CENTER (${angle}°) · Keep your drag path aligned`;
    let isHead = false;

    if (distToHead <= headR * 1.18) {
      if (p.mode === 'J_DRAG' && !didJCurve) {
        kind = 'miss';
        msg = 'TRY A J-CURVE · Dip slightly before sweeping up';
      } else {
        kind = 'head';
        isHead = true;
        msg = p.mode === 'J_DRAG'
          ? 'CLEAN J-DRAG HEADSHOT! · Smooth arc'
          : `HEADSHOT ZONE! · Clean drag (${angle}°)`;
      }
    } else if (p.reticle.y < headY - headR) {
      msg = 'OVERSHOT · Ease your swipe speed slightly';
    } else if (inBody) {
      kind = 'body';
      msg = 'BODY HIT · Pull slightly higher to reach head';
    } else if (dy < headR * 1.1) {
      msg = 'TOO SHORT · Drag higher with a steadier sweep';
    }

    p.attempts += 1;
    p.lastSpeed = speed;
    if (isHead) {
      p.headshots += 1;
      p.streak += 1;
      haptic(22);
    } else {
      p.streak = 0;
      haptic(8);
    }
    p.flash = kind;
    $('pad-container').classList.add(`flash-${kind}`);
    updateTelemetry();
    setFeedback(msg, kind);
    drawPracticeCanvas();

    p.flashTimeout = setTimeout(() => {
      p.flash = null;
      $('pad-container').classList.remove('flash-head', 'flash-body', 'flash-miss');
      if (!p.isDragging) {
        p.trail = [];
        p.reticle = null;
        resetTarget();
        drawPracticeCanvas();
      }
    }, 650);
  }

  padCanvas.addEventListener('pointerup', () => finishDrag(false));
  padCanvas.addEventListener('pointercancel', () => finishDrag(true));

  function strafeLoop() {
    if (state.route === 'practice' && state.practice.mode === 'STRAFE' && !state.practice.isDragging && !state.practice.flash) {
      state.practice.strafePhase += 0.032;
      state.practice.targetX = 0.5 + 0.24 * Math.sin(state.practice.strafePhase);
      drawPracticeCanvas();
    }
    window.requestAnimationFrame(strafeLoop);
  }

  // ---- Setup Rendering ----
  function renderPresets() {
    const row = $('preset-chips');
    row.textContent = '';
    const active = DATA.presets.find((p) => p.id === state.prefs.selectedPresetId) || DATA.presets[1];
    $('preset-note').textContent = active.note;

    DATA.presets.forEach((preset) => {
      const btn = el('button', `chip${preset.id === active.id ? ' selected-cyan' : ''}`, preset.label);
      btn.type = 'button';
      btn.addEventListener('click', () => {
        state.prefs.selectedPresetId = preset.id;
        state.prefs.sensitivity = { ...preset.sensitivity };
        state.prefs.fireButtonSize = preset.fireButtonSize;
        savePrefs();
        renderPresets();
        renderSensitivitySliders();
        $('fire-size-slider').value = String(preset.fireButtonSize);
        $('fire-size-val').textContent = `${preset.fireButtonSize}%`;
        updateFireButtonVisuals();
      });
      row.appendChild(btn);
    });
  }

  function renderSensitivitySliders() {
    const container = $('sensitivity-sliders');
    container.textContent = '';
    DATA.sensitivityFields.forEach((field) => {
      const val = state.prefs.sensitivity[field.key];
      const group = el('div', 'slider-group');
      const row = el('div', 'slider-label-row');
      const label = el('label', 'slider-title', field.label);
      label.htmlFor = `sens-${field.key}`;
      const num = el('span', 'slider-num', String(val));
      num.style.color = field.accent === 'magenta' ? '#FF2A85' : field.accent === 'lime' ? '#39FF88' : '#00F0FF';
      row.append(label, num);

      const input = document.createElement('input');
      input.type = 'range';
      input.id = `sens-${field.key}`;
      input.min = '0';
      input.max = '200';
      input.value = String(val);
      input.className = `neon-slider slider-${field.accent}`;
      input.addEventListener('input', () => {
        num.textContent = input.value;
      });
      input.addEventListener('change', () => {
        state.prefs.sensitivity[field.key] = Number(input.value);
        savePrefs();
      });

      group.append(row, input);
      container.appendChild(group);
    });
  }

  function renderReticleControls() {
    const stylesRow = $('reticle-style-chips');
    stylesRow.textContent = '';
    DATA.crosshairStyles.forEach((st) => {
      const btn = el('button', `chip${state.prefs.crosshairStyle === st.id ? ' selected-magenta' : ''}`, st.label);
      btn.type = 'button';
      btn.addEventListener('click', () => {
        state.prefs.crosshairStyle = st.id;
        savePrefs();
        renderReticleControls();
        drawReticlePreview();
      });
      stylesRow.appendChild(btn);
    });

    const colorRow = $('reticle-color-row');
    colorRow.textContent = '';
    DATA.crosshairColors.forEach((col) => {
      const selected = state.prefs.crosshairColor === col.id;
      const wrap = el('button', `swatch-wrap${selected ? ' selected' : ''}`);
      wrap.type = 'button';
      wrap.setAttribute('aria-label', `${col.label} reticle color`);
      wrap.setAttribute('aria-pressed', String(selected));
      const dot = el('span', 'swatch');
      dot.style.background = col.hex;
      if (selected) {
        dot.appendChild(createSvgIcon('M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z'));
      }
      wrap.appendChild(dot);
      wrap.addEventListener('click', () => {
        state.prefs.crosshairColor = col.id;
        savePrefs();
        renderReticleControls();
        drawReticlePreview();
      });
      colorRow.appendChild(wrap);
    });
  }

  function drawReticlePreview() {
    const canvas = $('preview-reticle-canvas');
    const ctx = canvas.getContext('2d');
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    drawCrosshair(ctx, 80, 80, state.prefs.crosshairStyle, getReticleHex(), 36, 5.2);
  }

  // ---- Wire Events ----
  function initEvents() {
    document.querySelectorAll('.nav-item').forEach((btn) => {
      btn.addEventListener('click', () => navigate(btn.dataset.route));
    });
    window.addEventListener('hashchange', () => {
      const route = window.location.hash.replace('#', '');
      if (['panel', 'practice', 'setup'].includes(route)) navigate(route, false);
    });
    window.addEventListener('resize', () => {
      if (state.route === 'practice') {
        resizePracticeCanvas();
        drawPracticeCanvas();
      }
    });

    $('hero-install-btn').addEventListener('click', handleInstallClick);
    $('setup-install-btn').addEventListener('click', handleInstallClick);
    $('install-modal-close').addEventListener('click', () => $('install-modal').classList.add('hidden'));
    $('install-modal-ok').addEventListener('click', () => $('install-modal').classList.add('hidden'));
    $('install-modal').addEventListener('click', (e) => {
      if (e.target.id === 'install-modal') $('install-modal').classList.add('hidden');
    });

    $('auto-aim-toggle').addEventListener('click', () => setAutoAimEnabled(!state.prefs.autoAimTrainingEnabled));
    $('standby-enable-btn').addEventListener('click', () => setAutoAimEnabled(true));

    $('quick-haptics').addEventListener('click', () => {
      state.prefs.hapticFeedbackEnabled = !state.prefs.hapticFeedbackEnabled;
      savePrefs();
      syncToggleControls();
      haptic(12);
    });
    $('quick-ghost').addEventListener('click', () => {
      state.prefs.showGhostGuide = !state.prefs.showGhostGuide;
      savePrefs();
      syncToggleControls();
      drawPracticeCanvas();
    });
    $('quick-open-pad').addEventListener('click', () => {
      haptic(12);
      navigate('practice');
    });
    $('progress-open-pad').addEventListener('click', () => {
      haptic(12);
      navigate('practice');
    });

    $('pad-ghost-btn').addEventListener('click', () => {
      state.prefs.showGhostGuide = !state.prefs.showGhostGuide;
      savePrefs();
      syncToggleControls();
      drawPracticeCanvas();
    });
    $('pad-reset-btn').addEventListener('click', () => {
      state.practice.attempts = 0;
      state.practice.headshots = 0;
      state.practice.streak = 0;
      state.practice.lastSpeed = 0;
      updateTelemetry();
      selectPracticeMode(state.practice.mode);
    });

    // Sheet controls
    $('sheet-close-btn').addEventListener('click', closeExerciseSheet);
    $('sheet-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'sheet-backdrop') closeExerciseSheet();
    });
    $('timer-toggle-btn').addEventListener('click', () => {
      const ex = state.activeExercise;
      if (!ex) return;
      haptic(12);
      if (state.timerRunning) {
        stopTimer();
        updateTimerUI();
      } else {
        if (state.timerRemaining <= 0) state.timerRemaining = ex.durationSeconds;
        state.timerRunning = true;
        updateTimerUI();
        state.timerInterval = setInterval(() => {
          state.timerRemaining = Math.max(0, state.timerRemaining - 1);
          if (state.timerRemaining === 0) {
            stopTimer();
            state.completedIds.add(ex.id);
            renderExercises();
            haptic(30);
            showToast('Drill complete! Nice consistency.');
          }
          updateTimerUI();
        }, 1000);
      }
    });
    $('timer-reset-btn').addEventListener('click', () => {
      if (!state.activeExercise) return;
      stopTimer();
      state.timerRemaining = state.activeExercise.durationSeconds;
      updateTimerUI();
    });
    $('sheet-complete-btn').addEventListener('click', () => {
      const ex = state.activeExercise;
      if (!ex) return;
      haptic(16);
      if (state.completedIds.has(ex.id)) {
        state.completedIds.delete(ex.id);
      } else {
        state.completedIds.add(ex.id);
        showToast('Drill complete! Nice consistency.');
      }
      renderExercises();
      updateTimerUI();
    });
    $('sheet-try-pad').addEventListener('click', () => {
      const mode = state.activeExercise ? state.activeExercise.recommendedMode : 'STRAIGHT';
      closeExerciseSheet();
      selectPracticeMode(mode);
      navigate('practice');
    });

    // Setup controls
    const fireSlider = $('fire-size-slider');
    fireSlider.value = String(state.prefs.fireButtonSize);
    $('fire-size-val').textContent = `${state.prefs.fireButtonSize}%`;
    fireSlider.addEventListener('input', () => {
      state.prefs.fireButtonSize = Number(fireSlider.value);
      $('fire-size-val').textContent = `${state.prefs.fireButtonSize}%`;
      updateFireButtonVisuals();
    });
    fireSlider.addEventListener('change', savePrefs);

    $('reset-preset-btn').addEventListener('click', () => {
      const preset = DATA.presets.find((p) => p.id === state.prefs.selectedPresetId) || DATA.presets[1];
      state.prefs.sensitivity = { ...preset.sensitivity };
      state.prefs.fireButtonSize = preset.fireButtonSize;
      savePrefs();
      renderSensitivitySliders();
      fireSlider.value = String(preset.fireButtonSize);
      $('fire-size-val').textContent = `${preset.fireButtonSize}%`;
      updateFireButtonVisuals();
      showToast('Sliders restored to selected preset.');
    });

    $('copy-setup-btn').addEventListener('click', async () => {
      const preset = DATA.presets.find((p) => p.id === state.prefs.selectedPresetId) || DATA.presets[1];
      const s = state.prefs.sensitivity;
      const summary = [
        `SHANVI HEADSHOT PANEL (${preset.label})`,
        `General: ${s.general}`,
        `Red Dot: ${s.redDot}`,
        `2x Scope: ${s.scope2x}`,
        `4x Scope: ${s.scope4x}`,
        `Sniper Scope: ${s.sniper}`,
        `Free Look: ${s.freeLook}`,
        `Fire Button Size: ${state.prefs.fireButtonSize}%`,
      ].join('\n');
      try {
        await navigator.clipboard.writeText(summary);
        showToast('Sensitivity reference copied to clipboard.');
      } catch {
        showToast('Copy unavailable in this browser context.');
      }
    });

    $('pref-training').addEventListener('change', (e) => setAutoAimEnabled(e.target.checked));
    $('pref-haptics').addEventListener('change', (e) => {
      state.prefs.hapticFeedbackEnabled = e.target.checked;
      savePrefs();
      syncToggleControls();
    });
    $('pref-ghost').addEventListener('change', (e) => {
      state.prefs.showGhostGuide = e.target.checked;
      savePrefs();
      syncToggleControls();
      drawPracticeCanvas();
    });

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        closeExerciseSheet();
        $('install-modal').classList.add('hidden');
      }
    });
  }

  // ---- Boot ----
  registerServiceWorker();
  syncToggleControls();
  renderExercises();
  renderTipFilters();
  renderTips();
  renderPracticeModes();
  renderPresets();
  renderSensitivitySliders();
  renderReticleControls();
  updateFireButtonVisuals();
  updateTelemetry();
  updateInstallUI();
  drawReticlePreview();
  initEvents();

  const initialHash = window.location.hash.replace('#', '');
  navigate(['panel', 'practice', 'setup'].includes(initialHash) ? initialHash : 'panel', false);
  window.requestAnimationFrame(strafeLoop);
})();
