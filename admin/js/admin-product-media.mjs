import { initFirebase } from '../../js/firebase.mjs';
import { makeSpin } from './admin-product-spin.mjs';

const WORKER = 'https://eazylife-media.damzyeazy.workers.dev';
const UPLOAD = 'https://upload.imagekit.io/api/v1/files/upload';
const { auth } = initFirebase();

const $ = id => document.getElementById(id);
const safeName = value => String(value || 'product').normalize('NFKD').replace(/[^a-zA-Z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 60) || 'product';

async function currentAdmin() {
  // Do not depend on the asynchronous onAuthStateChanged callback having fired
  // by the time a user selects a file immediately after signing in.
  if (typeof auth.authStateReady === 'function') await auth.authStateReady();
  const user = auth.currentUser;
  if (!user) throw new Error('Sign in as an approved administrator before uploading product media.');
  return user;
}

async function uploadAsset(file, fileName, folder = '/eazylife/products') {
  const user = await currentAdmin();
  const token = await user.getIdToken();
  const authResponse = await fetch(WORKER + '/auth', { headers: { Authorization: 'Bearer ' + token } });
  const credentials = await authResponse.json().catch(() => ({}));
  if (!authResponse.ok) throw new Error(credentials.error || 'Could not authorize the media upload (' + authResponse.status + ').');
  if (!credentials.token || !credentials.signature || !credentials.expire || !credentials.publicKey) {
    throw new Error('The media service returned incomplete upload credentials.');
  }

  const form = new FormData();
  form.append('file', file, fileName);
  form.append('fileName', fileName);
  form.append('folder', folder);
  form.append('publicKey', credentials.publicKey);
  form.append('token', credentials.token);
  form.append('expire', String(credentials.expire));
  form.append('signature', credentials.signature);
  form.append('useUniqueFileName', 'true');

  const response = await fetch(UPLOAD, { method: 'POST', body: form });
  const result = await response.json().catch(() => ({}));
  if (!response.ok || !result.url) throw new Error(result.message || result.error || 'ImageKit upload failed (' + response.status + ').');
  return result.url;
}

function setBusy(button, busy, busyText, idleText) {
  button.disabled = busy;
  button.textContent = busy ? busyText : idleText;
}

const VARIANT_MODEL_VIEWER_LIB = 'https://cdn.jsdelivr.net/npm/@google/model-viewer@4.0.0/dist/model-viewer.min.js';
let variantModelViewerReady = null;
const variantSpinPreviewCache = new Map();

function parseGalleryUrls(value) {
  return [...new Set(String(value || '').split(/(?:\r\n|\r|\n|\\n)+/).map(item => item.trim()).filter(Boolean))];
}

function previewImageUrl(url) {
  const value = String(url || '').trim();
  if (!value) return '';
  return /^https?:\/\//i.test(value) || value.startsWith('data:') || value.startsWith('blob:') ? value : '../' + value.replace(/^\/+/, '');
}

function renderVariantGalleryPreview(rowId) {
  const field = $('v' + rowId + '_images');
  const host = $('v' + rowId + '_galleryPreview');
  if (!field || !host) return;
  const urls = parseGalleryUrls(field.value);
  host.replaceChildren();
  if (!urls.length) {
    host.classList.add('hidden');
    return;
  }
  host.classList.remove('hidden');
  urls.forEach((url, index) => {
    const tile = document.createElement('button');
    tile.type = 'button';
    tile.className = 'relative h-20 w-20 overflow-hidden rounded-lg border-2 bg-white text-left transition focus:outline-none focus:ring-2 focus:ring-teal-500 ' + (index === 0 ? 'border-teal-600 ring-1 ring-teal-200' : 'border-gray-200 hover:border-teal-400');
    tile.title = index === 0 ? 'Main photo. Click another photo to make it the main photo.' : 'Click to make this the main photo and move it to the first position.';
    tile.setAttribute('aria-label', index === 0 ? 'Main product photo, position 1' : 'Make product photo ' + (index + 1) + ' the main photo');
    tile.setAttribute('aria-pressed', index === 0 ? 'true' : 'false');
    const image = document.createElement('img');
    image.src = previewImageUrl(url);
    image.alt = 'Product photo ' + (index + 1);
    image.loading = 'lazy';
    image.className = 'h-full w-full object-cover';
    image.addEventListener('error', () => {
      image.remove();
      const fallback = document.createElement('span');
      fallback.className = 'flex h-full w-full items-center justify-center p-1 text-center text-[9px] text-gray-500';
      fallback.textContent = 'Photo unavailable';
      tile.append(fallback);
    }, { once: true });
    tile.append(image);
    const badge = document.createElement('span');
    badge.className = 'absolute bottom-0 left-0 right-0 px-1 py-1 text-center text-[8px] font-bold text-white ' + (index === 0 ? 'bg-teal-800/95' : 'bg-black/65');
    badge.textContent = index === 0 ? '★ MAIN PHOTO' : 'MAKE MAIN';
    tile.append(badge);
    tile.addEventListener('click', () => {
      if (index === 0) return;
      const reordered = [url, ...urls.filter((item, itemIndex) => itemIndex !== index)];
      field.value = reordered.join('\\n');
      field.dispatchEvent(new Event('input', { bubbles: true }));
    });
    host.append(tile);
  });
}

async function renderVariantSpinPreview(rowId) {
  const field = $('v' + rowId + '_spinUrl');
  const host = $('v' + rowId + '_spinPreview');
  if (!field || !host) return;
  const url = field.value.trim();
  if (!url) { host.classList.add('hidden'); return; }
  host.classList.remove('hidden');
  const image = host.querySelector('img');
  const title = host.querySelector('strong');
  if (title) title.textContent = 'Loading 360° preview…';
  try {
    let frame = variantSpinPreviewCache.get(url);
    if (frame === undefined) {
      const response = await fetch(url);
      if (!response.ok) throw new Error('Could not load the processed 360° file.');
      const payload = await response.json();
      frame = payload?.rows?.[0]?.[0];
      if (typeof frame !== 'string' || !frame.startsWith('data:image/')) throw new Error('No preview frame was found in this 360° file.');
      variantSpinPreviewCache.set(url, frame);
    }
    if (field.value.trim() !== url) return;
    image.src = frame;
    image.hidden = false;
    if (title) title.textContent = '360° view attached';
  } catch (error) {
    if (field.value.trim() !== url) return;
    image.removeAttribute('src');
    image.hidden = true;
    if (title) title.textContent = '360° preview unavailable';
    const note = host.querySelector('p');
    if (note) note.textContent = error.message || 'The processed 360° file could not be previewed.';
  }
}

async function renderVariantModelPreview(rowId) {
  const field = $('v' + rowId + '_modelUrl');
  const host = $('v' + rowId + '_modelPreview');
  if (!field || !host) return;
  const url = field.value.trim();
  host.replaceChildren();
  if (!url) { host.classList.add('hidden'); return; }
  host.classList.remove('hidden');
  const status = document.createElement('div');
  status.className = 'flex h-full items-center justify-center text-[10px] text-gray-500';
  status.textContent = 'Loading interactive 3D preview…';
  host.append(status);
  try {
    variantModelViewerReady ||= import(VARIANT_MODEL_VIEWER_LIB).then(() => customElements.whenDefined('model-viewer'));
    await variantModelViewerReady;
    if (field.value.trim() !== url) return;
    const viewer = document.createElement('model-viewer');
    viewer.setAttribute('src', url);
    viewer.setAttribute('alt', 'Product 3D model');
    viewer.setAttribute('camera-controls', '');
    viewer.setAttribute('auto-rotate', '');
    viewer.setAttribute('rotation-per-second', '18deg');
    viewer.setAttribute('camera-orbit', '25deg 70deg 105%');
    viewer.setAttribute('field-of-view', '30deg');
    viewer.setAttribute('shadow-intensity', '0.8');
    viewer.style.cssText = 'width:100%;height:100%;background:transparent;';
    viewer.addEventListener('error', () => {
      host.replaceChildren();
      const fallback = document.createElement('div');
      fallback.className = 'flex h-full items-center justify-center text-[10px] text-red-600';
      fallback.textContent = '3D model could not be loaded. Check the .glb link and access permissions.';
      host.append(fallback);
    }, { once: true });
    host.replaceChildren(viewer);
  } catch (_) {
    host.replaceChildren();
    const fallback = document.createElement('div');
    fallback.className = 'flex h-full items-center justify-center text-[10px] text-gray-500';
    fallback.textContent = '3D preview library could not be loaded.';
    host.append(fallback);
  }
}

export function wireVariantMedia(rowId) {
  const spinInput = $('v' + rowId + '_spinFiles');
  const spinButton = $('v' + rowId + '_processSpin');
  const modelInput = $('v' + rowId + '_modelFile');
  const modelButton = $('v' + rowId + '_uploadModel');
  const galleryInput = $('v' + rowId + '_galleryFiles');
  const galleryButton = $('v' + rowId + '_uploadGallery');
  const galleryField = $('v' + rowId + '_images');
  const primaryField = $('v' + rowId + '_image');
  const status = $('v' + rowId + '_mediaStatus');
  const spinField = $('v' + rowId + '_spinUrl');
  const modelField = $('v' + rowId + '_modelUrl');
  if (!spinInput || !spinButton || !modelInput || !modelButton || !galleryInput || !galleryButton || !status) return;

  renderVariantGalleryPreview(rowId);
  renderVariantSpinPreview(rowId);
  renderVariantModelPreview(rowId);
  galleryField?.addEventListener('input', () => renderVariantGalleryPreview(rowId));
  spinField?.addEventListener('input', () => renderVariantSpinPreview(rowId));
  spinField?.addEventListener('change', () => renderVariantSpinPreview(rowId));
  modelField?.addEventListener('input', () => renderVariantModelPreview(rowId));
  modelField?.addEventListener('change', () => renderVariantModelPreview(rowId));

  const report = (message, kind = 'muted') => {
    status.textContent = message;
    status.className = 'text-[10px] ' + (kind === 'error' ? 'text-red-600' : kind === 'success' ? 'text-green-700' : 'text-gray-600');
  };

  galleryButton.addEventListener('click', async () => {
    const files = Array.from(galleryInput.files || []);
    if (!files.length) return report('Choose one or more photos first.', 'error');
    const allowed = new Set(['image/jpeg', 'image/png', 'image/webp', 'image/gif', 'image/avif']);
    const invalid = files.filter(file => !allowed.has(file.type) || file.size > 25 * 1024 * 1024);
    if (invalid.length) return report(invalid.map(file => file.name + (file.size > 25 * 1024 * 1024 ? ' is over 25 MB' : ' is not a supported image')).join('; '), 'error');

    setBusy(galleryButton, true, 'Uploading photos…', 'Upload selected photos');
    let uploaded = 0;
    const failures = [];
    try {
      const existing = parseGalleryUrls(galleryField.value);
      for (let i = 0; i < files.length; i++) {
        report('Uploading photo ' + (i + 1) + ' of ' + files.length + ': ' + files[i].name);
        try {
          const url = await uploadAsset(files[i], safeName(files[i].name.replace(/\.[^.]+$/, '')) + '-' + Date.now() + '.' + (files[i].name.split('.').pop() || 'jpg'));
          if (!existing.includes(url)) existing.push(url);
          uploaded++;
        } catch (error) {
          failures.push(files[i].name + ': ' + (error.message || 'upload failed'));
        }
      }
      galleryField.value = existing.join('\n');
      if (primaryField && !primaryField.value.trim() && existing.length) {
        primaryField.value = existing[0];
        primaryField.dispatchEvent(new Event('input', { bubbles: true }));
      }
      galleryField.dispatchEvent(new Event('input', { bubbles: true }));
      if (uploaded) galleryInput.value = '';
      report(uploaded + ' of ' + files.length + ' photo(s) uploaded.' + (failures.length ? ' Failed: ' + failures.join(' | ') : ' Gallery updated. Save the product to keep these changes.'), failures.length ? 'error' : 'success');
    } catch (error) {
      report(error.message || 'Photo upload failed.', 'error');
    } finally {
      setBusy(galleryButton, false, '', 'Upload selected photos');
    }
  });

  spinButton.addEventListener('click', async () => {
    const files = Array.from(spinInput.files || []);
    if (!files.length) return report('Choose 1 to 3 turntable videos first.', 'error');
    if (files.length > 3) return report('Choose no more than 3 videos.', 'error');
    setBusy(spinButton, true, 'Processing and uploading…', 'Process and upload 360° view');
    try {
      report('Preparing 360° frames in this browser…');
      const blob = await makeSpin(files, report);
      if (blob.size > 20 * 1024 * 1024) throw new Error('The processed spin is larger than 20 MB. Use shorter videos or fewer turns.');
      report('Uploading processed 360° data…');
      const url = await uploadAsset(blob, safeName($('v' + rowId + '_processor')?.value || 'product') + '-360.spin.json', '/eazylife/spins');
      $('v' + rowId + '_spinUrl').value = url;
      $('v' + rowId + '_spinUrl').dispatchEvent(new Event('input', { bubbles: true }));
      report('360° view uploaded. Save the product to attach it. Source videos stayed on this device.', 'success');
      spinInput.value = '';
    } catch (error) {
      report(error.message || '360° processing or upload failed.', 'error');
    } finally {
      setBusy(spinButton, false, '', 'Process and upload 360° view');
    }
  });

  modelButton.addEventListener('click', async () => {
    const file = modelInput.files?.[0];
    if (!file) return report('Choose a .glb model file first.', 'error');
    if (!file.name.toLowerCase().endsWith('.glb')) return report('Choose a .glb 3D model file.', 'error');
    if (file.size > 25 * 1024 * 1024) return report('The 3D model must be 25 MB or smaller.', 'error');
    setBusy(modelButton, true, 'Uploading 3D model…', 'Upload selected 3D model');
    try {
      const url = await uploadAsset(file, safeName(file.name.replace(/\.glb$/i, '')) + '.glb', '/eazylife/models');
      $('v' + rowId + '_modelUrl').value = url;
      $('v' + rowId + '_modelUrl').dispatchEvent(new Event('input', { bubbles: true }));
      modelInput.value = '';
      report('3D model uploaded. Save the product to attach it.', 'success');
    } catch (error) {
      report(error.message || '3D model upload failed.', 'error');
    } finally {
      setBusy(modelButton, false, '', 'Upload selected 3D model');
    }
  });

  modelInput.addEventListener('change', () => {
    const file = modelInput.files?.[0];
    if (file) report('Selected 3D model: ' + file.name + ' (' + (file.size / 1048576).toFixed(1) + ' MB). Tap Upload selected 3D model.');
  });
  galleryInput.addEventListener('change', () => {
    const files = Array.from(galleryInput.files || []);
    if (files.length) report(files.length + ' photo(s) selected. Tap Upload selected photos.');
  });
  spinInput.addEventListener('change', () => {
    const files = Array.from(spinInput.files || []);
    if (files.length) report(files.length + ' video(s) selected. Tap Process and upload 360° view.');
  });
}
