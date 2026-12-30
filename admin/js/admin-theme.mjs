// Seasonal theme controls embedded in the authenticated admin dashboard.
// The main admin app has already verified the current user; do not run a
// second auth listener or a separate approval check here.
import { doc, getDoc, setDoc, serverTimestamp } from "https://www.gstatic.com/firebasejs/10.12.0/firebase-firestore.js";
import { EVENTS, normalize } from "../../js/theme-engine.js";

let initialized = false;

export async function initAdminTheme(db, user) {
  if (initialized) return;
  const form = document.getElementById("themeForm");
  const status = document.getElementById("themeStatus");
  if (!form || !status || !db || !user) return;
  initialized = true;

  const $ = id => document.getElementById(id);
  const settingsRef = doc(db, "siteSettings", "theme");
  let settings;

  const showError = (prefix, error) => {
    const code = error?.code ? " (" + error.code + ")" : "";
    status.textContent = prefix + ": " + (error?.message || "Unknown error") + code;
    status.className = "text-xs text-red-600";
    console.error("[EazyLife theme]", prefix, error);
  };

  try {
    const snapshot = await getDoc(settingsRef);
    settings = normalize(snapshot.exists() ? snapshot.data() : null);

    for (const event of EVENTS) {
      $("themeManualId").add(new Option(event.name, event.id));
      const card = document.createElement("details");
      card.className = "rounded-xl border border-gray-200 bg-gray-50 p-3";
      card.dataset.id = event.id;

      const summary = document.createElement("summary");
      summary.className = "font-bold text-sm cursor-pointer";
      summary.textContent = event.name;
      card.append(summary);

      const enabledLabel = document.createElement("label");
      enabledLabel.className = "flex items-center gap-2 text-xs text-gray-700 mt-3";
      const enabled = document.createElement("input");
      enabled.type = "checkbox";
      enabled.className = "theme-event-enabled";
      enabled.checked = settings.enabled[event.id] ?? event.defaultOn !== false;
      enabledLabel.append(enabled, document.createTextNode("Allow this event"));
      card.append(enabledLabel);

      const dates = document.createElement("div");
      dates.className = "grid grid-cols-2 gap-2 mt-2";
      dates.innerHTML = '<label class="text-[11px] text-gray-500">Start date<input type="date" class="theme-event-from mt-1 w-full p-2 rounded-lg border border-gray-200 bg-white"></label><label class="text-[11px] text-gray-500">End date<input type="date" class="theme-event-to mt-1 w-full p-2 rounded-lg border border-gray-200 bg-white"></label>';
      dates.querySelector(".theme-event-from").value = settings.ranges[event.id]?.from || "";
      dates.querySelector(".theme-event-to").value = settings.ranges[event.id]?.to || "";
      card.append(dates);
      $("themeEvents").append(card);
    }

    $("themeMode").value = settings.mode;
    $("themeManualId").value = settings.manualId;
    $("themeManualUntil").value = settings.manualUntil;
    $("themeHijri").value = String(settings.hijriOffset);
    $("themeBanner").checked = settings.banner;
    $("themeDecor").checked = settings.decor;
    $("themeEffects").checked = settings.effects;
    form.hidden = false;
    status.textContent = "Settings loaded";
    status.className = "text-xs text-green-700";
  } catch (error) {
    showError("Could not load theme settings", error);
    return;
  }

  form.addEventListener("submit", async event => {
    event.preventDefault();
    const next = {
      ...settings,
      mode: $("themeMode").value,
      manualId: $("themeManualId").value,
      manualUntil: $("themeManualUntil").value,
      hijriOffset: Number($("themeHijri").value),
      banner: $("themeBanner").checked,
      decor: $("themeDecor").checked,
      effects: $("themeEffects").checked,
      enabled: {},
      ranges: {}
    };

    for (const card of $("themeEvents").children) {
      const id = card.dataset.id;
      const from = card.querySelector(".theme-event-from").value;
      const to = card.querySelector(".theme-event-to").value;
      next.enabled[id] = card.querySelector(".theme-event-enabled").checked;
      if (from || to) {
        if (!from || !to || from > to) {
          status.textContent = "Check the start and end dates for " + (EVENTS.find(item => item.id === id)?.name || id);
          status.className = "text-xs text-red-600";
          return;
        }
        next.ranges[id] = { from, to };
      }
    }

    if (next.mode === "manual" && !next.manualId) {
      status.textContent = "Choose a manual event.";
      status.className = "text-xs text-red-600";
      return;
    }

    status.textContent = "Publishing…";
    status.className = "text-xs text-gray-500";
    try {
      const normalized = normalize(next);
      await setDoc(settingsRef, {
        ...normalized,
        updatedAt: serverTimestamp(),
        updatedByUid: user.uid
      });
      settings = normalized;
      status.textContent = "Theme published successfully.";
      status.className = "text-xs text-green-700";
    } catch (error) {
      showError("Could not publish theme", error);
    }
  });
}
