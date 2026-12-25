// Takes the theme's look for the search page from the browser and keeps it for ddg.js. It's data
// (ddg.js checks every value again); nothing in it is ever run.
let script = null;
let told = false;
let turn = Promise.resolve();

// Handed over before the page starts, so it never shows in other colours first.
// One after the other, so the latest one is the one that stays.
const first = (look) => { turn = turn.then(() => register(look)); };
async function register(look) {
  const code = "{ const l = " + JSON.stringify(look || null).replace(/</g, "\\u003c") + "; if (globalThis.sonderLook) sonderLook.wear(l); else globalThis.sonderLookFirst = l; }";
  try {
    const next = await browser.contentScripts.register({
      matches: ["https://duckduckgo.com/*", "https://*.duckduckgo.com/*"],
      js: [{ code }],
      runAt: "document_start",
    });
    if (script) script.unregister();
    script = next;
  } catch (e) {}
}

// The last ones first: the browser may still be starting.
browser.storage.local.get("look").then((s) => { if (!told) first(s.look); }).catch(() => {});

let tries = 0;
function connect() {
  let port;
  try {
    port = browser.runtime.connectNative("look");
  } catch (e) {
    if (tries++ < 20) setTimeout(connect, 1500);
    return;
  }
  port.onMessage.addListener((m) => {
    const look = m && typeof m.look === "object" ? m.look : null;
    told = true;
    first(look);
    browser.storage.local.set({ look }).catch(() => {});
  });
  port.onDisconnect.addListener(() => { if (tries++ < 20) setTimeout(connect, 1500); });
}
connect();
