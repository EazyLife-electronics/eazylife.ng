// js/store.mjs
// Firestore data layer shared by shop.html and the admin dashboard.
// Inventory-aware order status changes are performed transactionally.

import { initFirebase } from './firebase.mjs';
import {
  collection, doc, getDocs, getDoc, addDoc, setDoc, updateDoc, deleteDoc,
  onSnapshot, query, orderBy, where, Timestamp, serverTimestamp, runTransaction
} from "https://www.gstatic.com/firebasejs/10.12.0/firebase-firestore.js";

const { db } = initFirebase();

/* ---------------- ADMIN ERROR FEEDBACK ---------------- */
// Many Admin buttons intentionally use fire-and-forget async handlers. If an async
// action rejects without a local catch, the browser otherwise only shows a console
// error, making the button look like it did nothing. Surface the real error to the
// logged-in Admin while keeping the underlying rejection visible in the console.
if (typeof window !== 'undefined' &&
    (location.pathname.endsWith('/admin/') || location.pathname.endsWith('/admin/index.html'))) {
  window.addEventListener('unhandledrejection', (event) => {
    const reason = event.reason;
    const message = reason?.message || String(reason || 'Unknown error');
    console.error('Admin action failed:', reason);

    if (typeof window.alert === 'function') {
      window.alert(`Action failed: ${message}`);
    }

    event.preventDefault();
  });
}

/* ---------------- PRODUCTS ---------------- */

// Public pages share one short-lived cache so each page view does not re-read
// the whole products collection (Firestore free tier allows 50k reads/day).
const PRODUCTS_CACHE_KEY = 'eazylife_products_v1';
const PRODUCTS_CACHE_MS = 5 * 60 * 1000;

export async function getProducts({ forceRefresh = false } = {}) {
  const isAdminPage = typeof location !== 'undefined' && location.pathname.includes('/admin/');
  if (!isAdminPage && !forceRefresh) {
    try {
      const cached = JSON.parse(sessionStorage.getItem(PRODUCTS_CACHE_KEY) || 'null');
      if (cached && Array.isArray(cached.items) && Date.now() - cached.at < PRODUCTS_CACHE_MS) return cached.items;
    } catch (_) {}
  }
  const snap = await getDocs(collection(db, 'products'));
  const items = snap.docs.map(d => ({ id: d.id, ...d.data() }));
  if (!isAdminPage) {
    try { sessionStorage.setItem(PRODUCTS_CACHE_KEY, JSON.stringify({ at: Date.now(), items })); } catch (_) {}
  }
  return items;
}

