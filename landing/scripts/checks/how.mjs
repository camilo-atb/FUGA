// check-how (D-L9): comprobaciones K1 a K10 de la narrativa de "Cómo funciona" sobre dist/.
// Ruta: scripts/checks/how.mjs (la estructura real del Verificador; design.md decía scripts/check-how.mjs).
// Lo ejecuta `npm run check` (comprobación `how`, fila 22) y `npm run check:how` (scripts/check-how.mjs).
import { join, resolve } from 'node:path';
import { createContext, loadPages, loadDistText, readText, readJson, exists, pass, fail } from '../lib/util.mjs';
import { attrsOf, stripComments, decode } from '../lib/html.mjs';
import { parseTokens, contrastRatio } from '../lib/contrast.mjs';
import { parseRules, declarations, transitionMs, durationsMs, subjects, isDesktopMedia } from '../lib/css.mjs';
import { heroFragment } from './hero.mjs';

const ID = 'how';
const NAME = 'Cómo funciona (D-L9): narrativa, teléfono fijo, movimiento, Claro_Reprise, separadores y video (K1 a K10)';
const ALLOWED_MS = new Set([0, 300, 600]);
const RING_MS = 900;
const RING_SELECTOR = '.anillo-llegada';
const MAX_REPRISE_BYTES = 4096;
const MAX_SEP_BYTES = 600;
const MAX_SEP = 3;
const ANCHORS_HOW = ['como-funciona', 'how-it-works'];
const ANCHORS_DOWNLOAD = ['descargar', 'download'];
const FORBIDDEN_JS = [
  [/wheel/, 'wheel'],
  [/touchmove/, 'touchmove'],
  [/preventDefault/, 'preventDefault'],
  [/\.style\b/, '.style'],
  [/setAttribute\(\s*['"`]style['"`]/, "setAttribute('style'"],
  [/requestAnimationFrame/, 'requestAnimationFrame'],
];

const classesOf = (attrs) => (attrs.class ?? '').split(/\s+/).filter(Boolean);
const cpLen = (s) => [...s].length;
const plain = (s) => decode(s.replace(/<[^>]*>/g, ' ')).replace(/\s+/g, ' ').trim();

/** Fragmento <section …>…</section> (balanceado) cuya etiqueta de apertura cumple `pred(attrs)`, o null. */
export function sectionWhere(html, pred) {
  const src = stripComments(html);
  const open = /<section\b[^>]*>/gi;
  let m;
  while ((m = open.exec(src))) {
    if (!pred(attrsOf(m[0]))) continue;
    const re = /<(\/?)section\b[^>]*>/gi;
    re.lastIndex = m.index;
    let depth = 0;
    let c;
    while ((c = re.exec(src))) {
      depth += c[1] ? -1 : 1;
      if (depth === 0) return src.slice(m.index, c.index + c[0].length);
    }
  }
  return null;
}

/** Elementos `<svg class="…cls…">…</svg>` con su posición: [{ tag, svg, start, end }]. */
function svgsWithClass(html, cls) {
  const src = stripComments(html);
  const out = [];
  for (const m of src.matchAll(/<svg\b[^>]*>/gi)) {
    if (!classesOf(attrsOf(m[0])).includes(cls)) continue;
    const end = src.indexOf('</svg>', m.index);
    if (end < 0) continue;
    out.push({ tag: m[0], svg: src.slice(m.index, end + 6), start: m.index, end: end + 6, src });
  }
  return out;
}

/** Texto "Paso N de 4" / "Step N of 4" esperado, según el idioma de la página. */
const stepLabel = (lang, n) => (lang === 'en' ? `Step ${n} of 4` : `Paso ${n} de 4`);

export function checkHow(arg) {
  const ctx = typeof arg === 'string' ? createContext(resolve(arg, '..')) : arg;
  const problems = [];
  const add = (code, msg) => problems.push(`[${code}] ${msg}`);
  const info = [];
  const pages = loadPages(ctx);
  const cssFiles = loadDistText(ctx, '.css');
  const jsFiles = loadDistText(ctx, '.js');
  const rules = cssFiles.flatMap((c) => parseRules(c.text).map((r) => ({ ...r, file: c.rel })));
  const media = readJson(join(ctx.dataDir, 'media.json'), null);
  const slotPending = (n) => {
    const s = Array.isArray(media) ? media.find((m) => m.id === `paso-${n}`) : null;
    return !s || (String(s.dia ?? '').trim() === '' && String(s.noche ?? '').trim() === '');
  };
  const mediaPaths = Array.isArray(media) ? media.flatMap((m) => [m.dia, m.noche]).filter((p) => typeof p === 'string' && p.trim() !== '') : [];

  // ---- CSS (K2, K3, K4, K5, K6) ----
  for (const c of cssFiles) if (/dashed/i.test(c.text)) add('K4', `${c.rel}: contiene "dashed"`);

  for (const r of rules) {
    const subs = subjects(r.selector);
    const decls = declarations(r.body);
    const where = `${r.file}: ${r.selector}${r.media.length ? ` (${r.media.join(' ')})` : ''}`;
    // K2: position: sticky solo en @media (min-width: 960px) y en .telefono-fijo.
    if (decls.some((d) => d.prop === 'position' && d.value === 'sticky')) {
      if (!r.media.some(isDesktopMedia)) add('K2', `${where}: position: sticky fuera de @media (min-width: 960px)`);
      if (!subs.some((s) => s.classes.has('telefono-fijo'))) add('K2', `${where}: position: sticky en un selector que no es .telefono-fijo`);
    }
    // K5: duraciones (el retardo se ignora) y sin animaciones.
    if (/^@keyframes/i.test(r.selector) || /@keyframes/i.test(r.selector)) add('K5', `${where}: @keyframes (sin animaciones nuevas)`);
    for (const d of decls) {
      if (d.prop === 'animation' || d.prop === 'animation-name') add('K5', `${where} { ${d.prop}: ${d.value} }`);
      if (d.prop === 'animation-duration' && durationsMs(d.value).some((ms) => ms !== 0)) add('K5', `${where} { ${d.prop}: ${d.value} }`);
      if (d.prop === 'transition' || d.prop === 'transition-duration' || d.prop === 'transition-delay') {
        const ring = r.selector.includes(RING_SELECTOR);
        const bad = transitionMs(d.prop, d.value).filter((ms) => !ALLOWED_MS.has(ms) && !(ring && ms === RING_MS));
        if (bad.length > 0) add('K5', `${where} { ${d.prop}: ${d.value} } (duración ${bad.join(', ')} ms; solo 0, 300 o 600, y 900 solo en ${RING_SELECTOR})`);
      }
      // K6: scroll-snap, scroll-behavior forzado y overflow de desplazamiento en ancestros del teléfono fijo.
      if (d.prop.startsWith('scroll-snap')) add('K6', `${where} { ${d.prop}: ${d.value} }`);
      // Forzado = con !important, o puesto en la narrativa o en un ancestro suyo que no sea `html`. El `html { scroll-behavior: smooth }`
      // de P0 (anclas del encabezado; lo anula movimiento reducido) no cambia el desplazamiento nativo de la rueda ni del tacto.
      if (d.prop === 'scroll-behavior' && d.value !== 'auto') {
        const enNarrativa = subs.some((s) => ['narrativa', 'narrativa__cuerpo', 'pasos', 'paso', 'telefono-fijo', 'contenedor'].some((k) => s.classes.has(k)) || ['main', 'body'].includes(s.tag));
        if (enNarrativa || /!\s*important/i.test(r.body)) add('K6', `${where} { scroll-behavior: ${d.value} } (forzado)`);
      }
      if (/^overflow(-x|-y)?$/.test(d.prop) && /\b(auto|scroll|hidden)\b/.test(d.value)) {
        const ancestro = subs.some((s) => ['narrativa', 'narrativa__cuerpo', 'contenedor', 'pasos'].some((k) => s.classes.has(k)) || ['main', 'body', 'html'].includes(s.tag));
        if (ancestro) add('K6', `${where} { ${d.prop}: ${d.value} } (ancestro del teléfono fijo; se admite clip)`);
      }
    }
  }

  // K3 (CSS): .telefono-fijo oculto por defecto; .paso__captura oculto solo con data-viva desde 960 px.
  const hideFijo = rules.some((r) => r.media.length === 0 && subjects(r.selector).some((s) => s.classes.has('telefono-fijo')) && declarations(r.body).some((d) => d.prop === 'display' && d.value === 'none'));
  if (!hideFijo) add('K3', '.telefono-fijo no se oculta con display: none en la condición base (< 960 px o sin JS)');
  const hideCaptura = rules.some(
    (r) => r.media.some(isDesktopMedia) && /\[data-viva\]/.test(r.selector) && subjects(r.selector).some((s) => s.classes.has('paso__captura')) && declarations(r.body).some((d) => d.prop === 'display' && d.value === 'none'),
  );
  if (!hideCaptura) add('K3', '.paso__captura no se oculta con display: none bajo [data-viva] en @media (min-width: 960px)');

  // K5 (CSS): movimiento reducido deja el aro asentado.
  const ringSettled = rules.some(
    (r) =>
      r.media.some((m) => /prefers-reduced-motion\s*:\s*reduce/i.test(m)) &&
      r.selector.includes(RING_SELECTOR) &&
      declarations(r.body).some((d) => d.prop === 'transform' && d.value === 'none') &&
      declarations(r.body).some((d) => d.prop === 'opacity' && d.value === '1'),
  );
  if (!ringSettled) add('K5', `falta en @media (prefers-reduced-motion: reduce) la regla de ${RING_SELECTOR} con transform: none y opacity: 1 (aro asentado)`);

  // K7 (JS): el módulo de la narrativa no usa wheel/touchmove/preventDefault/.style/setAttribute('style')/rAF.
  const modules = jsFiles.filter((f) => /data-viva/.test(f.text));
  if (modules.length === 0) add('K7', 'no hay un módulo de cliente de la narrativa (JS con data-viva) en dist/');
  for (const f of modules) for (const [re, label] of FORBIDDEN_JS) if (re.test(f.text)) add('K7', `${f.rel}: usa ${label}`);

  // ---- HTML por página ----
  let hasTokens = true;
  for (const page of pages) {
    const where = page.rel;
    const lang = page.lang || (where.startsWith('en') ? 'en' : 'es');
    const html = stripComments(page.html);
    const dict = readJson(join(ctx.i18nDir, `${lang}.json`), {});
    const pendingText = dict?.slot?.pending ?? (lang === 'en' ? 'Real screenshot coming soon' : 'Captura real próximamente');

    // K7 (HTML): sin style=.
    for (const m of html.matchAll(/<[a-z][^>]*\sstyle\s*=/gi)) add('K7', `${where}: atributo style= en ${m[0].slice(0, 60)}`);

    const sec = sectionWhere(page.html, (a) => ANCHORS_HOW.includes(a.id ?? '') || classesOf(a).includes('narrativa'));
    if (!sec) {
      add('K1', `${where}: no hay <section id="como-funciona"> (narrativa)`);
    } else {
      // K1: <ol class="pasos"> con cuatro li.paso 1 a 4, h3 y frase ≤160.
      const ol = /<ol\b[^>]*class="[^"]*\bpasos\b[^"]*"[\s\S]*?<\/ol>/i.exec(sec)?.[0] ?? '';
      if (!ol) add('K1', `${where}: no hay <ol class="pasos">`);
      const lis = [...ol.matchAll(/<li\b([^>]*)>([\s\S]*?)<\/li>/gi)].filter((m) => classesOf(attrsOf(`<li ${m[1]}>`)).includes('paso'));
      if (ol && lis.length !== 4) add('K1', `${where}: se esperaban 4 li.paso y hay ${lis.length}`);
      lis.forEach((m, i) => {
        const n = i + 1;
        const a = attrsOf(`<li ${m[1]}>`);
        const body = m[2];
        if (a['data-paso'] !== String(n)) add('K1', `${where}: li.paso nº ${n} tiene data-paso="${a['data-paso'] ?? ''}"`);
        if ((body.match(/<h3\b/gi) ?? []).length !== 1) add('K1', `${where}: paso ${n} sin exactamente un <h3>`);
        const frase = /<p\b[^>]*class="[^"]*\bpaso__frase\b[^"]*"[^>]*>([\s\S]*?)<\/p>/i.exec(body)?.[1];
        if (frase === undefined) add('K1', `${where}: paso ${n} sin <p class="paso__frase">`);
        else if (cpLen(plain(frase)) > 160) add('K1', `${where}: paso ${n}: la frase mide ${cpLen(plain(frase))} caracteres (máximo 160)`);
        // K10: nodo aria-hidden, "Paso N de 4", aria-current en el paso 1.
        const nodo = [...body.matchAll(/<span\b[^>]*>/gi)].map((s) => attrsOf(s[0])).find((x) => classesOf(x).includes('paso__nodo'));
        if (!nodo || nodo['aria-hidden'] !== 'true') add('K10', `${where}: paso ${n} sin .paso__nodo con aria-hidden="true"`);
        if (!body.includes(stepLabel(lang, n))) add('K10', `${where}: paso ${n} sin el texto "${stepLabel(lang, n)}"`);
        if (n === 1 && a['aria-current'] !== 'step') add('K10', `${where}: el paso 1 del HTML estático no tiene aria-current="step"`);
        if (n !== 1 && 'aria-current' in a) add('K10', `${where}: el paso ${n} tiene aria-current en el HTML estático`);
        // K3: ranura paso-N una vez en .paso__captura.
        const cap = body.slice(Math.max(0, body.search(/class="[^"]*\bpaso__captura\b/)));
        const dentro = (cap.match(new RegExp(`data-slot="paso-${n}"`, 'g')) ?? []).length;
        if (!/paso__captura/.test(body) || dentro !== 1) add('K3', `${where}: la ranura paso-${n} aparece ${dentro} vez/veces en .paso__captura (esperada 1)`);
      });

      // K2/K3: un único .telefono-fijo con cuatro capas y cada ranura una vez en su capa.
      const fijos = [...sec.matchAll(/<div\b[^>]*>/gi)].filter((m) => classesOf(attrsOf(m[0])).includes('telefono-fijo'));
      if (fijos.length !== 1) add('K2', `${where}: se esperaba un único .telefono-fijo y hay ${fijos.length}`);
      else {
        if ('aria-hidden' in attrsOf(fijos[0][0])) add('K2', `${where}: .telefono-fijo con aria-hidden`);
        const fijo = sec.slice(fijos[0].index);
        const capas = [...fijo.matchAll(/<div\b[^>]*>/gi)].map((m) => ({ m, a: attrsOf(m[0]) })).filter((x) => classesOf(x.a).includes('telefono-fijo__capa'));
        const nums = capas.map((c) => c.a['data-paso']).join(',');
        if (capas.length !== 4 || nums !== '1,2,3,4') add('K2', `${where}: .telefono-fijo debe tener cuatro capas data-paso 1 a 4 (hay: ${nums || 'ninguna'})`);
        capas.forEach((c, i) => {
          const fin = i + 1 < capas.length ? capas[i + 1].m.index : fijo.length;
          const trozo = fijo.slice(c.m.index, fin);
          const n = c.a['data-paso'];
          const cuenta = (trozo.match(/data-slot="paso-\d+"/g) ?? []).length;
          const propia = (trozo.match(new RegExp(`data-slot="paso-${n}"`, 'g')) ?? []).length;
          if (propia !== 1 || cuenta !== 1) add('K3', `${where}: la capa ${n} debe contener exactamente una vez la ranura paso-${n}`);
        });
      }
      for (let n = 1; n <= 4; n++) {
        const total = (sec.match(new RegExp(`data-slot="paso-${n}"`, 'g')) ?? []).length;
        if (total !== 2) add('K3', `${where}: la ranura paso-${n} aparece ${total} veces en la narrativa (esperadas 2: en línea y en la capa)`);
      }

      // K4: <img> de la narrativa y texto de ranura pendiente.
      for (const m of sec.matchAll(/<img\b[^>]*>/gi)) {
        const a = attrsOf(m[0]);
        const falta = ['width', 'height', 'alt'].filter((k) => !(k in a));
        if (a.loading !== 'lazy') falta.push('loading="lazy"');
        if (a.decoding !== 'async') falta.push('decoding="async"');
        if (falta.length) add('K4', `${where}: <img src="${a.src ?? ''}"> sin ${falta.join(', ')}`);
        const src = String(a.src ?? '').split('?')[0];
        if (!mediaPaths.some((p) => src.endsWith(p.replace(/^\/+/, '')))) add('K4', `${where}: <img src="${src}"> con una ruta que no está en media.json`);
      }
      for (let n = 1; n <= 4; n++) {
        if (slotPending(n) && !sec.includes(`>${pendingText}<`)) add('K4', `${where}: la ranura paso-${n} está pendiente y falta el texto "${pendingText}"`);
      }
    }

    // K8: Claro_Reprise y separadores.
    const escenas = svgsWithClass(page.html, 'claro-scene');
    if (escenas.length > 1) add('K8', `${where}: hay ${escenas.length} svg.claro-scene (solo el del héroe)`);
    const reprises = svgsWithClass(page.html, 'claro-reprise');
    const seps = svgsWithClass(page.html, 'claro-sep');
    if (reprises.length > 1) add('K8', `${where}: hay ${reprises.length} svg.claro-reprise (máximo 1)`);
    if (seps.length > MAX_SEP) add('K8', `${where}: hay ${seps.length} svg.claro-sep (máximo ${MAX_SEP})`);
    const decorativo = (s, label, max) => {
      if (attrsOf(s.tag)['aria-hidden'] !== 'true') add('K8', `${where}: ${label} sin aria-hidden="true"`);
      if (/gradient/i.test(s.svg)) add('K8', `${where}: ${label} contiene "gradient"`);
      if (/<(title|desc|metadata)\b/i.test(s.svg)) add('K8', `${where}: ${label} contiene <title>, <desc> o <metadata>`);
      const bytes = Buffer.byteLength(s.svg, 'utf8');
      if (bytes > max) add('K8', `${where}: ${label} pesa ${bytes} bytes (máximo ${max})`);
    };
    for (const r of reprises) {
      decorativo(r, 'svg.claro-reprise', MAX_REPRISE_BYTES);
      const despues = r.src.slice(r.end);
      const sig = /^\s*<[a-z][\w-]*\b[^>]*>/i.exec(despues)?.[0] ?? '';
      if (!ANCHORS_DOWNLOAD.includes(attrsOf(sig).id ?? '')) add('K8', `${where}: svg.claro-reprise no precede de inmediato a #descargar`);
    }
    for (const s of seps) {
      decorativo(s, 'svg.claro-sep', MAX_SEP_BYTES);
      // Astro cuelga el script de módulo de un componente justo tras su HTML; un separador colocado
      // entre dos secciones puede quedar precedido por ese <script …></script>. Se descartan los
      // scripts finales (uno a uno, desde el final) para comprobar que el separador sigue a un
      // </section> (sigue entre secciones textuales).
      let antes = s.src.slice(0, s.start).trimEnd();
      while (/<\/script>$/i.test(antes)) {
        const open = antes.lastIndexOf('<script');
        if (open < 0) break;
        antes = antes.slice(0, open).trimEnd();
      }
      const despues = s.src.slice(s.end);
      if (!/<\/section>\s*$/i.test(antes) || !/^\s*<section\b/i.test(despues)) add('K8', `${where}: svg.claro-sep fuera de un punto entre dos secciones`);
      const heroHtml = heroFragment(page.html) ?? '';
      const trasHero = heroHtml !== '' && antes.trimEnd().endsWith(heroHtml.trimEnd());
      const enPie = antes.lastIndexOf('<footer') > antes.lastIndexOf('</footer>');
      if (heroHtml.includes(s.svg) || trasHero || enPie) add('K8', `${where}: svg.claro-sep dentro o pegado al héroe, o dentro del pie`);
    }

    // K10: <video>.
    const hero = heroFragment(page.html) ?? '';
    for (const m of html.matchAll(/<video\b[^>]*>/gi)) {
      const a = attrsOf(m[0]);
      const faltan = [];
      if (!('controls' in a)) faltan.push('controls');
      if (a.preload !== 'none') faltan.push('preload="none"');
      if (!a.poster) faltan.push('poster');
      if ('autoplay' in a) faltan.push('sin autoplay');
      if ('loop' in a) faltan.push('sin loop');
      if (faltan.length) add('K10', `${where}: <video> incumple: ${faltan.join(', ')}`);
      if (hero.includes(m[0])) add('K10', `${where}: <video> dentro del héroe`);
    }
  }

  // K9: contraste del texto activo/inactivo y del nodo activo.
  const tokensFile = join(ctx.srcDir, 'styles', 'tokens.css');
  if (!exists(tokensFile)) {
    hasTokens = false;
    add('K9', 'src/styles/tokens.css: no existe');
  }
  if (hasTokens) {
    const tk = parseTokens(readText(tokensFile));
    for (const theme of ['dia', 'noche']) {
      const t = tk[theme];
      for (const [par, fg, min] of [['--texto', '--texto', 4.5], ['--texto-suave', '--texto-suave', 4.5], ['--primario (nodo activo)', '--primario', 3]]) {
        if (!t[fg] || !t['--fondo']) {
          add('K9', `${theme}: faltan ${fg} o --fondo en tokens.css`);
          continue;
        }
        const ratio = contrastRatio(t[fg], t['--fondo']);
        if (ratio < min) add('K9', `${theme}: ${par} sobre --fondo = ${ratio.toFixed(2)}:1 (mínimo ${min}:1)`);
      }
    }
  }

  const pendientes = [1, 2, 3, 4].filter(slotPending).map((n) => `paso-${n}`);
  info.push(`${pages.length} página(s) comprobadas; ranuras pendientes: ${pendientes.length ? pendientes.join(', ') : 'ninguna'}`);
  const dedup = [...new Set(problems)];
  return dedup.length > 0 ? fail(ID, NAME, dedup) : pass(ID, NAME, info);
}

export const run = (ctx) => [checkHow(ctx)];
