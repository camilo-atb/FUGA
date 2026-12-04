// check-hero (D-L8): comprobaciones H1 a H10 del héroe sobre el HTML y el CSS compilados.
// Ruta: scripts/checks/hero.mjs (la estructura real del Verificador; design.md decía scripts/check-hero.mjs).
// Lo ejecuta `npm run check` (como comprobación `hero`) y también `npm run check:hero`.
import { join } from 'node:path';
import { loadPages, loadDistText, readText, readJson, exists, pass, fail, pending } from '../lib/util.mjs';
import { attrsOf, stripComments } from '../lib/html.mjs';
import { parseTokens } from '../lib/contrast.mjs';
import { durationsMs, transitionMs } from '../lib/css.mjs';
import { heroContrast, parseLuz, LUZ_POR_DEFECTO } from '../lib/hero-contrast.mjs';

const ID = 'hero';
const NAME = 'Héroe (D-L8): composición, CTA, encabezado, movimiento, contraste y velo (H1 a H10)';
const VOID = new Set(['meta', 'link', 'img', 'br', 'hr', 'input', 'source', 'area', 'base', 'col', 'embed', 'param', 'track', 'wbr']);
const ALLOWED_MS = new Set([0, 300, 600]);
// D-L9: el aro del Anillo de Llegada admite 900 ms, solo en reglas cuyo selector contiene `.anillo-llegada`.
const RING_MS = 900;
const RING_SELECTOR = '.anillo-llegada';

