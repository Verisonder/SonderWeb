// The browser's own colours on DuckDuckGo: light, dark, or pure black in private tabs.
(() => {
  let incognito = false;
  try { incognito = browser.extension.inIncognitoContext; } catch (e) {}
  const night = matchMedia("(prefers-color-scheme: dark)");
  const palettes = {
    incognito: { bg: "#000000", card: "#111113", field: "#1C1C1E", line: "#2C2C2E", text: "#E8EAED", mute: "#BDC1C6", faint: "#9AA0A6", accent: "#C58AF9", visited: "#D7AEFB" },
    dark: { bg: "#202124", card: "#292A2D", field: "#303134", line: "#3C4043", text: "#E8EAED", mute: "#BDC1C6", faint: "#9AA0A6", accent: "#8AB4F8", visited: "#C58AF9" },
    light: { bg: "#FFFFFF", card: "#F8F9FA", field: "#F1F3F4", line: "#DADCE0", text: "#202124", mute: "#5F6368", faint: "#80868B", accent: "#1A73E8", visited: "#681DA8" },
  };
  const root = document.documentElement;
  const isDark = () => incognito || night.matches;
  const set = (k, v) => { document.cookie = k + "=" + v + "; path=/; max-age=31536000; secure; samesite=lax"; };

  // DuckDuckGo marks its own dark theme on the page; the page can still come in the one from before.
  const theme = () => {
    for (const c of ["dark-bg", "dark-header"]) if (root.classList.contains(c) !== isDark()) root.classList.toggle(c, isDark());
  };
  const paint = () => {
    const p = incognito ? palettes.incognito : night.matches ? palettes.dark : palettes.light;
    for (const [k, v] of Object.entries(p)) root.style.setProperty("--sw-" + k, v);
    root.style.colorScheme = isDark() ? "dark" : "light";
    // Its own setting (kept as a cookie, from the next page on) goes along.
    set("ae", isDark() ? "d" : "-1");
    theme();
  };
  paint();
  root.classList.add("sw-look");
  // The browser went light or dark while the page is open.
  night.addEventListener("change", paint);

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

  // Inter, like the rest of the browser.
  const face = new FontFace("SonderInter", "url(" + browser.runtime.getURL("fonts/inter_regular.ttf") + ")", { weight: "400" });
  const bold = new FontFace("SonderInter", "url(" + browser.runtime.getURL("fonts/inter_semibold.ttf") + ")", { weight: "600" });
  Promise.all([face.load(), bold.load()]).then((f) => f.forEach((x) => document.fonts.add(x))).catch(() => {});
})();
