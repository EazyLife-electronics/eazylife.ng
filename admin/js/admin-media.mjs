// admin/js/admin-media.mjs
// Admin-only ImageKit media manager. Uploads go directly from the browser
// to ImageKit using short-lived credentials issued by the Cloudflare Worker.
// The ImageKit private key never enters this file or the browser.
import { initFirebase } from '../../js/firebase.mjs';
import { getToken } from 'https://www.gstatic.com/firebasejs/10.12.0/firebase-app-check.js';
import { onAuthStateChanged } from "https://www.gstatic.com/firebasejs/10.12.0/firebase-auth.js";
import { loadUsage, unlinkImageFromContent, findBrokenReferences } from './admin-media-usage.mjs';

const WORKER_URL = 'https://eazylife-media.damzyeazy.workers.dev';
const UPLOAD_URL = 'https://upload.imagekit.io/api/v1/files/upload';
const MAX_IMAGE_BYTES = 25 * 1024 * 1024;

const { auth, appCheck } = initFirebase();
let currentUser = null;
let loadedOnce = false;

const $ = (id) => document.getElementById(id);
const allowedTypes = new Set(['image/jpeg', 'image/png', 'image/webp', 'image/gif', 'image/avif']);

function setStatus(id, message, kind = 'muted') {
  const el = $(id);
  if (!el) return;
  el.textContent = message;
  el.className = 'text-xs ' + (kind === 'error' ? 'text-red-600' : kind === 'success' ? 'text-green-700' : 'text-gray-500');
}

async function getIdToken() {
  if (!currentUser) throw new Error('Please log in as an administrator first.');
  return currentUser.getIdToken();
}

async function getWorkerHeaders(includeJson = false) {
  if (!appCheck) throw new Error("Firebase App Check did not initialise; media authorization cannot be verified.");
  const [idToken, appCheckToken] = await Promise.all([getIdToken(), getToken(appCheck)]);
  return {
    Authorization: `Bearer ${idToken}`,
    "X-Firebase-AppCheck": appCheckToken.token,
    ...(includeJson ? { "Content-Type": "application/json" } : {})
  };
}

async function getUploadAuth() {
  const headers = await getWorkerHeaders();
  const response = await fetch(`${WORKER_URL}/auth`, { headers });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || `Could not get upload authorization (${response.status}).`);
  if (!data.token || !data.signature || !data.expire || !data.publicKey) {
    throw new Error('The media service returned incomplete upload credentials.');
  }
  return data;
}

function normalizeAssets(payload) {
  if (Array.isArray(payload)) return payload;
  if (Array.isArray(payload?.images)) return payload.images;
  if (Array.isArray(payload?.files)) return payload.files;
  if (Array.isArray(payload?.results)) return payload.results;
  if (Array.isArray(payload?.items)) return payload.items;
  return [];
}

const MEDIA_FOLDERS = [
  { value: "/eazylife/products", label: "Products" },
  { value: "/eazylife/spins", label: "Processed 360° views" },
  { value: "/eazylife/models", label: "3D models" },
  { value: "/eazylife/projects", label: "Projects" },
  { value: "/eazylife/reviews", label: "Reviews" },
  { value: "/eazylife/website", label: "Website" },
  { value: "/eazylife/general", label: "General" }
];
let mediaAssets = [];
let selectedMediaIds = new Set();
let mediaToolbarReady = false;

