// Public product-media renderer shared by the web shop.
// Thumbnail strip, blurred backdrop, hand-tracked zoom and 3D controls, matching ÀtẹMart.
const safeImageUrl = value => typeof value === 'string' && value.trim() && !/^javascript:/i.test(value);
const safeRemoteUrl = value => typeof value === 'string' && /^https:\/\//i.test(value);
const unique = values => [...new Set((values || []).filter(Boolean))];
const HINT = matchMedia('(pointer:coarse)').matches ? 'Hold and move to zoom' : 'Click to zoom';

const CSS = `
.gal{--tint:#f1f5f3;--on:#0f766e}
.dark .gal{--tint:#1c2925}
.gal [hidden]{display:none!important}
.gal .main{position:relative;height:340px;border-radius:12px;overflow:hidden;isolation:isolate;background:var(--tint);display:grid;place-items:center;touch-action:pan-y;cursor:zoom-in;user-select:none;-webkit-user-select:none;-webkit-touch-callout:none}
@media(max-width:640px){.gal .main{height:min(86vw,380px)}}
.gal .main.stage{font-size:14px;cursor:auto;place-items:stretch;grid-template:minmax(0,1fr)/minmax(0,1fr)}
.gal .main.stage::after{display:none}
.gal .main .bk{position:absolute;left:-24px;top:-24px;width:calc(100% + 48px);height:calc(100% + 48px);max-width:none;object-fit:cover;filter:blur(22px) saturate(1.15);z-index:0;pointer-events:none}
.gal .main::after{content:"";position:absolute;inset:0;background:rgba(0,0,0,.08);z-index:1;pointer-events:none}
.gal .main .fg{position:absolute;inset:0;width:100%;height:100%;object-fit:contain;z-index:2;transform-origin:center;will-change:transform;pointer-events:none;-webkit-user-drag:none}
.gal .main.zoomed{cursor:zoom-out}
.gal .zoom-hint{position:absolute;left:50%;bottom:10px;transform:translateX(-50%);z-index:3;padding:4px 10px;border-radius:999px;background:rgba(15,25,17,.72);color:#fff;font-size:12px;white-space:nowrap;pointer-events:none;transition:opacity .3s}
.gal .main.seen .zoom-hint,.gal .main.zoomed .zoom-hint{opacity:0}
.gal .thumbs{display:flex;gap:8px;margin-top:8px;overflow-x:auto}
.gal .thumbs button{width:56px;height:56px;border:2px solid #9994;border-radius:8px;padding:0;background:var(--tint);overflow:hidden;flex:none;display:grid;place-content:center;color:var(--on);font-weight:800;line-height:1.1;font-size:10px}
.gal .thumbs button[aria-current="true"]{border-color:var(--on)}
.gal .thumbs img{width:52px;height:52px;object-fit:cover}
.gal .thumbs b{font-size:25px}
`;

