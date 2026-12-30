// Shows the current festival greeting on the public pages.
import { initFirebase } from "./firebase.mjs";
import { doc, getDoc } from "https://www.gstatic.com/firebasejs/10.12.0/firebase-firestore.js";
import { normalize, resolveTheme, eventById } from "./theme-engine.js";

async function show() {
  let raw = null;
  try {
    const snap = await getDoc(doc(initFirebase().db, "siteSettings", "theme"));
    if (snap.exists()) raw = snap.data();
  } catch (e) { console.warn("Theme settings unavailable, using calendar", e); }

  const settings = normalize(raw);
  const event = eventById(resolveTheme(settings).id);
  if (!event || !settings.banner) return;

  const bar = document.createElement("div");
  bar.style.cssText = "display:flex;align-items:center;justify-content:center;gap:10px;padding:8px 12px;background:#10231f;color:#fff;font:600 14px system-ui,sans-serif;text-align:center;border-bottom:3px solid " + (event.colors?.accent || "#00B09B");
  const icon = new Image();
  icon.src = new URL("../eazylife-brand-kit/seasonal-icons/" + event.id.replace(/-/g, "_") + ".png", import.meta.url).href;
  icon.alt = "";
  icon.width = icon.height = 34;
  icon.style.borderRadius = "8px";
  icon.onerror = () => icon.remove();
  const text = document.createElement("span");
  text.textContent = settings.greetings[event.id] || event.greeting || event.name;
  bar.append(icon, text);
  document.body.prepend(bar);
}
show();
