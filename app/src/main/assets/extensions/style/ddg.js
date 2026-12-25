// The browser's own colours on DuckDuckGo: light, dark, or pure black in private tabs. With a theme
// on, the theme's (sent by the browser to look.js; only colours, sizes and names from a short list).
(() => {
  let incognito = false;
  try { incognito = browser.extension.inIncognitoContext; } catch (e) {}
  const night = matchMedia("(prefers-color-scheme: dark)");
  const palettes = {
    incognito: { dark: true, bg: "#000000", card: "#111113", field: "#1C1C1E", line: "#2C2C2E", text: "#E8EAED", mute: "#BDC1C6", faint: "#9AA0A6", accent: "#C58AF9", title: "#C58AF9", visited: "#D7AEFB" },
    dark: { dark: true, bg: "#202124", card: "#292A2D", field: "#303134", line: "#3C4043", text: "#E8EAED", mute: "#BDC1C6", faint: "#9AA0A6", accent: "#8AB4F8", title: "#8AB4F8", visited: "#C58AF9" },
    light: { dark: false, bg: "#FFFFFF", card: "#F8F9FA", field: "#F1F3F4", line: "#DADCE0", text: "#202124", mute: "#5F6368", faint: "#80868B", accent: "#1A73E8", title: "#1A73E8", visited: "#681DA8" },
  };
  const COLORS = ["bg", "card", "field", "line", "text", "mute", "accent", "title", "visited"];
  const RESULTS = ["cards", "outlines", "lines"];
  const FONTS = { inter: ["inter_regular", "inter_semibold"], manrope: ["theme_manrope_regular", "theme_manrope_bold"], pixel: ["theme_pixelify_regular", "theme_pixelify_bold"], bricolage: ["theme_bricolage_regular", "theme_bricolage_bold"], dots: ["theme_grotesk_regular", "theme_grotesk_medium"] };

  // The theme's look; null: the browser's own.
  let look = null;
  const number = (v, max) => (Number.isInteger(v) && v >= 0 && v <= max ? v : 0);
  const palette = (p) => {
    if (!p || typeof p.dark !== "boolean" || !COLORS.every((k) => /^#[0-9A-F]{6}$/.test(p[k]))) return null;
    const out = { dark: p.dark, faint: p.mute };
    for (const k of COLORS) out[k] = p[k];
    return out;
  };
  const read = (l) => {
    if (incognito || !l) return null;
    const light = palette(l.light);
    const dark = palette(l.dark);
    if (!light || !dark) return null;
    return {
      light, dark,
      corner: number(l.corner, 40),
      border: number(l.border, 4),
      hard: l.hard === true,
      results: RESULTS.includes(l.results) ? l.results : "cards",
      font: Object.keys(FONTS).includes(l.font) ? l.font : "inter",
    };
  };

  const root = document.documentElement;
  const current = () => (incognito ? palettes.incognito : (look || palettes)[night.matches ? "dark" : "light"]);
  const isDark = () => current().dark;
  const set = (k, v) => { document.cookie = k + "=" + v + "; path=/; max-age=31536000; secure; samesite=lax"; };

  // DuckDuckGo marks its own dark theme on the page; the page can still come in the one from before.
  const theme = () => {
    for (const c of ["dark-bg", "dark-header"]) if (root.classList.contains(c) !== isDark()) root.classList.toggle(c, isDark());
  };
  const paint = () => {
    const p = current();
    for (const [k, v] of Object.entries(p)) if (k !== "dark") root.style.setProperty("--sw-" + k, v);
    const corner = look ? look.corner : 18;
    root.style.setProperty("--sw-corner", corner + "px");
    root.style.setProperty("--sw-round", (look ? Math.min(corner, 24) : 24) + "px");
    root.style.setProperty("--sw-small", (look ? Math.min(corner, 10) : 10) + "px");
    root.style.setProperty("--sw-border", Math.max(1, look ? look.border : 1) + "px");
    for (const r of RESULTS) root.classList.toggle("sw-" + r, !!look && r !== "cards" && r === look.results);
    root.classList.toggle("sw-hard", !!look && look.hard && look.results !== "lines");
    root.style.colorScheme = isDark() ? "dark" : "light";
    // Its own setting (kept as a cookie, from the next page on) goes along.
    set("ae", isDark() ? "d" : "-1");
    theme();
    letters(look ? look.font : "inter");
  };

  // The browser's font: Inter, or the theme's.
  const loaded = new Set();
  const letters = (name) => {
    root.style.setProperty("--sw-font", '"SonderWeb ' + name + '"');
    if (loaded.has(name)) return;
    loaded.add(name);
    FONTS[name].forEach((file, i) => {
      new FontFace("SonderWeb " + name, "url(" + browser.runtime.getURL("fonts/" + file + ".ttf") + ")", { weight: i ? "600" : "400" })
        .load().then((f) => document.fonts.add(f)).catch(() => {});
    });
  };

  // look.js puts the look here before the page starts; on an open page it comes when it changes.
  const wear = (l) => {
    const next = read(l);
    if (JSON.stringify(next) === JSON.stringify(look)) return;
    look = next;
    paint();
  };
  globalThis.sonderLook = { wear };
  if (globalThis.sonderLookFirst !== undefined) look = read(globalThis.sonderLookFirst);
  paint();
  root.classList.add("sw-look");
  // The browser went light or dark while the page is open.
  night.addEventListener("change", paint);
  if (!incognito) {
    browser.storage.local.get("look").then((s) => wear(s.look)).catch(() => {});
    browser.storage.onChanged.addListener((c, area) => { if (area === "local" && c.look) wear(c.look.newValue); });
  }

  // No ads (also its own setting).
  set("1", "-1");

  // The tab you're on (All, Images, …) in the accent colour. DuckDuckGo only marks it with
  // generated class names, so it's found by the link's own address.
  let queued = false;
  const mark = () => {
    queued = false;
    theme();
    const here = new URLSearchParams(location.search).get("ia") || "web";
    document.querySelectorAll("#react-duckbar a[href]").forEach((a) => {
      const ia = new URL(a.href, location.href).searchParams.get("ia");
      a.classList.toggle("sw-on", ia === here);
    });
  };
  new MutationObserver(() => {
    if (!queued) { queued = true; requestAnimationFrame(mark); }
  }).observe(document, { childList: true, subtree: true });
})();
