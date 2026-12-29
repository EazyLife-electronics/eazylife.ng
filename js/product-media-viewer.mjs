// Public product-media renderer shared by the web shop.
const MODEL_VIEWER_URL = 'https://cdn.jsdelivr.net/npm/@google/model-viewer@4.0.0/dist/model-viewer.min.js';
const safeImageUrl = value => typeof value === 'string' && value.trim() && !/^javascript:/i.test(value);
const safeRemoteUrl = value => typeof value === 'string' && /^https:\/\//i.test(value);
const unique = values => [...new Set((values || []).filter(Boolean))];
function makePhotoViewer(stage, url) {
  const img = document.createElement('img');
  img.src = url; img.alt = 'Product photo'; img.draggable = false;
  img.style.cssText = 'width:100%;height:100%;object-fit:contain;touch-action:none;cursor:zoom-in;user-select:none';
  let scale = 1, x = 0, y = 0, drag = null, pinch = null;
  const pointers = new Map();
  const distance = (a, b) => Math.hypot(a.x - b.x, a.y - b.y);
  const apply = () => { img.style.transform = `translate(${x}px,${y}px) scale(${scale})`; img.style.cursor = scale > 1 ? 'grab' : 'zoom-in'; };
  const setScale = value => { scale = Math.max(1, Math.min(3, value)); if (scale === 1) x = y = 0; apply(); };
  img.addEventListener('dblclick', () => setScale(scale > 1 ? 1 : 2));
  img.addEventListener('wheel', e => { e.preventDefault(); setScale(scale + (e.deltaY < 0 ? .15 : -.15)); }, { passive: false });
  img.addEventListener('pointerdown', e => {
    pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    img.setPointerCapture(e.pointerId);
    if (pointers.size === 1) drag = { x: e.clientX, y: e.clientY, ox: x, oy: y };
    if (pointers.size === 2) {
      const [a, b] = [...pointers.values()];
      pinch = { distance: distance(a, b), scale };
      drag = null;
    }
  });
  img.addEventListener('pointermove', e => {
    if (!pointers.has(e.pointerId)) return;
    pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pointers.size >= 2 && pinch) {
      const [a, b] = [...pointers.values()];
      setScale(pinch.scale * distance(a, b) / Math.max(1, pinch.distance));
    } else if (scale > 1 && drag) {
      x = drag.ox + e.clientX - drag.x;
      y = drag.oy + e.clientY - drag.y;
      apply();
    }
  });
  const endPointer = e => {
    pointers.delete(e.pointerId);
    if (pointers.size < 2) pinch = null;
    if (!pointers.size) drag = null;
    else {
      const p = [...pointers.values()][0];
      drag = { x: p.x, y: p.y, ox: x, oy: y };
    }
  };
  img.addEventListener('pointerup', endPointer);
  img.addEventListener('pointercancel', endPointer);
  stage.replaceChildren(img);
  return { reset() { setScale(1); }, zoom(delta = .5) { setScale(scale + delta); } };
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
async function makeModelViewer(stage, url) {
  stage.textContent = 'Loading 3D model…';
  await import(MODEL_VIEWER_URL);
  const viewer = document.createElement('model-viewer');
  viewer.setAttribute('camera-controls',''); viewer.setAttribute('disable-pan','');
  viewer.setAttribute('touch-action','pan-y'); viewer.setAttribute('interaction-prompt','none');
  viewer.setAttribute('camera-orbit','0deg 70deg 105%');
  viewer.style.cssText = 'width:100%;height:100%;min-height:250px;background:transparent';
  viewer.src = url; stage.replaceChildren(viewer);
}
export async function mountProductMedia(root, variant) {
  if (!root || !variant) return;
  const images = unique([variant.image, ...(Array.isArray(variant.images) ? variant.images : [])]).filter(safeImageUrl);
  const spinUrl = safeRemoteUrl(variant.spinUrl) ? variant.spinUrl : '';
  const modelUrl = safeRemoteUrl(variant.modelUrl) ? variant.modelUrl : '';
  const items = [...images.map(url => ({ type:'photo', url })), ...(spinUrl ? [{type:'spin',url:spinUrl}] : []), ...(modelUrl ? [{type:'model',url:modelUrl}] : [])];
  if (!items.length) items.push({type:'placeholder',url:''});
  const key = items.map(x => x.type + ':' + x.url).join('|');
  if (root.dataset.mediaKey === key) return;
  root.dataset.mediaKey = key;
  root.replaceChildren();
  const stage = document.createElement('div');
  stage.className = 'w-full h-64 rounded-xl overflow-hidden bg-gray-50 dark:bg-[#1c2925] flex items-center justify-center relative';
  const tabs = document.createElement('div'); tabs.className = 'flex gap-2 overflow-x-auto py-2';
  const status = document.createElement('p'); status.className = 'text-[10px] text-gray-400'; status.textContent = items.length > 1 ? 'Select a photo, 360° or 3D view.' : '';
  const controls = document.createElement('div'); controls.className = 'flex gap-2';
  const controlButton = (label, action) => { const button = document.createElement('button'); button.type = 'button'; button.className = 'px-3 py-2 rounded-lg border border-gray-200 dark:border-[#2a3835] text-[11px] font-bold dark:text-gray-100'; button.textContent = label; button.addEventListener('click', action); controls.appendChild(button); };
  let photoControls = null;
  controlButton('Zoom +', () => photoControls?.zoom(.5));
  controlButton('Zoom −', () => photoControls?.zoom(-.5));
  controlButton('Reset zoom', () => photoControls?.reset());
  const select = async item => {
    tabs.querySelectorAll('button').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.key === item.type + ':' + item.url)));
    try {
      if (item.type === 'photo') { photoControls = makePhotoViewer(stage, item.url); controls.classList.remove('hidden'); status.textContent = 'Pinch or use the zoom controls. Drag to pan. Reset zoom to restore the photo.'; }
      else if (item.type === 'spin') { photoControls = null; controls.classList.add('hidden'); await makeSpinViewer(stage, item.url); status.textContent = 'Drag left or right to rotate the product.'; }
      else if (item.type === 'model') { photoControls = null; controls.classList.add('hidden'); await makeModelViewer(stage, item.url); status.textContent = 'Drag to rotate. Pinch or scroll to zoom.'; }
      else { photoControls = null; controls.classList.add('hidden'); stage.textContent = 'No product image available.'; status.textContent = ''; }
    } catch (error) { stage.textContent = error.message || 'This product media could not be loaded.'; }
  };
  items.forEach((item, index) => {
    const button = document.createElement('button'); button.type = 'button';
    button.dataset.key = item.type + ':' + item.url;
    button.className = 'shrink-0 px-3 py-2 rounded-lg border border-gray-200 dark:border-[#2a3835] text-[11px] font-bold dark:text-gray-100';
    button.textContent = item.type === 'photo' ? 'Photo ' + (index + 1) : item.type === 'spin' ? '360° view' : item.type === 'model' ? '3D view' : 'Image';
    button.addEventListener('click', () => select(item)); tabs.appendChild(button);
  });
  root.append(stage, tabs, controls, status);
  await select(items[0]);
}
