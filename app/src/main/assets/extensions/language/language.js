// The browser asks which language a page is in (Translate page › Detect language). It goes by the
// words on the page, not by what the page says about itself, and the text never leaves the phone.
const TEXT = `(() => {
  const all = (document.body && document.body.innerText) || "";
  return all.replace(/https?:\\/\\/\\S+|[@#]\\S+|\\d+/g, " ").replace(/\\s+/g, " ").slice(0, 20000);
})()`;

async function detect(url) {
  const tabs = await browser.tabs.query({});
  const same = tabs.filter((t) => t.url === url);
  const tab = same.find((t) => t.active) || same[0];
  if (!tab) return [];
  const [text] = await browser.tabs.executeScript(tab.id, { code: TEXT });
  if (!text || text.trim().length < 12) return [];
  const found = await browser.i18n.detectLanguage(text);
  return found.languages.map((l) => ({ code: l.language, part: l.percentage }));
}

// Talk to the browser; if it isn't listening yet (still starting), try again shortly.
let tries = 0;
function connect() {
  let port;
  try {
    port = browser.runtime.connectNative("language");
  } catch (e) {
    if (tries++ < 20) setTimeout(connect, 1500);
    return;
  }
  port.onMessage.addListener(async (m) => {
    let languages = [];
    try { languages = await detect(m.url); } catch (e) {}
    try { port.postMessage({ id: m.id, languages }); } catch (e) {}
  });
  port.onDisconnect.addListener(() => { if (tries++ < 20) setTimeout(connect, 1500); });
}
connect();
