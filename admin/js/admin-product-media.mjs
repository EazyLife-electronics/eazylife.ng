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
  if (!spinInput || !spinButton || !modelInput || !modelButton || !galleryInput || !galleryButton || !status) return;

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
      const existing = (galleryField.value || '').split(/\r?\n/).map(value => value.trim()).filter(Boolean);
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