function mediaKind(asset) {
  const names = [asset?.name, asset?.filePath, asset?.url, asset?.thumbnail, asset?.thumbnailUrl]
    .filter(Boolean).map(value => String(value).toLowerCase().split(/[?#]/)[0]);
  const mime = String(asset?.mime || asset?.mimeType || asset?.fileType || '').toLowerCase();
  if (names.some(name => name.endsWith('.glb') || name.endsWith('.gltf')) || mime.includes('model/gltf-binary') || mime.includes('model/gltf+json')) return 'model';
  if (names.some(name => name.endsWith('.spin.json')) || (names.some(name => name.endsWith('.json')) && /spin|360/i.test(names.join(' '))) || (mime.includes('json') && /spin|360/i.test(names.join(' ')))) return 'spin';
  if (mime === 'image' || mime.startsWith('image/') || !mime) return 'image';
  return 'other';
}
const spinPreviewCache = new Map();
const modelThumbnailCache = new Map();
const MODEL_VIEWER_THUMBNAIL_LIB = 'https://cdn.jsdelivr.net/npm/@google/model-viewer@4.0.0/dist/model-viewer.min.js';
let modelViewerThumbnailReady = null;
async function loadSpinPreview(asset, image, fallback) {
  const url = asset?.url || asset?.thumbnail || '';
  if (!url) { fallback.textContent = '360° preview unavailable'; return; }
  if (spinPreviewCache.has(url)) {
    const cached = spinPreviewCache.get(url);
    if (cached) { image.src = cached; image.hidden = false; fallback.hidden = true; }
    else fallback.textContent = '360° data found · preview unavailable';
    return;
  }
  try {
    const response = await fetch(url);
    if (!response.ok) throw new Error('Could not read processed 360° data');
    const payload = await response.json();
    const firstFrame = payload?.rows?.[0]?.[0];
    if (typeof firstFrame !== 'string' || !firstFrame.startsWith('data:image/')) throw new Error('No preview frame found');
    spinPreviewCache.set(url, firstFrame); image.src = firstFrame; image.hidden = false; fallback.hidden = true;
  } catch (error) {
    spinPreviewCache.set(url, null); fallback.textContent = '360° data found · preview unavailable';
    console.warn('Could not render 360° media preview:', error);
  }
}
async function loadModelThumbnail(asset, host, fallback) {
  const url = asset?.url || '';
  if (!url) { fallback.textContent = '3D model'; return; }
  const cached = modelThumbnailCache.get(url);
  if (cached) {
    const image = document.createElement('img'); image.src = cached; image.alt = '3D model thumbnail';
    image.style.cssText = 'width:100%;height:100%;object-fit:contain'; host.replaceChildren(image); fallback.hidden = true; return;
  }
  try {
    modelViewerThumbnailReady ||= import(MODEL_VIEWER_THUMBNAIL_LIB).then(() => customElements.whenDefined('model-viewer'));
    await modelViewerThumbnailReady;
    const viewer = document.createElement('model-viewer');
    viewer.setAttribute('src', url); viewer.setAttribute('alt', '3D product model');
    viewer.setAttribute('camera-orbit', '25deg 70deg 105%'); viewer.setAttribute('field-of-view', '30deg');
    viewer.setAttribute('environment-image', 'neutral'); viewer.setAttribute('shadow-intensity', '0.55');
    viewer.setAttribute('interaction-prompt', 'none'); viewer.setAttribute('disable-zoom', ''); viewer.setAttribute('disable-pan', '');
    viewer.style.cssText = 'width:100%;height:100%;background:transparent;pointer-events:none';
    viewer.addEventListener('load', async () => {
      try {
        await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
        const blob = await viewer.toBlob({ mimeType: 'image/webp', qualityArgument: 0.82, idealAspect: true });
        if (!blob) throw new Error('No thumbnail generated');
        const src = URL.createObjectURL(blob); modelThumbnailCache.set(url, src);
        const image = document.createElement('img'); image.src = src; image.alt = '3D product model';
        image.style.cssText = 'width:100%;height:100%;object-fit:contain'; host.replaceChildren(image); fallback.hidden = true;
      } catch (_) { fallback.textContent = '3D model · preview unavailable'; }
    }, { once: true });
    viewer.addEventListener('error', () => { fallback.textContent = '3D model · preview unavailable'; }, { once: true });
    host.replaceChildren(viewer);
  } catch (error) { fallback.textContent = '3D model · preview unavailable'; console.warn('Could not render 3D media preview:', error); }
}

function mediaSize(bytes) {
  const n = Number(bytes) || 0;
  return n ? (n < 1048576 ? (n / 1024).toFixed(1) + " KB" : (n / 1048576).toFixed(1) + " MB") : "";
}

function ensureMediaManagementUI() {
  if (mediaToolbarReady || !$("mediaGrid")) return;
  mediaToolbarReady = true;
  const toolbar = document.createElement("div");
  toolbar.id = "mediaManagementToolbar";
  toolbar.className = "space-y-3 mb-4";
  const folderOptions = MEDIA_FOLDERS.map(x => '<option value="' + x.value + '">' + x.label + '</option>').join("");
  toolbar.innerHTML =
    '<div class="grid grid-cols-1 sm:grid-cols-2 gap-2">' +
      '<input id="mediaSearchInput" type="search" placeholder="Search filenames..." class="w-full p-3 rounded-xl border border-gray-200 bg-gray-50 text-sm">' +
      '<select id="mediaBrowseFolder" class="w-full p-3 rounded-xl border border-gray-200 bg-gray-50 text-sm"><option value="all">All media folders</option>' + folderOptions + '</select>' +
    '</div>' +
    '<div class="flex flex-wrap items-center gap-2">' +
      '<select id="mediaSortSelect" class="flex-1 min-w-[145px] p-2.5 rounded-lg border border-gray-200 bg-white text-xs">' +
        '<option value="newest">Newest first</option><option value="oldest">Oldest first</option><option value="name-asc">Name A–Z</option><option value="name-desc">Name Z–A</option><option value="size-desc">Largest first</option><option value="size-asc">Smallest first</option>' +
      '</select><select id="mediaUsageFilter" class="flex-1 min-w-[120px] p-2.5 rounded-lg border border-gray-200 bg-white text-xs"><option value="all">All media</option><option value="unused">Unused only</option><option value="used">In use only</option></select><button id="mediaSelectAllBtn" type="button" class="px-3 py-2.5 rounded-lg border border-gray-200 text-xs font-bold">Select all</button><span id="mediaSelectionCount" class="text-xs text-gray-500">0 selected</span>' +
    '</div>' +
    '<div class="rounded-xl border border-gray-100 bg-gray-50 p-3 space-y-2">' +
      '<p class="text-[11px] font-bold text-gray-600">Bulk action</p>' +
      '<button id="mediaDeleteSelectedBtn" type="button" class="w-full rounded-lg bg-red-50 text-red-700 py-2.5 text-xs font-bold">Delete selected media files</button>' +
      '<p class="text-[10px] text-gray-500">Deleting is permanent. Images that are in use are skipped here; delete one on its own card to see where it is used and, if you choose, remove it from that content.</p>' +
      '<div class="grid grid-cols-2 gap-2"><button id="mediaRecheckBtn" type="button" class="rounded-lg bg-white border border-gray-200 py-2.5 text-xs font-bold text-gray-700">Re-check usage</button><button id="mediaBrokenBtn" type="button" class="rounded-lg bg-white border border-gray-200 py-2.5 text-xs font-bold text-gray-700">Find broken images</button></div>' +
      '<div id="mediaUsageReport" class="space-y-2"></div>' +
    '</div>';
  $("mediaGrid").parentElement.insertBefore(toolbar, $("mediaGrid"));
  $("mediaSearchInput").addEventListener("input", renderMediaGrid);
  $("mediaBrowseFolder").addEventListener("change", loadMedia);
  $("mediaSortSelect").addEventListener("change", renderMediaGrid);
  $("mediaSelectAllBtn").addEventListener("click", () => {
    const visible = getVisibleMedia();
    const all = visible.length && visible.every(x => selectedMediaIds.has(x.fileId));
    visible.forEach(x => all ? selectedMediaIds.delete(x.fileId) : selectedMediaIds.add(x.fileId));
    renderMediaGrid();
  });
  $("mediaDeleteSelectedBtn").addEventListener("click", runBulkDelete);
  $("mediaUsageFilter").addEventListener("change", renderMediaGrid);
  $("mediaRecheckBtn").addEventListener("click", recheckUsage);
  $("mediaBrokenBtn").addEventListener("click", runBrokenCheck);
}

function getVisibleMedia() {
  const query = ($("mediaSearchInput")?.value || "").trim().toLowerCase();
  const folder = $("mediaBrowseFolder")?.value || "all";
  const usageFilter = $("mediaUsageFilter")?.value || "all";
  const list = mediaAssets.filter(x => {
    const name = x.name || x.filePath?.split("/").pop() || "";
    const uses = assetUses(x);
    const usageOk = usageFilter === "all" || uses === null || (usageFilter === "unused" ? uses.length === 0 : uses.length > 0);
    return usageOk && (!query || name.toLowerCase().includes(query)) && (folder === "all" || x.filePath?.startsWith(folder + "/"));
  });
  const sort = $("mediaSortSelect")?.value || "newest";
  list.sort((a, b) => {
    if (sort === "name-asc") return (a.name || "").localeCompare(b.name || "");
    if (sort === "name-desc") return (b.name || "").localeCompare(a.name || "");
    if (sort === "size-desc") return (Number(b.size) || 0) - (Number(a.size) || 0);
    if (sort === "size-asc") return (Number(a.size) || 0) - (Number(b.size) || 0);
    const da = new Date(a.createdAt || 0).getTime() || 0;
    const db = new Date(b.createdAt || 0).getTime() || 0;
    return sort === "oldest" ? da - db : db - da;
  });
  return list;
}

function createMediaCard(asset) {
  const url = asset.url || asset.thumbnail || "";
  const name = asset.name || asset.filePath?.split("/").pop() || "Media file";
  if (!url || asset.type === "folder") return null;
  const card = document.createElement("article");
  card.className = "border border-gray-100 rounded-xl overflow-hidden bg-white";
  const kind = mediaKind(asset);
  const preview = document.createElement("div");
  preview.className = "relative w-full aspect-square bg-gray-100 overflow-hidden flex items-center justify-center";
  if (kind === "image") {
    const image = document.createElement("img"); image.src = asset.thumbnail || asset.thumbnailUrl || url;
    image.alt = name; image.loading = "lazy"; image.className = "w-full h-full object-cover";
    image.title = "Open full image"; image.style.cursor = "zoom-in";
    image.addEventListener("click", () => window.open(url, "_blank", "noopener")); preview.appendChild(image);
  } else if (kind === "spin") {
    const image = document.createElement("img"); image.alt = "First frame preview of " + name;
    image.hidden = true; image.loading = "lazy"; image.className = "w-full h-full object-contain";
    const fallback = document.createElement("span"); fallback.className = "p-2 text-xs text-center text-gray-600";
    fallback.textContent = "Loading 360° preview…"; preview.append(image, fallback);
    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(entries => { if (entries.some(entry => entry.isIntersecting)) { observer.disconnect(); loadSpinPreview(asset, image, fallback); } }, { rootMargin: "160px" });
      observer.observe(card);
    } else loadSpinPreview(asset, image, fallback);
    const tag = document.createElement("span"); tag.className = "absolute right-2 bottom-2 rounded-full bg-emerald-800 text-white text-[10px] font-bold px-2 py-1";
    tag.textContent = "↻ 360°"; preview.appendChild(tag);
  } else if (kind === "model") {
    const host = document.createElement("div"); host.className = "w-full h-full min-h-0";
    const fallback = document.createElement("span"); fallback.className = "absolute inset-0 flex items-center justify-center p-2 text-xs text-center text-gray-600";
    fallback.textContent = "Loading 3D preview…"; preview.append(host, fallback);
    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(entries => { if (entries.some(entry => entry.isIntersecting)) { observer.disconnect(); loadModelThumbnail(asset, host, fallback); } }, { rootMargin: "160px" });
      observer.observe(card);
    } else loadModelThumbnail(asset, host, fallback);
    const tag = document.createElement("span"); tag.className = "absolute right-2 bottom-2 rounded-full bg-emerald-800 text-white text-[10px] font-bold px-2 py-1";
    tag.textContent = "3D"; preview.appendChild(tag);
  } else { preview.className += " bg-gray-900 text-white"; preview.textContent = "FILE"; }
  card.appendChild(preview);
  const body = document.createElement("div"); body.className = "p-2 space-y-2";
  const label = document.createElement("label"); label.className = "flex items-center gap-2 text-[10px] font-bold text-gray-600";
  const check = document.createElement("input"); check.type = "checkbox"; check.checked = selectedMediaIds.has(asset.fileId); check.disabled = !asset.fileId;
  check.addEventListener("change", () => { if (check.checked) selectedMediaIds.add(asset.fileId); else selectedMediaIds.delete(asset.fileId); updateMediaSelectionCount(); });
  label.append(check, document.createTextNode("Select")); body.appendChild(label);
  const title = document.createElement("p"); title.className = "text-[11px] font-bold text-gray-700 break-words"; title.textContent = name; body.appendChild(title);
  const folder = MEDIA_FOLDERS.find(x => asset.filePath?.startsWith(x.value + "/"));
  const meta = document.createElement("p"); meta.className = "text-[10px] text-gray-400";
  meta.textContent = [folder?.label || asset.filePath || "", mediaSize(asset.size)].filter(Boolean).join(" · "); body.appendChild(meta);
  appendUsageInfo(body, asset);
  const copy = document.createElement("button"); copy.type = "button"; copy.textContent = "Copy URL";
  copy.className = "w-full border border-gray-200 rounded-lg py-2 text-[10px] font-bold text-gray-600";
  copy.addEventListener("click", async () => { try { await navigator.clipboard.writeText(url); copy.textContent = "Copied!"; } catch { copy.textContent = "Copy unavailable"; } });
  body.appendChild(copy);
  const actions = document.createElement("div"); actions.className = "grid grid-cols-2 gap-2";
  const rename = document.createElement("button"); rename.type = "button"; rename.textContent = "Rename";
  rename.className = "rounded-lg bg-gray-100 py-2 text-[10px] font-bold text-gray-700"; rename.disabled = !asset.filePath;
  rename.addEventListener("click", () => renameMediaAsset(asset));
  const remove = document.createElement("button"); remove.type = "button"; remove.textContent = "Delete";
  remove.className = "rounded-lg bg-red-50 py-2 text-[10px] font-bold text-red-700"; remove.disabled = !asset.fileId;
  remove.addEventListener("click", () => deleteMediaAsset(asset));
  actions.append(rename, remove); body.appendChild(actions); card.appendChild(body);
  return card;
}

function updateMediaSelectionCount() {
  if ($("mediaSelectionCount")) $("mediaSelectionCount").textContent = selectedMediaIds.size + " selected";
}

function renderMediaGrid() {
  const grid = $("mediaGrid");
  if (!grid) return;
  const visible = getVisibleMedia();
  const cards = visible.map(createMediaCard).filter(Boolean);
  grid.replaceChildren(...cards);
  if (!cards.length) {
    const empty = document.createElement("p");
    empty.className = "col-span-full text-center text-sm text-gray-500 py-8";
    empty.textContent = mediaAssets.length ? "No media files match your search or folder filter." : "No media files found in the selected folders.";
    grid.appendChild(empty);
  }
  if ($("mediaSelectAllBtn")) $("mediaSelectAllBtn").textContent = visible.length && visible.every(x => selectedMediaIds.has(x.fileId)) ? "Clear selection" : "Select all";
  updateMediaSelectionCount();
  const folder = $("mediaBrowseFolder")?.value || "all";
  const label = folder === "all" ? "All media folders" : (MEDIA_FOLDERS.find(x => x.value === folder)?.label || folder);
  $("mediaFolderLabel").textContent = label + " · " + cards.length + " shown";
}

// ---- Usage guard: which website content uses each image -------------------
let usageState = null; // { index: Map, failed: [], at }

function assetFileName(asset) {
  return (asset.name || (asset.filePath || "").split("/").pop() || "").toLowerCase();
}

// null = usage could not be checked at all; otherwise the list of places using it.
function assetUses(asset) {
  if (!usageState) return null;
  return usageState.index.get(assetFileName(asset)) || [];
}

function usageIncomplete() {
  return !usageState || usageState.failed.length > 0;
}

function describeUse(u) {
  return u.collection + " · " + u.label + " (" + u.path + ")";
}

function appendUsageInfo(body, asset) {
  const uses = assetUses(asset);
  const badge = document.createElement("p");
  if (uses === null) {
    badge.className = "text-[10px] font-bold text-amber-700";
    badge.textContent = "Usage unknown";
    body.appendChild(badge);
    return;
  }
  if (!uses.length) {
    badge.className = "text-[10px] font-bold " + (usageState.failed.length ? "text-amber-700" : "text-green-700");
    badge.textContent = usageState.failed.length ? "Not found in checked content" : "Unused";
    body.appendChild(badge);
    return;
  }
  badge.className = "text-[10px] font-bold text-blue-700";
  badge.textContent = "Used in " + uses.length + " place" + (uses.length === 1 ? "" : "s");
  body.appendChild(badge);
  const details = document.createElement("details");
  details.className = "text-[10px] text-gray-600";
  const summary = document.createElement("summary");
  summary.textContent = "Where used";
  summary.style.cursor = "pointer";
  details.appendChild(summary);
  const list = document.createElement("ul");
  list.className = "list-disc pl-4 break-words";
  uses.forEach(u => { const li = document.createElement("li"); li.textContent = describeUse(u); list.appendChild(li); });
  details.appendChild(list);
  body.appendChild(details);
}

async function refreshUsage(force = false) {
  try {
    usageState = await loadUsage({ force });
  } catch (error) {
    console.warn("Could not check image usage:", error);
    usageState = null;
  }
}

function usageSummary() {
  if (!usageState) return " Usage could not be checked.";
  const unused = mediaAssets.filter(a => (assetUses(a) || []).length === 0).length;
  const note = usageState.failed.length ? " (could not read: " + usageState.failed.join(", ") + ")" : "";
  return " " + unused + " unused" + note + ".";
}

async function recheckUsage() {
  setStatus("mediaLibraryStatus", "Re-checking where images are used…");
  await refreshUsage(true);
  renderMediaGrid();
  setStatus("mediaLibraryStatus", mediaAssets.length + " image(s)." + usageSummary(), usageState ? "success" : "error");
}

async function runBrokenCheck() {
  const report = $("mediaUsageReport");
  const button = $("mediaBrokenBtn");
  if (!report || !button) return;
  report.replaceChildren();
  button.disabled = true;
  try {
    setStatus("mediaLibraryStatus", "Reading website content for image links…");
    await refreshUsage(true);
    if (!usageState) throw new Error("Could not read website content.");
    const { broken, checked } = await findBrokenReferences(usageState.index, (done, total) =>
      setStatus("mediaLibraryStatus", "Checking images " + done + " of " + total + "…"));
    const note = document.createElement("p");
    note.className = "text-[11px] " + (broken.length ? "font-bold text-red-700" : "text-green-700");
    note.textContent = (broken.length
      ? broken.length + " broken image link" + (broken.length === 1 ? "" : "s") + " found (" + checked + " images checked)."
      : "No broken image links found (" + checked + " images checked).") +
      (usageState.failed.length ? " Could not read: " + usageState.failed.join(", ") + "." : "");
    report.appendChild(note);
    broken.forEach(u => {
      const row = document.createElement("div");
      row.className = "rounded-lg border border-red-100 bg-red-50 p-2 text-[10px] text-gray-700 space-y-1";
      const text = document.createElement("p");
      text.className = "break-words";
      text.textContent = describeUse(u) + " → " + u.name;
      const fix = document.createElement("button");
      fix.type = "button";
      fix.className = "rounded-lg bg-white border border-red-200 px-2 py-1 font-bold text-red-700";
      fix.textContent = u.pure ? "Remove this broken link" : "Embedded in text — edit it by hand";
      fix.disabled = !u.pure;
      fix.addEventListener("click", async () => {
        if (usageIncomplete()) {
          setStatus("mediaLibraryStatus", "Cannot safely remove a broken reference because the usage scan is incomplete.", "error");
          return;
        }
        if (!confirm("Remove the broken image link from " + describeUse(u) + "? The image field will be left empty.")) return;
        try {
          fix.disabled = true;
          await unlinkImageFromContent([u], [u.name]);
          row.remove();
          await refreshUsage(true);
          renderMediaGrid();
        } catch (error) {
          fix.disabled = false;
          setStatus("mediaLibraryStatus", error.message || "Could not remove the link.", "error");
        }
      });
      row.append(text, fix);
      report.appendChild(row);
    });
    setStatus("mediaLibraryStatus", broken.length ? "Broken image check finished." : "Broken image check finished: all good.", broken.length ? "error" : "success");
  } catch (error) {
    setStatus("mediaLibraryStatus", error.message || "Broken image check failed.", "error");
  } finally {
    button.disabled = false;
  }
}

async function requestMediaAction(action, payload) {
  const headers = await getWorkerHeaders(true);
  const response = await fetch(WORKER_URL + "/manage", {
    method: "POST",
    headers,
    body: JSON.stringify({ action, ...payload })
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok || !result.success) throw new Error(result.error || "Media " + action + " failed (" + response.status + ").");
  return result;
}

async function renameMediaAsset(asset) {
  const oldName = asset.name || asset.filePath.split("/").pop();
  const newName = prompt("Enter the new filename, including its extension:", oldName);
  if (newName === null || !newName.trim() || newName.trim() === oldName) return;
  if (!confirm("Renaming changes this image URL. Website content using the old URL may stop displaying. Continue?")) return;
  try {
    setStatus("mediaLibraryStatus", "Renaming " + oldName + "…");
    await requestMediaAction("rename", { filePath: asset.filePath, newFileName: newName.trim() });
    selectedMediaIds.delete(asset.fileId);
    setStatus("mediaLibraryStatus", "Image renamed successfully.", "success");
    await loadMedia();
  } catch (error) {
    setStatus("mediaLibraryStatus", error.message || "Could not rename image.", "error");
  }
}

async function deleteMediaAsset(asset) {
  const name = asset.name || "this image";
  let unlinked = false;
  try {
    setStatus("mediaLibraryStatus", "Re-checking where this image is used…");
    await refreshUsage(true);
    if (usageIncomplete()) {
      throw new Error("This image cannot be safely deleted because the usage scan is incomplete. Re-check access to all content collections and try again.");
    }

    const uses = assetUses(asset) || [];
    if (uses.length) {
      const embedded = uses.filter(u => !u.pure);
      if (embedded.length) {
        alert("\"" + name + "\" is embedded inside longer text in:\n• " + embedded.slice(0, 8).map(describeUse).join("\n• ") + "\n\nEdit that text by hand first. Nothing was changed.");
        return;
      }
      const shown = uses.slice(0, 8).map(describeUse).join("\n• ");
      const more = uses.length > 8 ? "\n…and " + (uses.length - 8) + " more" : "";
      if (!confirm("\"" + name + "\" is used in " + uses.length + " place(s):\n• " + shown + more + "\n\nContinue to remove these references?")) return;
      const typed = prompt("This removes the image from every listed place and then deletes it permanently.\nType DELETE to confirm.");
      if (typed === null || typed.trim() !== "DELETE") {
        setStatus("mediaLibraryStatus", "Nothing was changed.", "muted");
        return;
      }
      setStatus("mediaLibraryStatus", "Removing image references…");
      await unlinkImageFromContent(uses, [assetFileName(asset)]);
      unlinked = true;
      await refreshUsage(true);
      if (usageIncomplete() || (assetUses(asset) || []).length) {
        throw new Error("The image still has references or the verification scan is incomplete. The media file was not deleted.");
      }
    } else {
      if (!confirm("\"" + name + "\" is not used by any checked website content.\n\nPermanently delete it? This cannot be undone.")) return;
    }

    setStatus("mediaLibraryStatus", "Deleting image…");
    await requestMediaAction("delete", { fileId: asset.fileId });
    selectedMediaIds.delete(asset.fileId);
    await loadMedia();
    setStatus("mediaLibraryStatus", "Image deleted.", "success");
  } catch (error) {
    const prefix = unlinked ? "Image references were removed, but the media file remains in the library. " : "";
    setStatus("mediaLibraryStatus", prefix + (error.message || "Could not delete image."), "error");
  }
}

async function runBulkDelete() {
  const selected = mediaAssets.filter(x => selectedMediaIds.has(x.fileId));
  if (!selected.length) {
    setStatus("mediaLibraryStatus", "Select at least one image first.", "error");
    return;
  }
  if (selected.some(x => !x.fileId)) {
    setStatus("mediaLibraryStatus", "Some selected images are missing file IDs. Refresh and try again.", "error");
    return;
  }

  setStatus("mediaLibraryStatus", "Re-checking image usage before bulk delete…");
  await refreshUsage(true);
  if (usageIncomplete()) {
    setStatus("mediaLibraryStatus", "Bulk delete is paused because the usage scan is incomplete. No images were deleted.", "error");
    return;
  }

  const inUse = selected.filter(x => (assetUses(x) || []).length > 0);
  const deletable = selected.filter(x => (assetUses(x) || []).length === 0);
  if (!deletable.length) {
    setStatus("mediaLibraryStatus", "All " + selected.length + " selected image(s) are in use, so nothing was deleted. Delete one on its own card to review its references.", "error");
    return;
  }

  const skipNote = inUse.length
    ? "\n\n" + inUse.length + " selected image(s) are in use and will be skipped:\n• " + inUse.slice(0, 6).map(x => x.name || x.filePath).join("\n• ") + (inUse.length > 6 ? "\n…and " + (inUse.length - 6) + " more" : "")
    : "";
  if (!confirm("Permanently delete " + deletable.length + " confirmed-unused image(s)? This cannot be undone." + skipNote)) {
    return;
  }

  let done = 0;
  try {
    for (const asset of deletable) {
      setStatus("mediaLibraryStatus", "Deleting " + (done + 1) + " of " + deletable.length + "…");
      await requestMediaAction("delete", { fileId: asset.fileId });
      selectedMediaIds.delete(asset.fileId);
      done++;
    }
    await loadMedia();
    setStatus("mediaLibraryStatus", done + " unused image(s) deleted." + (inUse.length ? " " + inUse.length + " in-use image(s) were kept." : ""), "success");
  } catch (error) {
    const message = done + " of " + deletable.length + " deleted. " + (error.message || "The delete operation failed.");
    await loadMedia();
    setStatus("mediaLibraryStatus", message, "error");
  }
}

async function loadMedia() {
  if (!currentUser) {
    setStatus("mediaLibraryStatus", "Log in as an administrator to browse media.", "error");
    return;
  }
  ensureMediaManagementUI();
  $("mediaGrid").replaceChildren();
  setStatus("mediaLibraryStatus", "Loading media library…");
  try {
    const headers = await getWorkerHeaders();
    const selectedFolder = $("mediaBrowseFolder")?.value || "all";
    const folders = selectedFolder === "all" ? MEDIA_FOLDERS : MEDIA_FOLDERS.filter(x => x.value === selectedFolder);
    const results = await Promise.all(folders.map(async folder => {
      const found = [];
      let skip = 0;
      while (true) {
        const response = await fetch(WORKER_URL + "/files?path=" + encodeURIComponent(folder.value) + "&limit=100&skip=" + skip, {
          headers
        });
        const payload = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error([payload.error || "Could not load " + folder.label + " (" + response.status + ").", payload.diagnostic].filter(Boolean).join(" · "));
        const batch = normalizeAssets(payload).filter(x => x.type !== "folder" && ['image', 'spin', 'model'].includes(mediaKind(x)));
        found.push(...batch);
        if (batch.length < 100) break;
        skip += batch.length;
      }
      return found;
    }));
    mediaAssets = results.flat();
    await refreshUsage(false);
    const valid = new Set(mediaAssets.map(x => x.fileId).filter(Boolean));
    selectedMediaIds = new Set([...selectedMediaIds].filter(id => valid.has(id)));
    renderMediaGrid();
    setStatus("mediaLibraryStatus", mediaAssets.length + " media file(s) loaded from " + (folders.length === 1 ? folders[0].label : "all media folders") + "." + usageSummary(), "success");
  } catch (error) {
    console.error("Media library loading failed:", error);
    setStatus("mediaLibraryStatus", error.message || "Could not load the media library.", "error");
  }
}
async function uploadSelectedImages() {
  const files = Array.from($('mediaFileInput').files || []);
  if (!files.length) {
    setStatus('mediaUploadStatus', 'Choose one or more images first.', 'error');
    return;
  }
  const button = $('mediaUploadBtn');
  const input = $('mediaFileInput');
  const folder = $('mediaFolder').value;
  const validFiles = [];
  const failures = [];
  files.forEach(file => {
    if (!allowedTypes.has(file.type)) failures.push(file.name + ': unsupported image format');
    else if (file.size > MAX_IMAGE_BYTES) failures.push(file.name + ': larger than 25 MB');
    else validFiles.push(file);
  });
  if (!validFiles.length) {
    setStatus('mediaUploadStatus', failures.join(' | '), 'error');
    return;
  }

  button.disabled = true;
  input.disabled = true;
  let uploaded = 0;
  try {
    for (let index = 0; index < validFiles.length; index++) {
      const file = validFiles[index];
      setStatus('mediaUploadStatus', 'Uploading ' + (index + 1) + ' of ' + validFiles.length + ': ' + file.name + '…');
      try {
        const authParams = await getUploadAuth();
        const form = new FormData();
        form.append('file', file);
        form.append('fileName', file.name);
        form.append('folder', folder);
        form.append('publicKey', authParams.publicKey);
        form.append('token', authParams.token);
        form.append('expire', String(authParams.expire));
        form.append('signature', authParams.signature);
        form.append('useUniqueFileName', 'true');
        const response = await fetch(UPLOAD_URL, { method: 'POST', body: form });
        const result = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(result.message || result.error || 'ImageKit upload failed (' + response.status + ').');
        uploaded++;
      } catch (error) {
        console.error('ImageKit upload failed for ' + file.name + ':', error);
        failures.push(file.name + ': ' + (error.message || 'upload failed'));
      }
    }
    if (uploaded > 0) {
      if ($('mediaBrowseFolder')) $('mediaBrowseFolder').value = 'all';
      await loadMedia();
    }
    if (failures.length) {
      setStatus('mediaUploadStatus', uploaded + ' of ' + validFiles.length + ' uploaded. Failed: ' + failures.join(' | ') + '. Reselect and retry failed files.', 'error');
    } else {
      input.value = '';
      setStatus('mediaUploadStatus', uploaded + ' image(s) uploaded successfully to ' + folder + '.', 'success');
    }
  } catch (error) {
    console.error('Batch upload failed:', error);
    setStatus('mediaUploadStatus', uploaded + ' image(s) uploaded before the batch stopped: ' + (error.message || 'Please try again.'), 'error');
  } finally {
    button.disabled = false;
    input.disabled = false;
    button.textContent = 'Upload selected images';
  }
}


/* ---------------- IMAGE PICKER FOR CONTENT EDITORS ---------------- */
let pickerElement = null;
let pickerTarget = null;
let pickerMultiple = false;
let pickerAssets = [];
let pickerSelected = new Set();

function ensureMediaPicker() {
  if (pickerElement) return pickerElement;
  pickerElement = document.createElement('div');
  pickerElement.className = 'hidden fixed inset-0 z-[250] bg-black/65 backdrop-blur-sm p-2 sm:p-4 flex items-end sm:items-center justify-center';
  pickerElement.innerHTML = `
    <section class="bg-white w-full max-w-4xl rounded-t-2xl sm:rounded-2xl p-3 sm:p-4 flex flex-col" style="max-height:94dvh">
      <div class="flex items-center justify-between gap-3 mb-3 shrink-0">
        <div><h3 class="font-black text-base text-gray-800">Choose from ImageKit</h3><p id="mediaPickerHint" class="text-[11px] text-gray-500">Select an image</p></div>
        <button type="button" id="mediaPickerClose" class="text-gray-500 text-2xl px-2" aria-label="Close">&times;</button>
      </div>
      <select id="mediaPickerFolder" class="w-full p-3 mb-3 rounded-xl border border-gray-200 bg-gray-50 text-sm shrink-0">
        <option value="/eazylife/projects">Projects</option>
        <option value="/eazylife/products">Products</option>
        <option value="/eazylife/spins">Processed 360° views</option>
        <option value="/eazylife/models">3D models</option>
        <option value="/eazylife/reviews">Reviews</option>
        <option value="/eazylife/website">Website</option>
        <option value="/eazylife/general">General</option>
      </select>
      <div id="mediaPickerGrid" class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3 overflow-y-auto min-h-0 overscroll-contain pb-2" style="flex:1;align-content:start;grid-auto-rows:max-content;min-height:0"></div>
      <div class="flex gap-2 pt-3 shrink-0 border-t border-gray-100">
        <button type="button" id="mediaPickerCancel" class="flex-1 py-3 rounded-lg bg-gray-100 text-gray-700 text-sm font-bold">Cancel</button>
        <button type="button" id="mediaPickerApply" class="flex-1 py-3 rounded-lg bg-gray-900 text-white text-sm font-bold hidden">Add selected images</button>
      </div>
    </section>`;
  document.body.appendChild(pickerElement);
  const close = () => pickerElement.classList.add('hidden');
  pickerElement.querySelector('#mediaPickerClose').addEventListener('click', close);
  pickerElement.querySelector('#mediaPickerCancel').addEventListener('click', close);
  pickerElement.addEventListener('click', event => { if (event.target === pickerElement) close(); });
  pickerElement.querySelector('#mediaPickerFolder').addEventListener('change', loadPickerFolder);
  pickerElement.querySelector('#mediaPickerApply').addEventListener('click', () => applyPickerSelection());
  return pickerElement;
}

function closeMediaPicker() {
  if (pickerElement) pickerElement.classList.add('hidden');
}

function applyPickerSelection(urls) {
  const target = $(pickerTarget);
  if (!target) return closeMediaPicker();
  if (pickerMultiple) {
    const existing = target.value.split('\n').map(value => value.trim()).filter(Boolean);
    const combined = [...existing];
    (urls || [...pickerSelected]).forEach(url => { if (url && !combined.includes(url)) combined.push(url); });
    target.value = combined.join('\n');
  } else {
    target.value = (urls || [pickerSelected.values().next().value])[0] || '';
    updateTargetPreview(pickerTarget);
  }
  target.dispatchEvent(new Event('input', { bubbles: true }));
  closeMediaPicker();
}

function updateTargetPreview(targetId) {
  const input = $(targetId);
  const variantMatch = targetId.match(/^(v\d+)_image$/);
  const previewId = targetId === 'projectCover' ? 'projectCoverPreview' : targetId === 'hImage' ? 'hImagePreview' : variantMatch ? `${variantMatch[1]}_preview` : `${targetId}_preview`;
  const preview = $(previewId);
  if (!input || !preview) return;
  const value = input.value.trim();
  if (!value) {
    preview.classList.add('hidden');
    preview.removeAttribute('src');
    return;
  }
  preview.src = /^https?:\/\//i.test(value) || value.startsWith('../') ? value : '../' + value;
  preview.classList.remove('hidden');
}

async function loadPickerFolder() {
  const grid = $('mediaPickerGrid');
  const folder = $('mediaPickerFolder').value;
  grid.replaceChildren();
  const loading = document.createElement('p');
  loading.className = 'col-span-full text-center text-sm text-gray-500 py-8';
  loading.textContent = 'Loading images…';
  grid.appendChild(loading);
  try {
    const headers = await getWorkerHeaders();
    const response = await fetch(`${WORKER_URL}/files?path=${encodeURIComponent(folder)}`, { headers });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(payload.error || `Could not load images (${response.status}).`);
    const pickerKind = pickerTarget?.endsWith('_spinUrl') ? 'spin' : pickerTarget?.endsWith('_modelUrl') ? 'model' : 'image';
    pickerAssets = normalizeAssets(payload).filter(item => item.type !== 'folder' && mediaKind(item) === pickerKind && (item.url || item.thumbnail));
    grid.replaceChildren();
    if (!pickerAssets.length) {
      const empty = document.createElement('p');
      empty.className = 'col-span-full text-center text-sm text-gray-500 py-8';
      empty.textContent = 'No images found in this folder.';
      grid.appendChild(empty);
      return;
    }
    pickerAssets.forEach((asset, index) => {
      const url = asset.url || asset.thumbnail;
      const name = asset.name || asset.filePath?.split('/').pop() || 'Image';
      const card = document.createElement('button');
      card.type = 'button';
      card.className = 'text-left border rounded-xl overflow-hidden bg-white';
      // Override admin-wide button sizing so the card expands around its preview.
      card.style.cssText = 'display:flex!important;flex-direction:column!important;align-items:stretch!important;width:100%!important;height:auto!important;min-height:0!important;max-height:none!important;padding:0!important;white-space:normal!important;overflow:hidden!important;align-self:start;';
      card.setAttribute('aria-label', `Select ${name}`);
      const kind = mediaKind(asset);
      const preview = document.createElement('div');
      preview.className = 'relative w-full bg-gray-50 overflow-hidden flex items-center justify-center';
      preview.style.cssText = 'width:100%;height:clamp(170px,42vw,280px);min-height:170px;aspect-ratio:1/1;flex:none;';
      if (kind === 'image') {
        const image = document.createElement('img');
        image.src = asset.thumbnail || asset.thumbnailUrl || url;
        image.alt = name;
        image.loading = 'lazy';
        image.className = 'w-full h-full object-contain p-2';
        image.style.cssText = 'display:block;width:100%;height:100%;max-width:none;object-fit:contain;';
        preview.appendChild(image);
      } else if (kind === 'spin') {
        const image = document.createElement('img');
        image.alt = 'First frame preview of ' + name;
        image.hidden = true;
        image.className = 'w-full h-full object-contain';
        const fallback = document.createElement('span');
        fallback.className = 'p-2 text-xs text-center text-gray-600';
        fallback.textContent = 'Loading 360° preview…';
        preview.append(image, fallback);
        loadSpinPreview(asset, image, fallback);
        const tag = document.createElement('span');
        tag.className = 'absolute right-2 bottom-2 rounded-full bg-emerald-800 text-white text-[10px] font-bold px-2 py-1';
        tag.textContent = '↻ 360°';
        preview.appendChild(tag);
      } else if (kind === 'model') {
        const host = document.createElement('div');
        host.className = 'w-full h-full min-h-0';
        const fallback = document.createElement('span');
        fallback.className = 'absolute inset-0 flex items-center justify-center p-2 text-xs text-center text-gray-600';
        fallback.textContent = 'Loading 3D preview…';
        preview.append(host, fallback);
        loadModelThumbnail(asset, host, fallback);
        const tag = document.createElement('span');
        tag.className = 'absolute right-2 bottom-2 rounded-full bg-emerald-800 text-white text-[10px] font-bold px-2 py-1';
        tag.textContent = '3D';
        preview.appendChild(tag);
      } else {
        preview.className += ' bg-gray-900 text-white';
        preview.textContent = 'FILE';
      }
      const label = document.createElement('span');
      label.className = 'block min-h-10 p-2 text-[11px] leading-4 font-semibold text-gray-700 break-words';
      label.textContent = name;
      card.append(preview, label);
      const refreshSelected = () => {
        const chosen = pickerSelected.has(url);
        card.classList.toggle('border-teal-500', chosen);
        card.classList.toggle('ring-2', chosen);
        card.classList.toggle('ring-teal-300', chosen);
      };
      card.addEventListener('click', () => {
        if (pickerMultiple) {
          if (pickerSelected.has(url)) pickerSelected.delete(url);
          else pickerSelected.add(url);
          refreshSelected();
          $('mediaPickerApply').textContent = `Add selected images (${pickerSelected.size})`;
          $('mediaPickerApply').disabled = pickerSelected.size === 0;
        } else {
          applyPickerSelection([url]);
        }
      });
      refreshSelected();
      grid.appendChild(card);
    });
  } catch (error) {
    grid.replaceChildren();
    const message = document.createElement('p');
    message.className = 'col-span-full text-center text-sm text-red-600 py-8';
    message.textContent = error.message || 'Could not load images.';
    grid.appendChild(message);
  }
}

function openMediaPicker(targetId, multiple = false, folderOverride = '') {
  if (!currentUser) {
    alert('Please log in as an administrator first.');
    return;
  }
  pickerTarget = targetId;
  pickerMultiple = multiple;
  pickerSelected = new Set();
  const modal = ensureMediaPicker();
  $('mediaPickerHint').textContent = multiple ? 'Tap images to select several, then add them to the gallery.' : 'Choose one image for this image field.';
  $('mediaPickerApply').classList.toggle('hidden', !multiple);
  $('mediaPickerApply').disabled = true;
  $('mediaPickerApply').textContent = 'Add selected images';
  $('mediaPickerFolder').value = folderOverride || (targetId.endsWith('_spinUrl') ? '/eazylife/spins' : targetId.endsWith('_modelUrl') ? '/eazylife/models' : targetId.startsWith('v') ? '/eazylife/products' : targetId.startsWith('rv') ? '/eazylife/reviews' : '/eazylife/projects');
  modal.classList.remove('hidden');
  loadPickerFolder();
}

document.addEventListener('click', event => {
  const button = event.target.closest('[data-media-pick]');
  if (button) openMediaPicker(button.dataset.mediaPick, button.dataset.mediaMultiple === 'true', button.dataset.mediaFolder || '');
});
$('projectCover')?.addEventListener('input', () => updateTargetPreview('projectCover'));
$('projectResetBtn')?.addEventListener('click', () => setTimeout(() => updateTargetPreview('projectCover'), 0));
$('projectForm')?.addEventListener('reset', () => setTimeout(() => updateTargetPreview('projectCover'), 0));
$('rvCoverImage')?.addEventListener('input', () => updateTargetPreview('rvCoverImage'));
$('hImage')?.addEventListener('input', () => updateTargetPreview('hImage'));
$('heroForm')?.addEventListener('reset', () => setTimeout(() => updateTargetPreview('hImage'), 0));
$('reviewAddForm')?.addEventListener('reset', () => setTimeout(() => updateTargetPreview('rvCoverImage'), 0));

$('mediaUploadBtn')?.addEventListener('click', uploadSelectedImages);
$('mediaRefreshBtn')?.addEventListener('click', loadMedia);
$('mediaFolder')?.addEventListener('change', loadMedia);
document.querySelector('[data-tab="media"]')?.addEventListener('click', () => {
  if (currentUser) loadMedia();
});

onAuthStateChanged(auth, user => {
  currentUser = user;
  if (!user) {
    loadedOnce = false;
    setStatus('mediaLibraryStatus', 'Log in as an administrator to browse media.');
  } else if (!loadedOnce) {
    loadedOnce = true;
  }
});
