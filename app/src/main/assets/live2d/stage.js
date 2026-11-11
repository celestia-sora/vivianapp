/**
 * Live2D stage — mirrors the web vivian stage: transparent Pixi scene with
 * drag-to-move, pinch-to-zoom, double-tap reset and additive expression
 * blending on top of pixi-live2d-display (Cubism 4).
 */
window.addEventListener('DOMContentLoaded', function () {
  'use strict';

  const Bridge = window.VivianStage || {
    onReady: function () {},
    onError: function (message) { console.error(message); },
    onStageInit: function () {},
  };

  if (window.PIXI && PIXI.live2d && PIXI.live2d.Live2DModel && PIXI.live2d.Live2DModel.registerTicker) {
    PIXI.live2d.Live2DModel.registerTicker(PIXI.Ticker);
  }

  const app = new PIXI.Application({
    backgroundAlpha: 0,
    antialias: true,
    resizeTo: window,
    autoDensity: true,
    resolution: Math.min(window.devicePixelRatio || 1, 2),
    sharedTicker: true,
    preserveDrawingBuffer: true,
  });
  app.view.style.position = 'absolute';
  app.view.style.top = '0';
  app.view.style.left = '0';
  app.view.style.width = '100%';
  app.view.style.height = '100%';
  document.body.appendChild(app.view);

  let model = null;
  let manifestUrl = null;
  let moved = false; // true once the user drags/zooms away from the fitted pose

  // ---- additive expression blending ----------------------------------

  const expressionCache = new Map(); // name -> [{id, value, blend}]
  const merged = new Map();          // id -> {blend, value, base, rest}
  let mergeGeneration = 0;           // bumped while loading to drop races

  async function loadExpression(name) {
    if (expressionCache.has(name)) return expressionCache.get(name);
    let target = encodeURIComponent(name) + '.exp3.json';
    if (model && model.internalModel && model.internalModel.settings && Array.isArray(model.internalModel.settings.expressions)) {
      const match = model.internalModel.settings.expressions.find(function (e) {
        return (e.name || e.Name) === name;
      });
      if (match && (match.file || match.File)) {
        target = match.file || match.File;
      }
    }
    const response = await fetch(new URL(target, manifestUrl));
    if (!response.ok) throw new Error('missing expression ' + name);
    const json = await response.json();
    const list = (json.Parameters || []).map(function (entry) {
      const id = entry.Id || entry.id;
      return {
        id: id,
        value: typeof entry.Value === 'number' ? entry.Value : 0,
        blend: sanitizeBlend(entry.Blend || entry.Type),
      };
    }).filter(function (entry) { return entry.id; });
    expressionCache.set(name, list);
    return list;
  }

  function sanitizeBlend(raw) {
    const text = String(raw || 'Add').trim().toLowerCase();
    if (text.toLowerCase() === 'multiply') return 'Multiply';
    if (text.toLowerCase() === 'overwrite') return 'Overwrite';
    return 'Add';
  }

  function applyParams() {
    if (!model || merged.size === 0) return;
    const core = model.internalModel.coreModel;
    try {
      merged.forEach(function (state) {
        if (state.base === null) {
          // First frame after (re)planning: capture the untouched value so
          // Add/Multiply never double-apply on top of themselves.
          try { state.base = core.getParameterValueById(state.home); }
          catch (_error) { state.base = 0; }
        }
        const out = state.blend === 'Overwrite' ? state.value
          : state.blend === 'Multiply' ? state.base * state.value
          : state.base + state.value;
        core.setParameterValueById(state.home, out);
      });
    } catch (_error) {
      // Parameters the core does not know are ignored; other ids keep going.
    }
  }

  // The renderer applies the merged params only where motions leave them
  // alone, so this runs after the model update loop with the lowest
  // priority: values persist into the next rendered frame.
  let tickerBound = false;
  let mouthTarget = 0;
  let mouthCurrent = 0;
  function animateMouth(delta) {
    if (!model) return;
    const core = model.internalModel && model.internalModel.coreModel;
    if (!core) return;
    const frameSeconds = (delta || 1) / 60;
    const attack = 1 - Math.exp(-frameSeconds / 0.045);
    const release = 1 - Math.exp(-frameSeconds / 0.11);
    mouthCurrent += (mouthTarget - mouthCurrent) * (mouthTarget > mouthCurrent ? attack : release);
    const open = Math.min(0.9, Math.pow(Math.max(0, mouthCurrent), 0.72) * 0.95);
    try {
      core.setParameterValueById('ParamMouthOpenY', open);
      try { core.setParameterValueById('ParamMouthForm', (open - 0.5) * 0.18); } catch (_error) {}
    } catch (_error) {}
  }
  function bindTicker() {
    if (tickerBound) return;
    PIXI.Ticker.shared.add(applyParams, undefined, PIXI.UPDATE_PRIORITY.UTILITY);
    PIXI.Ticker.shared.add(animateMouth, undefined, PIXI.UPDATE_PRIORITY.UTILITY - 1);
    tickerBound = true;
  }

  function clearBiases() {
    if (!model) return;
    const core = model.internalModel.coreModel;
    merged.forEach(function (state, id) {
      // Remove a finished additive/multiply bias once, right away.
      if (state.base !== null) {
        try { core.setParameterValueById(id, state.base); } catch (_error) { /* ok */ }
      }
    });
  }

  async function setExpressions(names) {
    mergeGeneration += 1;
    const generation = mergeGeneration;
    const want = Array.from(names).slice(0, 40);
    const plan = [];

    for (const name of want) {
      try {
        const list = await loadExpression(name);
        list.forEach(function (param) { plan.push(param); });
      } catch (_error) {
        // Unknown names are skipped — the device cache may hold fewer files
        // than the cloud pack advertises.
      }
    }
    if (generation !== mergeGeneration) return; // superseded while loading

    clearBiases();

    const next = new Map();
    plan.forEach(function (param) { next.set(param.id, param); });
    const removed = [];
    merged.forEach(function (state, id) {
      if (!next.has(id)) removed.push(state);
    });
    removed.forEach(function (state) {
      if (state.base !== null && model) {
        try { model.internalModel.coreModel.setParameterValueById(state.home, state.base); }
        catch (_error) { /* ok */ }
      }
    });

    merged.clear();
    next.forEach(function (param, id) {
      merged.set(id, {
        home: id,
        blend: param.blend,
        value: param.value,
        base: null,
      });
    });
  }

  // ---- vivianlabs model-wind physics ---------------------------------

  const clamp = (value) => Math.max(-1, Math.min(1, value));
  const WIND_STRENGTH = 0.5;

  function attachModelWind(canvas, internalModel) {
    if (!internalModel) return function () {};
    const now = () => performance.now();
    let physicsWind = null;
    try {
      if (internalModel.physics && internalModel.physics.getOption) {
        physicsWind = internalModel.physics.getOption().wind;
      }
    } catch (_e) {}
    const originalWind = physicsWind ? { x: physicsWind.x, y: physicsWind.y } : undefined;

    let parameters = null;
    try {
      parameters = internalModel.coreModel.getModel().parameters;
    } catch (_e) {}

    const fallbackHair = (physicsWind || !parameters) ? [] : ['ParamHairFront', 'ParamHairSide', 'ParamHairBack', 'ParamHairFluffy']
      .map((id) => parameters.ids.indexOf(id)).filter((index) => index >= 0);
    const bodyRoll = parameters ? parameters.ids.indexOf('ParamBodyAngleZ') : -1;

    let previousPointer = undefined;
    let previousUpdate = now();
    let targetX = 0;
    let targetY = 0;
    let forceX = 0;
    let forceY = 0;

    const rememberPointer = (event) => {
      if (event.isPrimary === false) return;
      previousPointer = { id: event.pointerId, x: event.clientX, y: event.clientY, at: now() };
    };

    const movePointer = (event) => {
      if (event.isPrimary === false) return;
      const at = now();
      if (previousPointer && previousPointer.id === event.pointerId) {
        const elapsed = Math.max(16, at - previousPointer.at);
        const dx = event.clientX - previousPointer.x;
        const dy = previousPointer.y - event.clientY;
        if (dx || dy) {
          targetX = clamp(dx / elapsed * 0.9);
          targetY = clamp(dy / elapsed * 0.9);
        }
      }
      previousPointer = { id: event.pointerId, x: event.clientX, y: event.clientY, at: at };
    };

    const endPointer = (event) => {
      if (previousPointer && previousPointer.id === event.pointerId) previousPointer = undefined;
    };

    const updateWind = () => {
      const at = now();
      const dt = Math.max(0, at - previousUpdate) / 1000;
      previousUpdate = at;
      targetX *= Math.exp(-dt / 0.65);
      targetY *= Math.exp(-dt / 0.65);
      const blend = 1 - Math.exp(-dt / 0.1);
      forceX += (targetX - forceX) * blend;
      forceY += (targetY - forceY) * blend;
      if (Math.abs(forceX) < 0.001 && Math.abs(targetX) < 0.001) forceX = targetX = 0;
      if (Math.abs(forceY) < 0.001 && Math.abs(targetY) < 0.001) forceY = targetY = 0;

      if (physicsWind && originalWind) {
        const flutter = 0.92 + 0.08 * Math.sin(at / 140);
        physicsWind.x = originalWind.x - forceX * 0.55 * WIND_STRENGTH * flutter;
        physicsWind.y = originalWind.y + forceY * 0.2 * WIND_STRENGTH * flutter;
      }
    };

    const applySway = () => {
      if (!parameters) return;
      try {
        if (bodyRoll >= 0) {
          internalModel.coreModel.addParameterValueByIndex(
            bodyRoll,
            -forceX * (parameters.maximumValues[bodyRoll] - parameters.minimumValues[bodyRoll]) * 0.04 * WIND_STRENGTH
          );
        }
        for (const index of fallbackHair) {
          internalModel.coreModel.addParameterValueByIndex(
            index,
            -forceX * (parameters.maximumValues[index] - parameters.minimumValues[index]) * 0.18 * WIND_STRENGTH
          );
        }
      } catch (_e) {}
    };

    canvas.addEventListener('pointerenter', rememberPointer, { passive: true });
    canvas.addEventListener('pointerdown', rememberPointer, { passive: true });
    canvas.addEventListener('pointermove', movePointer, { passive: true });
    canvas.addEventListener('pointerleave', endPointer, { passive: true });
    canvas.addEventListener('pointerup', endPointer, { passive: true });
    canvas.addEventListener('pointercancel', endPointer, { passive: true });

    internalModel.on('beforeMotionUpdate', updateWind);
    internalModel.on('beforeModelUpdate', applySway);

    return function cleanup() {
      canvas.removeEventListener('pointerenter', rememberPointer);
      canvas.removeEventListener('pointerdown', rememberPointer);
      canvas.removeEventListener('pointermove', movePointer);
      canvas.removeEventListener('pointerleave', endPointer);
      canvas.removeEventListener('pointerup', endPointer);
      canvas.removeEventListener('pointercancel', endPointer);
      try {
        internalModel.off('beforeMotionUpdate', updateWind);
        internalModel.off('beforeModelUpdate', applySway);
      } catch (_e) {}
      if (physicsWind && originalWind) {
        physicsWind.x = originalWind.x;
        physicsWind.y = originalWind.y;
      }
    };
  }

  // ---- model fitting + gestures --------------------------------------

  let baseScale = 1;
  let detachWind = null;

  function fit(keepUserPose) {
    if (!model) return;
    if (keepUserPose && moved) return;
    const width = app.renderer.screen.width;
    const height = app.renderer.screen.height;
    if (width <= 0 || height <= 0) return;
    moved = false;
    const bounds = model.getLocalBounds();
    const bw = Math.max(1, bounds.width);
    const bh = Math.max(1, bounds.height);
    baseScale = Math.min(
      (width * (width > height ? 0.43 : 0.88)) / bw,
      ((height - Math.min(124, height * 0.15)) * 0.88) / bh
    );
    model.scale.set(baseScale);
    model.anchor.set(0, 0);
    model.pivot.set(bounds.x + bw / 2, bounds.y + bh);
    model.x = width / 2;
    model.y = height * 0.98;
  }

  const gesture = {
    pointers: new Map(),
    taps: 0,
    tapTimer: null,
    dragStart: null,
    pinchStart: null,
  };

  app.view.addEventListener('pointerdown', function (event) {
    gesture.pointers.set(event.pointerId, { x: event.clientX, y: event.clientY });

    if (gesture.pointers.size === 1) {
      gesture.dragStart = { x: event.clientX, y: event.clientY, mx: model ? model.x : 0, my: model ? model.y : 0 };
      gesture.taps += 1;
      if (gesture.taps === 2) {
        gesture.taps = 0;
        moved = false;
        fit(false);
        return;
      }
      clearTimeout(gesture.tapTimer);
      gesture.tapTimer = setTimeout(function () { gesture.taps = 0; }, 320);
    } else if (gesture.pointers.size === 2 && model) {
      const pair = Array.from(gesture.pointers.values());
      const dist = Math.hypot(pair[0].x - pair[1].x, pair[0].y - pair[1].y) || 1;
      const midX = (pair[0].x + pair[1].x) / 2;
      const midY = (pair[0].y + pair[1].y) / 2;
      gesture.pinchStart = {
        distance: dist,
        scale: model.scale.x,
        midX: midX,
        midY: midY,
        modelX: model.x,
        modelY: model.y,
      };
    }
  });

  app.view.addEventListener('pointermove', function (event) {
    const point = gesture.pointers.get(event.pointerId);
    if (!point || !model) return;

    if (gesture.pointers.size === 1 && gesture.dragStart) {
      const dx = event.clientX - gesture.dragStart.x;
      const dy = event.clientY - gesture.dragStart.y;
      model.x = gesture.dragStart.mx + dx;
      model.y = gesture.dragStart.my + dy;
      moved = true;
    } else if (gesture.pointers.size >= 2 && gesture.pinchStart) {
      const pair = Array.from(gesture.pointers.values());
      const dist = Math.hypot(pair[0].x - pair[1].x, pair[0].y - pair[1].y) || 1;
      const midX = (pair[0].x + pair[1].x) / 2;
      const midY = (pair[0].y + pair[1].y) / 2;
      const factor = dist / gesture.pinchStart.distance;
      // Defined bounds: down to 40% fitted size, up to 2.8x fitted size (never culls/disappears)
      const minScale = baseScale * 0.4;
      const maxScale = baseScale * 2.8;
      const newScale = Math.max(minScale, Math.min(maxScale, gesture.pinchStart.scale * factor));
      model.scale.set(newScale);
      model.x = gesture.pinchStart.modelX + (midX - gesture.pinchStart.midX);
      model.y = gesture.pinchStart.modelY + (midY - gesture.pinchStart.midY);
      moved = true;
    }

    point.x = event.clientX;
    point.y = event.clientY;
  });

  function releasePointer(event) {
    gesture.pointers.delete(event.pointerId);
    if (gesture.pointers.size < 2) {
      gesture.pinchStart = null;
    }
    if (gesture.pointers.size === 1 && model) {
      const remaining = Array.from(gesture.pointers.values())[0];
      gesture.dragStart = { x: remaining.x, y: remaining.y, mx: model.x, my: model.y };
    } else if (gesture.pointers.size === 0) {
      gesture.dragStart = null;
    }
  }
  app.view.addEventListener('pointerup', releasePointer);
  app.view.addEventListener('pointercancel', releasePointer);
  app.view.addEventListener('pointerleave', releasePointer);

  function onResize() {
    fit(true);
  }
  window.addEventListener('resize', onResize);
  app.renderer.on('resize', onResize);
  if (typeof ResizeObserver !== 'undefined') {
    const ro = new ResizeObserver(function () {
      const w = window.innerWidth || document.documentElement.clientWidth || document.body.clientWidth;
      const h = window.innerHeight || document.documentElement.clientHeight || document.body.clientHeight;
      if (w > 0 && h > 0) {
        app.renderer.resize(w, h);
        fit(true);
      }
    });
    ro.observe(document.body);
  }

  // ---- bridge --------------------------------------------------------

  function captureSnapshot() {
    if (!model) return;
    try {
      app.renderer.render(app.stage);
      const bounds = model.getBounds();
      const res = app.renderer.resolution || 1;
      console.log('SNAPSHOT_BOUNDS', bounds.x, bounds.y, bounds.width, bounds.height, 'res:', res, 'view:', app.view.width, app.view.height);

      const canvas = document.createElement('canvas');
      const w = 320;
      const h = 340;
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext('2d');
      if (!ctx) return;

      const grad = ctx.createLinearGradient(0, 0, 0, h);
      grad.addColorStop(0, '#E6DEFF');
      grad.addColorStop(0.5, '#C9B4E3');
      grad.addColorStop(1, '#8E7CC0');
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      // Model head & bust crop taking resolution into account
      const cropW = bounds.width;
      const cropH = cropW * (h / w);
      const sx = bounds.x * res;
      const sy = bounds.y * res;
      const sw = cropW * res;
      const sh = cropH * res;

      ctx.drawImage(app.view, sx, sy, sw, sh, 0, 0, w, h);
      const dataUrl = canvas.toDataURL('image/jpeg', 0.88);
      if (dataUrl && Bridge.onSnapshot) {
        Bridge.onSnapshot(dataUrl);
      }
    } catch (_error) {
      console.warn('captureSnapshot error', _error);
    }
  }

  async function load(url) {
    manifestUrl = url;
    try {
      if (model) {
        clearBiases();
        merged.clear();
        app.stage.removeChild(model);
        if (detachWind) { detachWind(); detachWind = null; }
        model.destroy();
        model = null;
      }
      if (!url) return;
      bindTicker();
      model = await PIXI.live2d.Live2DModel.from(manifestUrl, {
        autoInteract: false,
        autoUpdate: true,
      });
      if (model.textures) {
        for (const texture of model.textures) {
          if (texture && texture.baseTexture) {
            texture.baseTexture.mipmap = PIXI.MIPMAP_MODES.OFF;
            texture.baseTexture.wrapMode = PIXI.WRAP_MODES.CLAMP;
          }
        }
      }
      app.stage.addChild(model);
      detachWind = attachModelWind(app.view, model.internalModel);
      fit(false);
      Bridge.onReady(model.width, model.height);
      setTimeout(captureSnapshot, 400);
    } catch (error) {
      Bridge.onError(String((error && error.message) || error));
    }
  }

  window.stage = {
    load: load,
    setMouthLevel: function (value) { mouthTarget = Math.max(0, Math.min(1, Number(value) || 0)); },
    setExpressions: async function (jsonNames) {
      await setExpressions(JSON.parse(jsonNames));
    },
    reset: function () {
      moved = false;
      fit(false);
    },
    fit: function () {
      fit(false);
    },
    captureSnapshot: captureSnapshot,
  };

  if (Bridge.onStageInit) {
    Bridge.onStageInit();
  }
});