/** Recorre las etiquetas de un fragmento HTML con su pila de ancestros. Ignora el contenido de <script>/<style>. */
function* tagsWithDepth(html) {
  const src = stripComments(html);
  const stack = [];
  const re = /<(\/?)([a-zA-Z][\w:-]*)((?:[^>"']|"[^"]*"|'[^']*')*)>/g;
  let m;
  let skipUntil = null;
  while ((m = re.exec(src))) {
    const [full, close, rawName, rest] = m;
    const name = rawName.toLowerCase();
    if (skipUntil) {
      if (close && name === skipUntil) skipUntil = null;
      continue;
    }
    if (close) {
      while (stack.length > 0 && stack.pop().name !== name) { /* cierra hasta el par */ }
      continue;
    }
    const attrs = attrsOf(full);
    const selfClosing = /\/\s*$/.test(rest) || VOID.has(name);
    yield { name, attrs, depth: stack.length, ancestors: stack.slice(), index: m.index, tag: full };
    if (name === 'script' || name === 'style') {
      skipUntil = name;
      continue;
    }
    if (!selfClosing) stack.push({ name, attrs });
  }
}

/** Fragmento HTML de <section id="hero"> (hasta su cierre correspondiente) o null. */
export function heroFragment(html) {
  const start = html.search(/<section\b[^>]*\bid="hero"/);
  if (start < 0) return null;
  const re = /<(\/?)section\b[^>]*>/gi;
  re.lastIndex = start;
  let depth = 0;
  let m;
  while ((m = re.exec(html))) {
    depth += m[1] ? -1 : 1;
    if (depth === 0) return html.slice(start, m.index + m[0].length);
  }
  return null;
}

const classesOf = (attrs) => (attrs.class ?? '').split(/\s+/).filter(Boolean);

/** Reglas simples del CSS minificado: [{ selector, body }] (las reglas anidadas en @media se aplanan). */
function rulesOf(css) {
  const clean = css.replace(/\/\*[\s\S]*?\*\//g, '').replace(/\[data-astro-cid-[a-z0-9]+\]/g, '');
  return [...clean.matchAll(/([^{}]+)\{([^{}]*)\}/g)].map((m) => ({ selector: m[1].trim(), body: m[2] }));
}


export function checkHero(ctx) {
  const problems = [];
  const add = (code, msg) => problems.push(`[${code}] ${msg}`);
  const pages = loadPages(ctx);
  const css = loadDistText(ctx, '.css');
  const allCss = css.map((c) => c.text).join('\n');

  // H1: `dashed` en cualquier CSS (o HTML) compilado.
  for (const c of css) if (/dashed/i.test(c.text)) add('H1', `${c.rel}: contiene "dashed" (borde discontinuo prohibido)`);
  for (const p of pages) if (/dashed/i.test(p.html)) add('H1', `${p.rel}: contiene "dashed"`);

  // H3: movimiento (CSS global).
  for (const c of css) {
    if (/@keyframes/i.test(c.text)) add('H3', `${c.rel}: @keyframes (sin animaciones nuevas)`);
    for (const r of rulesOf(c.text)) {
      for (const d of r.body.split(';')) {
        const [prop, ...rest] = d.split(':');
        const name = prop.trim().toLowerCase();
        const value = rest.join(':').trim();
        if (name === 'animation' || name === 'animation-name' || name === 'animation-iteration-count') {
          add('H3', `${c.rel}: ${r.selector} { ${name}: ${value} }`);
        } else if (name === 'animation-duration' || name === 'animation-delay') {
          if (durationsMs(value).some((ms) => ms !== 0)) add('H3', `${c.rel}: ${r.selector} { ${name}: ${value} }`);
        } else if (name === 'transition' || name === 'transition-duration' || name === 'transition-delay') {
          const ring = r.selector.includes(RING_SELECTOR);
          // El retardo (segundo tiempo de cada elemento de `transition`, o `transition-delay`) se ignora.
          const bad = transitionMs(name, value).filter((ms) => !ALLOWED_MS.has(ms) && !(ring && ms === RING_MS));
          if (bad.length > 0) add('H3', `${c.rel}: ${r.selector} { ${name}: ${value} } (duración ${bad.join(', ')} ms; solo 0, 300 o 600)`);
        }
      }
    }
  }

  // H4 (CSS): el CTA "Próximamente" no se rellena con --primario.
  for (const c of css) {
    for (const r of rulesOf(c.text)) {
      if (/cta-soon|btn--inactivo|btn--tonal|\[data-cta=["']?soon/.test(r.selector) && /background(-color)?:\s*var\(--primario\)/.test(r.body)) {
        add('H4', `${c.rel}: ${r.selector} usa var(--primario) como fondo con el CTA en "Próximamente"`);
      }
    }
  }

  // Clases cuyo color es --texto-suave o --intencion (para H10).
  const suaves = new Set();
  for (const r of rulesOf(allCss)) {
    if (!/(^|;)\s*color:\s*var\(--(texto-suave|intencion)\)/.test(r.body)) continue;
    for (const sel of r.selector.split(',')) {
      const last = sel.trim().split(/[\s>+~]+/).pop() ?? '';
      for (const m of last.matchAll(/\.([\w-]+)/g)) suaves.add(m[1]);
    }
  }

  for (const page of pages) {
    const where = page.rel;
    const hero = heroFragment(page.html);
    if (!hero) {
      add('H7', `${where}: no hay <section id="hero">`);
      continue;
    }
    const heroTags = [...tagsWithDepth(hero)];

    // H2: sin ranuras, marcos de teléfono ni medios en el héroe.
    for (const t of heroTags) {
      const cls = classesOf(t.attrs);
      const bad =
        'data-slot' in t.attrs ||
        cls.some((c) => /^(screenshot-slot|phone-frame|slot|marco)(--|$)/.test(c)) ||
        ['img', 'picture', 'video', 'canvas', 'iframe', 'figure'].includes(t.name);
      if (bad) add('H2', `${where}: <${t.name}${t.attrs.class ? ` class="${t.attrs.class}"` : ''}> dentro de section#hero`);
    }

    // H8: svg.claro-scene hijo directo del héroe y decorativo.
    const scenes = heroTags.filter((t) => t.name === 'svg' && classesOf(t.attrs).includes('claro-scene'));
    if (scenes.length !== 1) add('H8', `${where}: se esperaba un único svg.claro-scene en el héroe y hay ${scenes.length}`);
    for (const s of scenes) {
      if (s.depth !== 1) add('H8', `${where}: svg.claro-scene no es hijo directo de section#hero (profundidad ${s.depth})`);
      if (s.attrs['aria-hidden'] !== 'true') add('H8', `${where}: svg.claro-scene sin aria-hidden="true"`);
    }

    // H7: un único <h1> y orden h1 -> sub -> meta -> cta -> frase.
    const h1s = [...stripComments(page.html).matchAll(/<h1\b/gi)].length;
    if (h1s !== 1) add('H7', `${where}: se esperaba un único <h1> en la página y hay ${h1s}`);
    const order = ['h1', 'hero__sub', 'hero__meta', 'hero__cta', 'hero__phrase'];
    const pos = order.map((k) => {
      const t = heroTags.find((x) => (k === 'h1' ? x.name === 'h1' : classesOf(x.attrs).includes(k)));
      return t ? t.index : -1;
    });
    if (pos.some((p) => p < 0)) add('H7', `${where}: faltan elementos del héroe (${order.filter((_, i) => pos[i] < 0).join(', ')})`);
    else if (pos.some((p, i) => i > 0 && p <= pos[i - 1])) add('H7', `${where}: orden del DOM del héroe incorrecto (esperado ${order.join(' -> ')})`);

    // H4: CTA.
    const cta = heroTags.filter((t) => 'data-cta' in t.attrs);
    const enabledPrimaries = [...stripComments(page.html).matchAll(/<[a-z][^>]*\bclass="[^"]*\b(btn--primario|btn-primary)\b[^"]*"[^>]*>/gi)].length;
    const soon = cta.find((t) => t.attrs['data-cta'] === 'soon');
    if (soon) {
      if (soon.name !== 'span') add('H4', `${where}: el CTA "Próximamente" debe ser <span>, es <${soon.name}>`);
      for (const k of ['href', 'tabindex', 'role']) if (k in soon.attrs) add('H4', `${where}: el CTA "Próximamente" tiene ${k}`);
      if (enabledPrimaries > 0) add('H4', `${where}: hay ${enabledPrimaries} elemento(s) btn--primario con el CTA en "Próximamente"`);
    } else if (enabledPrimaries !== 1) {
      add('H4', `${where}: con el CTA habilitado debe haber exactamente un btn--primario y hay ${enabledPrimaries}`);
    }

    // H5, H6: encabezado y menú móvil.
    const headerHtml = /<header\b[\s\S]*?<\/header>/i.exec(page.html)?.[0] ?? '';
    if (headerHtml === '') add('H5', `${where}: no hay <header>`);
    else {
      const hts = [...tagsWithDepth(headerHtml)];
      if (hts.some((t) => t.name === 'nav')) add('H5', `${where}: <header> contiene <nav>`);
      for (const t of hts) {
        if (t.attrs.href?.startsWith('#')) add('H5', `${where}: <header> contiene un enlace de ancla (${t.attrs.href})`);
        for (const k of ['aria-controls', 'aria-expanded']) if (k in t.attrs) add('H5', `${where}: <header> usa ${k}`);
      }
      const focusables = hts.filter(
        (t) => (t.name === 'a' && 'href' in t.attrs) || ['button', 'input', 'select', 'textarea'].includes(t.name) || (t.attrs.tabindex !== undefined && Number(t.attrs.tabindex) >= 0),
      );
      if (focusables.length !== 3) add('H5', `${where}: <header> debe tener exactamente tres controles enfocables (marca, idioma, tema) y tiene ${focusables.length}`);
    }
    if (/id="mobile-menu"|data-mobile-menu/.test(page.html)) add('H6', `${where}: quedan restos de MobileMenu (id="mobile-menu" o data-mobile-menu)`);

    // H10: texto suave o de intención dentro de un velo.
    for (const t of heroTags) {
      const cls = classesOf(t.attrs);
      if (!cls.some((c) => suaves.has(c))) continue;
      const velado = cls.includes('hero-velo') || t.ancestors.some((a) => classesOf(a.attrs).includes('hero-velo'));
      if (!velado) add('H10', `${where}: <${t.name} class="${t.attrs.class}"> usa --texto-suave o --intencion fuera de .hero-velo`);
    }

    // Ranura hero-inicio: no debe aparecer en el héroe (H2 ya lo cubre; aquí por identificador).
    if (/hero-inicio/.test(hero)) add('H2', `${where}: la ranura hero-inicio aparece en el héroe`);
  }

  // H9: contraste del héroe.
  const tokensFile = join(ctx.srcDir, 'styles', 'tokens.css');
  if (!exists(tokensFile)) add('H9', 'src/styles/tokens.css: no existe');
  else {
    const scene = join(ctx.srcDir, 'components', 'ClaroScene.astro');
    const luz = exists(scene) ? parseLuz(readText(scene)) : { dia: LUZ_POR_DEFECTO, noche: LUZ_POR_DEFECTO };
    for (const p of heroContrast(parseTokens(readText(tokensFile)), luz).problems) add('H9', p);
  }

  const dedup = [...new Set(problems)];
  return dedup.length > 0 ? fail(ID, NAME, dedup) : pass(ID, NAME, [`${pages.length} página(s) comprobadas`]);
}

/** Ranura hero-inicio: INFO (pendiente) mientras no tenga archivos; el HTML del héroe nunca la renderiza (H2). */
export function checkHeroSlot(ctx) {
  const id = 'hero-ranura';
  const name = 'Ranura hero-inicio (D-L8): no se renderiza en el héroe';
  const media = readJson(join(ctx.dataDir, 'media.json'), []);
  const slot = Array.isArray(media) ? media.find((m) => m.id === 'hero-inicio') : null;
  if (!slot) return pass(id, name, ['no hay ranura hero-inicio en media.json']);
  const vacia = String(slot.dia ?? '').trim() === '' && String(slot.noche ?? '').trim() === '';
  return vacia ? pending(id, name, ['hero-inicio: pendiente (entra en P1); no se renderiza en el héroe']) : pass(id, name, ['hero-inicio: con archivos (no se renderiza en el héroe)']);
}

export const run = (ctx) => [checkHero(ctx), checkHeroSlot(ctx)];