function createViewer(box) {
  const fg = box.querySelector(".fg"), bk = box.querySelector(".bk");
  const ease = matchMedia("(prefers-reduced-motion:reduce)").matches ? 1 : .2;
  const offs = [];
  let g = null, zoomed = false, held = false, timer = 0, raf = 0, sx = 0, sy = 0;
  let cs = 1, ts = 1, cx = .5, cy = .5, tx = .5, ty = .5;
  const clamp = v => Math.max(0, Math.min(1, v));

  function measure() {                       // size of the photo as it sits in the window, and the zoom level to use
    const W = box.clientWidth, H = box.clientHeight, nw = fg.naturalWidth || W, nh = fg.naturalHeight || H;
    const f = Math.min(W / nw, H / nh), w = nw * f, h = nh * f;
    g = { W, H, w, h, s: Math.min(5, Math.max(2.2, 1.25 * Math.max(W / w, H / h))) };
  }
  function paint() {
    if (!g) return;
    const rx = Math.max(0, g.w * cs - g.W), ry = Math.max(0, g.h * cs - g.H);
    fg.style.transform = `translate3d(${(.5 - cx) * rx}px,${(.5 - cy) * ry}px,0) scale(${cs})`;
  }
  function tick() {
    cs += (ts - cs) * ease; cx += (tx - cx) * ease; cy += (ty - cy) * ease;
    if (Math.abs(ts - cs) < .002 && Math.abs(tx - cx) < .001 && Math.abs(ty - cy) < .001) { cs = ts; cx = tx; cy = ty; raf = 0; }
    else raf = requestAnimationFrame(tick);
    paint();
  }
  const run = () => { if (!raf) raf = requestAnimationFrame(tick); };
  function pos(x, y) {                       // 8% dead zone at each edge so the edges are easy to reach
    const r = box.getBoundingClientRect();
    tx = clamp(((x - r.left) / r.width - .08) / .84);
    ty = clamp(((y - r.top) / r.height - .08) / .84);
  }
  function zoomIn(x, y) {
    measure(); zoomed = true; ts = g.s;
    if (x == null) { tx = ty = .5; } else pos(x, y);
    box.classList.add("zoomed", "seen"); run();
  }
  function zoomOut() { zoomed = false; ts = 1; tx = ty = .5; box.classList.remove("zoomed"); run(); }
  const on = (ev, fn, o) => { box.addEventListener(ev, fn, o); offs.push(() => box.removeEventListener(ev, fn, o)); };

  // Mouse: click to zoom, move to pan, click again or leave to zoom out
  on("pointerdown", e => { if (e.pointerType !== "mouse" || e.button !== 0) return; zoomed ? zoomOut() : zoomIn(e.clientX, e.clientY); });
  on("pointermove", e => { if (e.pointerType === "mouse" && zoomed) { pos(e.clientX, e.clientY); run(); } });
  on("pointerleave", e => { if (e.pointerType === "mouse" && zoomed) zoomOut(); });
  // Touch: hold to zoom, slide to pan, lift to zoom out. A quick swipe still scrolls the page.
  on("touchstart", e => {
    clearTimeout(timer);
    if (e.touches.length !== 1) return;
    sx = e.touches[0].clientX; sy = e.touches[0].clientY;
    timer = setTimeout(() => { held = true; zoomIn(sx, sy); }, 350);
  }, { passive: true });
  on("touchmove", e => {
    const t = e.touches[0];
    if (!held) { if (Math.hypot(t.clientX - sx, t.clientY - sy) > 8) clearTimeout(timer); return; }
    if (e.cancelable) e.preventDefault();
    pos(t.clientX, t.clientY); run();
  }, { passive: false });
  const end = () => { clearTimeout(timer); if (held) { held = false; zoomOut(); } };
  on("touchend", end); on("touchcancel", end);
  // Keyboard: Enter or Space toggles, arrow keys pan
  on("keydown", e => {
    if (e.key === "Enter" || e.key === " ") { e.preventDefault(); zoomed ? zoomOut() : zoomIn(); }
    else if (zoomed && e.key.startsWith("Arrow")) {
      e.preventDefault();
      if (e.key === "ArrowLeft") tx = clamp(tx - .12); if (e.key === "ArrowRight") tx = clamp(tx + .12);
      if (e.key === "ArrowUp") ty = clamp(ty - .12); if (e.key === "ArrowDown") ty = clamp(ty + .12);
      run();
    }
  });
  on("blur", () => { if (zoomed) zoomOut(); });
  on("contextmenu", e => e.preventDefault());

  fg.addEventListener("load", () => { measure(); paint(); });
  if (fg.complete) measure();
  const ro = new ResizeObserver(() => { measure(); if (zoomed) ts = g.s; paint(); });
  ro.observe(box);
  const hintTimer = setTimeout(() => box.classList.add("seen"), 4000);

  return {
    setImage(src, alt) {
      zoomOut(); cs = 1; cx = cy = .5; paint();
      fg.alt = alt || ""; fg.src = src; bk.src = src;
    },
    destroy() { offs.forEach(f => f()); cancelAnimationFrame(raf); clearTimeout(timer); clearTimeout(hintTimer); ro.disconnect(); }
  };
}

