import { initFirebase } from '../../js/firebase.mjs';
import { onAuthStateChanged } from 'https://www.gstatic.com/firebasejs/10.12.0/firebase-auth.js';
import { makeSpin } from './admin-product-spin.mjs';

const WORKER = 'https://eazylife-media.damzyeazy.workers.dev';
const UPLOAD = 'https://upload.imagekit.io/api/v1/files/upload';
const { auth } = initFirebase();
let user = null;
onAuthStateChanged(auth, value => { user = value; });

async function uploadAsset(file, fileName) {
  if (!user) throw new Error('Sign in as an approved administrator before uploading product media.');
  const token = await user.getIdToken();
  const authResponse = await fetch(WORKER + '/auth', { headers: { Authorization: 'Bearer ' + token } });
  const credentials = await authResponse.json().catch(() => ({}));
  if (!authResponse.ok) throw new Error(credentials.error || 'Could not authorize the media upload.');
  const form = new FormData();
  form.append('file', file, fileName);
  form.append('fileName', fileName);
  form.append('folder', '/eazylife/products');
  form.append('publicKey', credentials.publicKey);
  form.append('token', credentials.token);
  form.append('expire', String(credentials.expire));
  form.append('signature', credentials.signature);
  form.append('useUniqueFileName', 'true');
  const response = await fetch(UPLOAD, { method: 'POST', body: form });
  const result = await response.json().catch(() => ({}));
  if (!response.ok || !result.url) throw new Error(result.message || result.error || 'ImageKit upload failed.');
  return result.url;
}
const $ = id => document.getElementById(id);
const safeName = value => String(value || 'product').normalize('NFKD').replace(/[^a-zA-Z0-9_-]+/g, '-').replace(/^-+|-+$/g, '').slice(0, 60) || 'product';

export function wireVariantMedia(rowId) {
  const spinInput = $('v' + rowId + '_spinFiles');
  const spinButton = $('v' + rowId + '_processSpin');
  const modelInput = $('v' + rowId + '_modelFile');
  const status = $('v' + rowId + '_mediaStatus');
  if (!spinInput || !spinButton || !modelInput || !status) return;
  const report = message => { status.textContent = message; };
  spinButton.addEventListener('click', async () => {
    const files = Array.from(spinInput.files || []);
    if (!files.length) return report('Choose 1 to 3 turntable videos first.');
    if (files.length > 3) return report('Choose no more than 3 videos.');
    spinButton.disabled = true;
    try {
      report('Preparing 360° frames in this browser…');
      const blob = await makeSpin(files, report);
      if (blob.size > 20 * 1024 * 1024) throw new Error('The processed spin is larger than 20 MB. Use shorter videos or fewer turns.');
      const url = await uploadAsset(blob, safeName($('v' + rowId + '_processor')?.value || 'product') + '-360.spin.json');
      $('v' + rowId + '_spinUrl').value = url;
      report('360° view processed and saved. The source videos were not uploaded.');
      spinInput.value = '';
    } catch (error) { report(error.message || '360° processing failed.'); }
    finally { spinButton.disabled = false; }
  });
  modelInput.addEventListener('change', async () => {
    const file = modelInput.files?.[0];
    if (!file) return;
    if (!file.name.toLowerCase().endsWith('.glb')) { report('Choose a .glb 3D model file.'); modelInput.value = ''; return; }
    if (file.size > 25 * 1024 * 1024) { report('The 3D model must be 25 MB or smaller.'); modelInput.value = ''; return; }
    modelInput.disabled = true;
    try {
      report('Uploading 3D model…');
      const url = await uploadAsset(file, file.name);
      $('v' + rowId + '_modelUrl').value = url;
      report('3D model uploaded successfully.');
    } catch (error) { report(error.message || '3D model upload failed.'); }
    finally { modelInput.disabled = false; modelInput.value = ''; }
  });
}
