// The theme's colours, asked from SonderWeb (it answers this question itself: nothing shows).
(() => {
    let look = null;
    try { look = JSON.parse(prompt('sonderweb-look') || 'null'); } catch (e) {}
    if (!look || typeof look !== 'object') return;
    const root = document.documentElement;
    const night = matchMedia('(prefers-color-scheme: dark)');
    const names = ['bg', 'field', 'line', 'text', 'mute', 'accent'];
    const fonts = ['manrope', 'bricolage', 'pixel', 'dots'];
    const size = (v, max) => (Number.isInteger(v) && v >= 0 && v <= max ? v : 0);
    const paint = () => {
        const p = night.matches ? look.dark : look.light;
        if (!p || !names.every((k) => /^#[0-9A-F]{6}$/.test(p[k]))) return;
        const set = (k, v) => root.style.setProperty('--sw-' + k, v);
        set('bg', p.bg);
        set('card', p.field);
        set('card-press', p.line);
        set('text', p.text);
        set('mute', p.mute);
        set('accent', p.accent);
        set('accent-soft', p.accent + '2B');
        set('off', p.mute);
        set('line', p.line);
        const corner = size(look.corner, 40);
        set('corner', Math.min(corner, 24) + 'px');
        set('disc', corner < 8 ? '0' : '50%');
        set('border', size(look.border, 4) + 'px');
        set('shadow', look.hard === true ? '4px 4px 0 ' + p.line : 'none');
        if (fonts.includes(look.font)) set('font', '"SonderWeb ' + look.font + '"');
        root.style.colorScheme = p.dark ? 'dark' : 'light';
        root.classList.add('sw-themed');
    };
    paint();
    night.addEventListener('change', paint);
})();

// Tells SonderWeb how tall the panel is, so its sheet fits it (read from the page title).
(() => {
    const panes = document.getElementById('panes');
    if (!panes) return;
    let last = 0;
    const report = () => {
        const h = Math.ceil(panes.getBoundingClientRect().height) + 8;
        if (h > 40 && (h !== last || !document.title.startsWith('sw-h:'))) {
            last = h;
            document.title = 'sw-h:' + h;
        }
    };
    new ResizeObserver(report).observe(panes);
    new MutationObserver(report).observe(document.body, { attributes: true, attributeFilter: ['class', 'data-more'] });
    // uBlock names the page once loaded; put the height back.
    new MutationObserver(report).observe(document.head, { childList: true, subtree: true, characterData: true });
    report();
})();