async function makeSpinViewer(stage, url) {
  stage.textContent = 'Loading 360° view…';
  const response = await fetch(url); if (!response.ok) throw new Error('360° media unavailable');
  const data = await response.json(), rows = data.rows;
  const count = Number(data.frameCount) || 36;
  if (!Array.isArray(rows) || !rows.length || rows.length > 3 || !rows.every(row => Array.isArray(row) && row.length === count && row.every(x => typeof x === 'string' && x.startsWith('data:image/')))) throw new Error('Invalid 360° media');
  const img = new Image(); img.alt = '360° product view. Drag horizontally to rotate.'; img.draggable = false;
  img.style.cssText = 'width:100%;height:100%;object-fit:contain;touch-action:none;cursor:grab';
  let frame = 0, row = 0, pointer = null;
  const render = () => { img.src = rows[row][frame]; };
  img.addEventListener('pointerdown', e => { pointer = { x: e.clientX, y: e.clientY }; img.setPointerCapture(e.pointerId); });
  img.addEventListener('pointermove', e => {
    if (!pointer) return;
    const dx = Math.trunc((e.clientX-pointer.x)/7), dy = Math.trunc((e.clientY-pointer.y)/28);
    if (dx) { frame = (frame + dx % count + count) % count; pointer.x = e.clientX; render(); }
    if (dy && rows.length > 1) { row = Math.max(0, Math.min(rows.length-1, row + dy)); pointer.y = e.clientY; render(); }
  });
  img.addEventListener('pointerup', () => { pointer = null; });
  stage.replaceChildren(img); render();
}
// 3D product viewer with limited zoom and pan, so the product always stays in view
const LIB = "https://cdn.jsdelivr.net/npm/@google/model-viewer@4.0.0/dist/model-viewer.min.js";

async function mountModel(stage, url) {
  stage.textContent = "Loading 3D view…";
  try { await import(LIB); } catch (_) { stage.textContent = "Could not load the 3D viewer. Check your connection."; delete stage.dataset.loaded; return; }

  const mv = document.createElement("model-viewer");
  const attrs = {
    "camera-controls": "", "disable-pan": "", "touch-action": "pan-y", "interaction-prompt": "none",
    "camera-orbit": "0deg 70deg 105%", "min-camera-orbit": "auto 0deg 105%", "max-camera-orbit": "auto 95deg 105%",
    "field-of-view": "30deg", "min-field-of-view": "18deg", "max-field-of-view": "36deg"
  };
  Object.entries(attrs).forEach(([k, v]) => mv.setAttribute(k, v));
  mv.style.cssText = "width:100%;height:100%;min-height:0";

  const bar = document.createElement("div");
  bar.style.cssText = "display:flex;flex-wrap:wrap;gap:4px;justify-content:center;padding:6px";
  let pan = [0, 0];
  const clamp = (n) => Math.max(-0.25, Math.min(0.25, n));   // share of the product size

  function move(dx, dy) {
    pan = [clamp(pan[0] + dx), clamp(pan[1] + dy)];
    const c = mv.getBoundingBoxCenter(), s = mv.getDimensions(), o = mv.getCameraOrbit();
    const size = Math.max(s.x, s.y, s.z);
    mv.cameraTarget = `${c.x - pan[0] * size * Math.cos(o.theta)}m ${c.y - pan[1] * size}m ${c.z + pan[0] * size * Math.sin(o.theta)}m`;
  }
  async function view(theta, phi) {
    const o = mv.getCameraOrbit();
    mv.cameraOrbit = `${o.theta}rad ${o.phi}rad 105%`;
    await mv.updateComplete;
    mv.cameraOrbit = `${theta}deg ${phi}deg 105%`;
  }
  const button = (label, name, action) => {
    const b = document.createElement("button");
    b.type = "button"; b.textContent = label; b.setAttribute("aria-label", name);
    b.style.cssText = "min-width:38px;padding:6px 8px;font-size:13px;line-height:1.2;border:1px solid #9996;border-radius:8px;background:#fff;color:#123;font-weight:700;width:auto;margin:0";
    b.onclick = (e) => { e.stopPropagation(); action(); };
    bar.append(b);
  };
  button("Front", "Front view", () => view(0, 70));
  button("Side", "Side view", () => view(90, 70));
  button("Back", "Back view", () => view(180, 70));
  button("Top", "Top view", () => view(0, 0));
  button("+", "Zoom in", () => mv.zoom(3));
  button("−", "Zoom out", () => mv.zoom(-3));
  button("←", "Move left", () => move(-0.08, 0));
  button("→", "Move right", () => move(0.08, 0));
  button("↑", "Move up", () => move(0, 0.08));
  button("↓", "Move down", () => move(0, -0.08));
  button("Reset", "Reset view", () => { pan = [0, 0]; mv.cameraTarget = "auto auto auto"; mv.fieldOfView = "30deg"; view(0, 70); });

  const wrap = document.createElement("div");
  wrap.style.cssText = "width:100%;height:100%;min-height:0;display:grid;grid-template-rows:minmax(0,1fr) auto;font-size:13px;line-height:1.2";
  wrap.append(mv, bar);
  mv.addEventListener("error", () => { stage.textContent = "This 3D file could not be opened."; delete stage.dataset.loaded; });
  mv.src = url;
  stage.replaceChildren(wrap);
}