export function watchProducts(callback) {
  return onSnapshot(collection(db, 'products'), (snap) => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}

function verifySavedProductMedia(saved, expected) {
  const variants = Array.isArray(expected?.variants) ? expected.variants : [];
  const savedVariants = Array.isArray(saved?.variants) ? saved.variants : [];
  for (let i = 0; i < variants.length; i++) {
    const wanted = variants[i] || {};
    const actual = savedVariants.find(v => v?.id && v.id === wanted.id) || savedVariants[i] || {};
    const wantedImages = [...new Set([...(Array.isArray(wanted.images) ? wanted.images : []), wanted.image].filter(Boolean))];
    const actualImages = [...new Set([...(Array.isArray(actual.images) ? actual.images : []), actual.image].filter(Boolean))];
    const missingImages = wantedImages.filter(url => !actualImages.includes(url));
    const missingFields = ['spinUrl', 'modelUrl'].filter(key => wanted[key] && actual[key] !== wanted[key]);
    if (missingImages.length || missingFields.length) {
      const details = [
        missingImages.length ? missingImages.length + ' product photo(s)' : '',
        ...missingFields.map(key => key === 'spinUrl' ? '360° view' : '3D model')
      ].filter(Boolean).join(', ');
      throw new Error('Firestore did not return the saved ' + details + ' for variant ' + (i + 1) + '. The product was not confirmed as saved. Please retry; if it repeats, check Firestore permissions and the document data.');
    }
  }
}

export async function addProduct(product) {
  const created = await addDoc(collection(db, 'products'), product);
  const saved = await getDoc(created);
  if (!saved.exists()) throw new Error('Product was created but could not be read back for verification.');
  verifySavedProductMedia(saved.data(), product);
  return created;
}

export async function updateProduct(id, updates) {
  const ref = doc(db, 'products', id);
  await updateDoc(ref, updates);
  const saved = await getDoc(ref);
  if (!saved.exists()) throw new Error('Product update completed but the product could not be read back.');
  verifySavedProductMedia(saved.data(), updates);
  return saved;
}

export async function deleteProduct(id) {
  return deleteDoc(doc(db, 'products', id));
}

/* ---------------- ORDERS ---------------- */

function generateTrackingCode() {
  // 10 characters from a 31-symbol alphabet (~8e14 combinations), drawn from the
  // browser's cryptographic RNG. Rejection sampling avoids modulo bias.
  // Older 6-character codes (EZ-XXXXXX) still work for lookups.
  const alphabet = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';
  const limit = 256 - (256 % alphabet.length);
  let code = 'EZ-';
  while (code.length < 13) {
    const bytes = new Uint8Array(16);
    crypto.getRandomValues(bytes);
    for (const b of bytes) {
      if (b < limit && code.length < 13) code += alphabet[b % alphabet.length];
    }
  }
  return code;
}

function variantLabelForOrder(v, index) {
  const bits = [v?.processor, v?.ram, v?.rom, v?.color].filter(Boolean);
  return bits.length ? bits.join(' / ') : `Variant ${index + 1}`;
}

async function resolveOrderItems(items, { enforceCatalogPrice = false } = {}) {
  const productsSnap = await getDocs(collection(db, 'products'));
  const products = new Map(productsSnap.docs.map(d => [d.id, { id: d.id, ...d.data() }]));

  return (items || []).map(item => {
    if (!item?.productId) return item;

    if (item.variantId) {
      if (!enforceCatalogPrice) return item;
      const product = products.get(item.productId);
      const variant = (Array.isArray(product?.variants) ? product.variants : []).find(v => v.id === item.variantId);
      if (!product || !variant) throw new Error(`A selected project kit item is no longer available in the catalogue. Please refresh the kit page.`);
      const currentPrice = Number(variant.promoPrice > 0 ? variant.promoPrice : variant.price || 0);
      if (Number(item.price) !== currentPrice) throw new Error(`The catalogue price for ${product.name} has changed. Please refresh the kit page and review the updated total.`);
      return { ...item, name: product.name || item.name, variant: variantLabelForOrder(variant, (product.variants || []).indexOf(variant)), price: currentPrice, sku: variant.sku || '' };
    }

    const product = products.get(item.productId);
    const variants = Array.isArray(product?.variants) ? product.variants : [];
    const wanted = String(item.variant || '').trim().toLowerCase();
    const matches = variants.map((v, index) => ({ v, index }))
      .filter(({ v, index }) => variantLabelForOrder(v, index).trim().toLowerCase() === wanted);

    if (matches.length !== 1) {
      throw new Error(`This order item could not be matched to a unique product variant: ${item.name || item.productId} (${item.variant || 'variant not specified'}). Please refresh the catalog and try again.`);
    }

    const { v } = matches[0];
    if (!v.id) {
      throw new Error(`The selected variant for ${item.name || item.productId} has no variant ID. Please edit and save that product before ordering.`);
    }

    return { ...item, variantId: v.id, sku: v.sku || '' };
  });
}

export async function placeOrder(order) {
  const trackingCode = generateTrackingCode();
  const items = await resolveOrderItems(order.items || [], { enforceCatalogPrice: order.orderType === 'project_kit' });
  await setDoc(doc(db, 'orders', trackingCode), {
    ...order,
    items,
    trackingCode,
    status: 'new',
    inventoryApplied: false,
    inventoryReturned: false,
    createdAt: serverTimestamp()
  });
  return trackingCode;
}

export async function getOrderByTrackingCode(code) {
  const snap = await getDoc(doc(db, 'orders', code.trim().toUpperCase()));
  return snap.exists() ? { id: snap.id, ...snap.data() } : null;
}

// Links an order to the delivery record created for it, so the public
// tracking page can fetch that one delivery directly by ID (a plain `get`,
// same trust model as order lookup) instead of needing broader read access
// to the deliveries collection.
export async function linkOrderToDelivery(orderId, deliveryId) {
  await updateDoc(doc(db, 'orders', orderId), { deliveryId });
}

// Public read: anyone with an order's tracking code can already see that
// order's full details (see the `orders` Firestore rule), so exposing the
// one delivery record it links to is the same trust boundary, not a new one.
export async function getDelivery(deliveryId) {
  if (!deliveryId) return null;
  const snap = await getDoc(doc(db, 'deliveries', deliveryId));
  return snap.exists() ? { id: snap.id, ...snap.data() } : null;
}

export function watchOrders(callback) {
  const q = query(collection(db, 'orders'), orderBy('createdAt', 'desc'));
  return onSnapshot(q, (snap) => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}

function isConfirmedStatus(status) {
  return ['confirmed', 'shipped', 'delivered'].includes(String(status || '').toLowerCase());
}

function isReversalStatus(status) {
  return ['cancelled', 'returned'].includes(String(status || '').toLowerCase());
}

/*
 * Firestore transactions require all reads to happen before any writes.
 * Read and validate every affected product first, then perform the writes.
 * This also guarantees that a multi-item order cannot partially change stock.
 */
async function applyOrderInventory(tx, order, direction) {
  const items = Array.isArray(order.items) ? order.items : [];
  const grouped = new Map();

  for (const item of items) {
    if (!item?.productId || !item?.variantId) {
      throw new Error(`Order ${order.id || order.trackingCode || ''} contains an item without a variant ID. Inventory cannot be changed safely.`.trim());
    }
    const qty = Math.max(0, parseInt(item.quantity, 10) || 0);
    if (!qty) continue;
    const key = `${item.productId}::${item.variantId}`;
    const current = grouped.get(key) || { productId: item.productId, variantId: item.variantId, quantity: 0, item };
    current.quantity += qty;
    grouped.set(key, current);
  }

  const changes = [];

  // READ PHASE — no transaction writes before all product reads finish.
  for (const entry of grouped.values()) {
    const productRef = doc(db, 'products', entry.productId);
    const productSnap = await tx.get(productRef);
    if (!productSnap.exists()) throw new Error(`Product ${entry.item.name || entry.productId} no longer exists.`);

    const product = productSnap.data();
    const variants = Array.isArray(product.variants) ? [...product.variants] : [];
    const index = variants.findIndex(v => v.id === entry.variantId);
    if (index < 0) throw new Error(`Variant for ${entry.item.name || entry.productId} no longer exists.`);

    const current = Math.max(0, Number(variants[index].stockQty || 0));
    const delta = direction > 0 ? -entry.quantity : entry.quantity;
    const next = current + delta;
    if (next < 0) {
      throw new Error(`Insufficient stock for ${entry.item.name || product.name || 'product'} (${entry.item.variant || entry.variantId}). Current stock: ${current}, requested: ${entry.quantity}.`);
    }

    variants[index] = { ...variants[index], stockQty: next, inStock: next > 0 };
    changes.push({
      productRef,
      product,
      variants,
      index,
      current,
      next,
      delta,
      item: entry.item,
      productId: entry.productId,
      variantId: entry.variantId
    });
  }

  // WRITE PHASE — only after every read and stock check succeeded.
  for (const change of changes) {
    tx.update(change.productRef, {
      variants: change.variants,
      inStock: change.variants.some(v => Number(v.stockQty || 0) > 0)
    });

    const movementRef = doc(collection(db, 'inventoryMovements'));
    tx.set(movementRef, {
      productId: change.productId,
      variantId: change.variantId,
      sku: change.variants[change.index].sku || change.item.sku || '',
      productName: change.product.name || change.item.name || '',
      variantLabel: change.item.variant || variantLabelForOrder(change.variants[change.index], change.index),
      type: direction > 0 ? 'sale' : 'return',
      quantity: change.delta,
      previousQty: change.current,
      newQty: change.next,
      reason: direction > 0 ? 'Customer order confirmed' : 'Order cancelled/returned',
      reference: order.trackingCode || order.id || '',
      orderId: order.id || order.trackingCode || '',
      createdAt: serverTimestamp()
    });
  }
}

export async function updateOrderStatus(id, status) {
  const orderRef = doc(db, 'orders', id);

  return runTransaction(db, async tx => {
    const snap = await tx.get(orderRef);
    if (!snap.exists()) throw new Error('Order no longer exists.');

    const order = { id, ...snap.data() };
    const oldStatus = String(order.status || '').toLowerCase();
    const newStatus = String(status || '').toLowerCase();

    if (!newStatus) throw new Error('Order status is required.');
    if (oldStatus === newStatus) return;

    const shouldDeduct = isConfirmedStatus(newStatus) && !isConfirmedStatus(oldStatus) && order.inventoryApplied !== true;
    const shouldRestore = isReversalStatus(newStatus) && order.inventoryApplied === true && order.inventoryReturned !== true;

    if (shouldDeduct) {
      await applyOrderInventory(tx, order, 1);
      tx.update(orderRef, { status: newStatus, inventoryApplied: true, inventoryReturned: false, inventoryAppliedAt: serverTimestamp() });
      return;
    }

    if (shouldRestore) {
      await applyOrderInventory(tx, order, -1);
      tx.update(orderRef, { status: newStatus, inventoryReturned: true, inventoryReturnedAt: serverTimestamp() });
      return;
    }

    tx.update(orderRef, { status: newStatus });
  });
}

export async function cancelOrder(id, { reason = null, customerNote = null, internalNote = null } = {}) {
  const orderRef = doc(db, 'orders', id);
  return runTransaction(db, async tx => {
    const snap = await tx.get(orderRef);
    if (!snap.exists()) throw new Error('Order no longer exists.');
    const order = { id, ...snap.data() };
    const alreadyCancelled = String(order.status || '').toLowerCase() === 'cancelled';
    if (!alreadyCancelled && order.inventoryApplied === true && order.inventoryReturned !== true) {
      await applyOrderInventory(tx, order, -1);
    }
    tx.update(orderRef, {
      status: 'cancelled',
      cancelReason: reason,
      cancelCustomerNote: customerNote,
      cancelInternalNote: internalNote,
      cancelledAt: serverTimestamp(),
      ...(order.inventoryApplied === true && order.inventoryReturned !== true ? { inventoryReturned: true, inventoryReturnedAt: serverTimestamp() } : {})
    });
  });
}

/* ---------------- HEROES ---------------- */

export async function getHeroes() {
  const q = query(collection(db, 'heroes'), orderBy('order', 'asc'));
  const snap = await getDocs(q);
  return snap.docs.map(d => ({ id: d.id, ...d.data() }));
}

export function watchHeroes(callback) {
  const q = query(collection(db, 'heroes'), orderBy('order', 'asc'));
  return onSnapshot(q, (snap) => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}

export async function addHero(hero) {
  return addDoc(collection(db, 'heroes'), hero);
}

export async function updateHero(id, updates) {
  return updateDoc(doc(db, 'heroes', id), updates);
}

export async function deleteHero(id) {
  return deleteDoc(doc(db, 'heroes', id));
}


/* ---------------- ENGINEERING PROJECTS ---------------- */
// Admin watches all records. Public reads are restricted by Firestore rules
// to published records whose publishAt timestamp has arrived.
export function watchProjects(callback) {
  return onSnapshot(collection(db, 'projects'), snap => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}
export async function getPublishedProjects() {
  // Scheduled projects stay private until an authenticated admin session
  // promotes them to status "published".
  const q = query(collection(db, 'projects'), where('status', '==', 'published'));
  const snap = await getDocs(q);
  return snap.docs.map(d => ({ id: d.id, ...d.data() }));
}
export async function addProject(project) {
  return addDoc(collection(db, 'projects'), project);
}
export async function updateProject(id, updates) {
  return updateDoc(doc(db, 'projects', id), updates);
}
export async function deleteProject(id) {
  return deleteDoc(doc(db, 'projects', id));
}

/* ---------------- REVIEWS ---------------- */

export async function getApprovedReviews() {
  // Public pages request only approved records. Pending submissions remain private.
  const approvedQuery = query(collection(db, 'reviews'), where('approved', '==', true));
  const snap = await getDocs(approvedQuery);
  return snap.docs.map(d => ({ id: d.id, ...d.data() }));
}

export function watchReviews(callback) {
  return onSnapshot(collection(db, 'reviews'), (snap) => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}

export async function addReview(review) {
  return addDoc(collection(db, 'reviews'), {
    ...review,
    createdAt: review.createdAt || serverTimestamp(),
    adminReviewed: review.approved === true,
    ...(review.approved === true ? { adminReviewedAt: serverTimestamp() } : {})
  });
}

export async function updateReview(id, updates) {
  return updateDoc(doc(db, 'reviews', id), updates);
}

export async function setReviewApproval(id, approved) {
  return updateDoc(doc(db, 'reviews', id), {
    approved: approved === true,
    adminReviewed: true,
    adminReviewedAt: serverTimestamp()
  });
}

export async function markReviewHandled(id) {
  return updateDoc(doc(db, 'reviews', id), {
    adminReviewed: true,
    adminReviewedAt: serverTimestamp()
  });
}

export async function deleteReview(id) {
  return deleteDoc(doc(db, 'reviews', id));
}

/* ---------------- SOURCING REQUESTS ---------------- */

export async function placeRequest(request) {
  return addDoc(collection(db, 'requests'), {
    ...request,
    status: 'new',
    createdAt: serverTimestamp()
  });
}

export function watchRequests(callback) {
  const q = query(collection(db, 'requests'), orderBy('createdAt', 'desc'));
  return onSnapshot(q, (snap) => {
    callback(snap.docs.map(d => ({ id: d.id, ...d.data() })));
  });
}

export async function updateRequestStatus(id, status) {
  return updateDoc(doc(db, 'requests', id), { status });
}

/* ---------------- SETTINGS ---------------- */

export async function getSettings() {
  const snap = await getDoc(doc(db, 'settings', 'site'));
  return snap.exists() ? snap.data() : {};
}

export async function saveSettings(settings) {
  return setDoc(doc(db, 'settings', 'site'), settings, { merge: true });
}

/* ---------------- INVENTORY ADMIN TAB ---------------- */
if (location.pathname.endsWith('/admin/') || location.pathname.endsWith('/admin/index.html')) {
  const setupInventoryTab = async () => {
    const tabs = document.querySelector('.tab-btn')?.parentElement;
    if (!tabs || document.getElementById('inventoryTabBtn')) return;
    const button = document.createElement('button');
    button.id = 'inventoryTabBtn';
    button.dataset.tab = 'inventory';
    button.className = 'tab-btn px-5 py-2 rounded-full text-xs font-bold bg-gray-100';
    button.textContent = 'Inventory';
    tabs.insertBefore(button, tabs.children[1] || null);
    const panel = document.createElement('div');
    panel.id = 'panel-inventory';
    panel.className = 'tab-panel hidden';
    panel.innerHTML = '<div id="inventoryContent"></div>';
    const anchor = document.getElementById('panel-heroes');
    if (anchor) anchor.parentElement.insertBefore(panel, anchor);
    const { initInventory } = await import('../admin/js/inventory.mjs');
    let stop = null;
    button.addEventListener('click', () => {
      document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('tab-active'));
      button.classList.add('tab-active');
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.add('hidden'));
      panel.classList.remove('hidden');
      if (!stop) stop = initInventory();
    });
    document.querySelectorAll('.tab-btn:not(#inventoryTabBtn)').forEach(other => other.addEventListener('click', () => {
      if (stop) { stop(); stop = null; }
    }));
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', setupInventoryTab, { once: true });
  else setupInventoryTab();
}
