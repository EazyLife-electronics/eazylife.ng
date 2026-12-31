// Activates the complete seasonal experience on the public EazyLife website.
// The shared engine handles live palettes, the greeting banner, decorations,
// optional effects, appearance mode and cached/offline fallback.
import { initFirebase } from "./firebase.mjs";
import { doc, getDoc } from "https://www.gstatic.com/firebasejs/10.12.0/firebase-firestore.js";
import { initTheme } from "./theme-engine.js";

initTheme({
  surface: "shop",
  getSettings: async () => {
    try {
      const { db } = initFirebase();
      const snapshot = await getDoc(doc(db, "siteSettings", "theme"));
      return snapshot.exists() ? snapshot.data() : null;
    } catch (error) {
      console.warn("[EazyLife theme] Could not load published settings; using the saved calendar settings.", error);
      // Returning undefined preserves the cached settings during a network failure.
      return undefined;
    }
  }
});