export async function mountProductMedia(root, variant) {
  if (!root || !variant) return;
  const images = unique([variant.image, ...(Array.isArray(variant.images) ? variant.images : [])]).filter(safeImageUrl);
  const spinUrl = safeRemoteUrl(variant.spinUrl) ? variant.spinUrl : '';
  const modelUrl = safeRemoteUrl(variant.modelUrl) ? variant.modelUrl : '';
  const key = [...images, spinUrl, modelUrl].join('|');
  if (root.dataset.mediaKey === key) return;
  root.dataset.mediaKey = key;
  root._zoom?.destroy(); root._zoom = null;
  if (!document.getElementById('pm-media-css')) {
    const style = document.createElement('style'); style.id = 'pm-media-css'; style.textContent = CSS; document.head.append(style);
  }
  const el = (tag, className) => Object.assign(document.createElement(tag), { className });
  const gal = el('div', 'gal'), main = el('div', 'main'), thumbs = el('div', 'thumbs');
  const bk = el('img', 'bk'), fg = el('img', 'fg'), hint = el('span', 'zoom-hint');
  bk.alt = ''; fg.alt = 'Product photo'; fg.draggable = false; hint.textContent = HINT;
  const spinStage = el('div', 'main stage'), modelStage = el('div', 'main stage');
  spinStage.hidden = modelStage.hidden = true;
  if (images.length) { bk.src = fg.src = images[0]; main.tabIndex = 0; main.append(bk, fg, hint); }
  else { main.textContent = 'No product image available.'; main.hidden = Boolean(spinUrl || modelUrl); }
  gal.append(main, spinStage, modelStage);

  const show = (stage, button) => {
    [main, spinStage, modelStage].forEach(s => { s.hidden = s !== stage; });
    [...thumbs.children].forEach(b => b.setAttribute('aria-current', String(b === button)));
  };
  const addThumb = (label, html, action) => {
    const button = el('button', ''); button.type = 'button';
    button.setAttribute('aria-label', label); button.setAttribute('aria-current', 'false');
    button.innerHTML = html; button.onclick = () => action(button); thumbs.append(button);
    return button;
  };
  images.forEach((url, i) => {
    const button = addThumb(`Photo ${i + 1}`, '<img alt="">', b => { show(main, b); root._zoom?.setImage(url, 'Product photo'); });
    button.firstChild.src = url;
  });
  if (spinUrl) addThumb('360 degree view', '<b>↻</b>360°', b => {
    show(spinStage, b);
    if (spinStage.dataset.loaded) return;
    spinStage.dataset.loaded = '1';
    makeSpinViewer(spinStage, spinUrl).catch(() => { spinStage.textContent = 'The 360° view could not load.'; delete spinStage.dataset.loaded; });
  });
  if (modelUrl) addThumb('3D view', '<b>◈</b>3D', b => {
    show(modelStage, b);
    if (modelStage.dataset.loaded) return;
    modelStage.dataset.loaded = '1'; mountModel(modelStage, modelUrl);
  });
  if (thumbs.children.length > 1) gal.append(thumbs);
  root.replaceChildren(gal);
  if (images.length) root._zoom = createViewer(main);
  if (images.length) thumbs.children[0].setAttribute('aria-current', 'true');
  else thumbs.children[0]?.click();
}
