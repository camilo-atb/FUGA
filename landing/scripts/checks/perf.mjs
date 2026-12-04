// Comprobaciones de rendimiento, CSP, recursos externos y almacenamiento sobre dist/.
import { join } from 'node:path';
import { gzipSync } from 'node:zlib';
import { createHash } from 'node:crypto';
import {
  verdict,
  fail,
  readText,
  readBytes,
  readJson,
  fileSize,
  resolveAsset,
  loadPages,
  loadDistText,
  codePoints,
} from '../lib/util.mjs';
import { tagsOf, scriptsOf, styleBlocksOf, stripComments, decode } from '../lib/html.mjs';

const gz = (buf) => gzipSync(buf, { level: 9 }).length;
const noDist = (id, name) => fail(id, name, ['dist/ no tiene páginas HTML: ejecuta `npm run build` primero']);

const JS_BUDGET = 15360;
const LOAD_BUDGET = 600000;

/** Scripts en línea ejecutables (se excluyen los bloques de datos como application/json). */
const inlineScripts = (html) =>
  scriptsOf(html).filter((s) => s.attrs.src === undefined && s.body.trim() !== '' && !/json|ld\+json|importmap/i.test(s.attrs.type ?? ''));

// --- 11: títulos y descripciones --------------------------------------------------------------
export function checkMeta(ctx) {
  const id = 'meta-seo';
  const name = 'Título (1 a 60) y descripción (1 a 155) en puntos de código, distintos por idioma (R15.5 a R15.7)';
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const problems = [];
  const info = [];
  for (const p of pages) {
    const title = decode(/<title[^>]*>([\s\S]*?)<\/title>/i.exec(p.html)?.[1] ?? '').trim();
    const descTag = tagsOf(p.html, 'meta').find((t) => t.attrs.name === 'description');
    const desc = decode(descTag?.attrs.content ?? '').trim();
    const lt = codePoints(title);
    const ld = codePoints(desc);
    if (lt < 1 || lt > 60) problems.push(`dist/${p.rel} (${p.lang}): título de ${lt} puntos de código (debe tener de 1 a 60)`);
    if (ld < 1 || ld > 155) problems.push(`dist/${p.rel} (${p.lang}): descripción de ${ld} puntos de código (debe tener de 1 a 155)`);
    info.push({ p, title, desc });
  }
  for (let i = 0; i < info.length; i++) {
    for (let j = i + 1; j < info.length; j++) {
      const a = info[i];
      const b = info[j];
      if (a.p.lang === b.p.lang) continue;
      if (a.title === b.title) problems.push(`título idéntico en dist/${a.p.rel} (${a.p.lang}) y dist/${b.p.rel} (${b.p.lang})`);
      if (a.desc === b.desc) problems.push(`descripción idéntica en dist/${a.p.rel} (${a.p.lang}) y dist/${b.p.rel} (${b.p.lang})`);
    }
  }
  return verdict(id, name, problems, info.map((i) => `dist/${i.p.rel} (${i.p.lang}): título ${codePoints(i.title)}, descripción ${codePoints(i.desc)}`));
}

// --- 12: JavaScript total -----------------------------------------------------------------------
function jsBytes(ctx, pages) {
  const files = loadDistText(ctx, '.js');
  let total = 0;
  for (const f of files) total += gz(readBytes(f.file));
  const seen = new Set();
  for (const p of pages) {
    for (const s of inlineScripts(p.html)) {
      if (seen.has(s.body)) continue;
      seen.add(s.body);
      total += gz(Buffer.from(s.body));
    }
  }
  return { total, files: files.length, inline: seen.size };
}

export function checkJsBudget(ctx) {
  const id = 'js-presupuesto';
  const name = `JavaScript total (gzip, con el script en línea) ≤ ${JS_BUDGET} bytes (R15.2)`;
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const r = jsBytes(ctx, pages);
  const problems = r.total > JS_BUDGET ? [`${r.total} bytes gzip (límite ${JS_BUDGET})`] : [];
  return verdict(id, name, problems, [`${r.total} bytes gzip en ${r.files} archivos .js y ${r.inline} script(s) en línea`]);
}

// --- 12b: carga inicial ----------------------------------------------------------------------------
export function checkInitialLoad(ctx) {
  const id = 'carga-inicial';
  const name = `Carga inicial ≤ ${LOAD_BUDGET} bytes (HTML, CSS y JS en gzip; fuentes e imágenes en disco) (R15.1)`;
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const js = jsBytes(ctx, pages);
  const problems = [];
  const info = [];
  for (const p of pages) {
    let total = gz(Buffer.from(p.html));
    const parts = { html: total };
    let css = 0;
    let fonts = 0;
    const fontSeen = new Set();
    for (const l of tagsOf(p.html, 'link')) {
      if (!/stylesheet/i.test(l.attrs.rel ?? '') || !l.attrs.href) continue;
      const file = resolveAsset(ctx, l.attrs.href);
      if (!file) continue;
      const text = readText(file);
      css += gz(Buffer.from(text));
      for (const ff of text.matchAll(/@font-face\s*\{[^}]*\}/g)) {
        for (const u of ff[0].matchAll(/url\(\s*["']?([^"')]+)["']?\s*\)/g)) {
          const f = resolveAsset(ctx, u[1]);
          if (f && !fontSeen.has(f)) {
            fontSeen.add(f);
            fonts += fileSize(f);
          }
        }
      }
    }
    let images = 0;
    for (const img of tagsOf(p.html, 'img')) {
      if ((img.attrs.loading ?? '') === 'lazy' || !img.attrs.src) continue;
      const f = resolveAsset(ctx, img.attrs.src);
      if (f) images += fileSize(f);
    }
    const jsPage = js.total;
    total += css + fonts + images + jsPage;
    info.push(`dist/${p.rel}: ${total} bytes (html ${parts.html}, css ${css}, js ${jsPage}, fuentes ${fonts}, imágenes ${images})`);
    if (total > LOAD_BUDGET) problems.push(`dist/${p.rel}: ${total} bytes de carga inicial (límite ${LOAD_BUDGET})`);
  }
  return verdict(id, name, problems, info);
}

// --- <img> con dimensiones --------------------------------------------------------------------------
export function checkImages(ctx) {
  const id = 'imagenes-dimensiones';
  const name = 'Cada <img> declara width y height (R15.3)';
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const problems = [];
  let n = 0;
  for (const p of pages) {
    for (const img of tagsOf(p.html, 'img')) {
      n++;
      for (const a of ['width', 'height']) {
        if (!(img.attrs[a] ?? '').trim()) problems.push(`dist/${p.rel}: <img src="${img.attrs.src ?? ''}"> sin ${a}`);
      }
    }
  }
  return verdict(id, name, problems, [`${n} imágenes`]);
}

// --- 16: CSP y hash del script en línea ----------------------------------------------------------------
export function checkCsp(ctx) {
  const id = 'csp';
  const name = 'CSP presente en cada página y hash del script en línea coincidente (R16.4, R16.7)';
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const problems = [];
  for (const p of pages) {
    const where = `dist/${p.rel}`;
    const meta = tagsOf(p.html, 'meta').find((t) => (t.attrs['http-equiv'] ?? '').toLowerCase() === 'content-security-policy');
    if (!meta) {
      problems.push(`${where}: falta la meta Content-Security-Policy`);
      continue;
    }
    const policy = decode(meta.attrs.content ?? '');
    const directives = new Map();
    for (const part of policy.split(';')) {
      const [dName, ...vals] = part.trim().split(/\s+/);
      if (dName) directives.set(dName.toLowerCase(), vals);
    }
    if (!(directives.get('default-src') ?? []).includes("'self'")) problems.push(`${where}: default-src debe incluir 'self'`);
    if (!(directives.get('style-src') ?? []).includes("'self'")) problems.push(`${where}: style-src debe incluir 'self'`);
    if (/'unsafe-inline'|'unsafe-eval'/.test(policy)) problems.push(`${where}: la CSP usa 'unsafe-inline' o 'unsafe-eval'`);
    const declared = new Set((directives.get('script-src') ?? []).filter((v) => /^'sha256-/.test(v)).map((v) => v.slice(1, -1)));
    const actual = new Set();
    for (const s of inlineScripts(p.html)) {
      const h = `sha256-${createHash('sha256').update(s.body).digest('base64')}`;
      actual.add(h);
      if (!declared.has(h)) problems.push(`${where}: el hash del script en línea (${h}) no está declarado en script-src`);
    }
    for (const h of declared) if (!actual.has(h)) problems.push(`${where}: el hash declarado ${h} no corresponde a ningún script en línea`);
    if (styleBlocksOf(p.html).length > 0) problems.push(`${where}: hay un <style> en línea (style-src 'self' lo bloquea)`);
    if (/<[a-z][^>]*\sstyle\s*=/i.test(stripComments(p.html))) problems.push(`${where}: hay un atributo style="" en el HTML servido`);
  }
  return verdict(id, name, problems, [`${pages.length} páginas`]);
}

// --- 17: recursos externos -------------------------------------------------------------------------------
const EXTERNAL = /^(?:[a-z][a-z0-9+.-]*:)?\/\/|^(?:https?|ftp|wss?):/i;
const isExternal = (v) => EXTERNAL.test(v.trim());

function allowedLinkTargets(ctx) {
  const set = new Set();
  for (const f of ['release.json', 'contact.json']) {
    const d = readJson(join(ctx.dataDir, f), {}) ?? {};
    for (const v of Object.values(d)) if (typeof v === 'string' && /^https:\/\//.test(v)) set.add(v);
  }
  return set;
}

/** Origen propio del sitio (`site` de astro.config.mjs) para validar canonical y hreflang. */
let siteOriginCache;
function siteOrigin(ctx) {
  if (siteOriginCache !== undefined) return siteOriginCache;
  siteOriginCache = null;
  try {
    const cfg = readText(join(ctx.landingDir, 'astro.config.mjs'));
    const m = /site:\s*['"]([^'"]+)['"]/.exec(cfg);
    if (m) siteOriginCache = new URL(m[1]).origin;
  } catch {
    siteOriginCache = null;
  }
  return siteOriginCache;
}

/** ¿Es `href` una URL absoluta hacia el propio sitio publicado? */
function isSelfSiteUrl(ctx, href) {
  const origin = siteOrigin(ctx);
  if (!origin) return false;
  try {
    return new URL(href).origin === origin;
  } catch {
    return false;
  }
}

export function checkExternalResources(ctx) {
  const id = 'recursos-externos';
  const name = 'Sin recursos ni peticiones externas; enlaces externos solo de release.json o contact.json (R16.2, R16.6, R16.8)';
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const allowed = allowedLinkTargets(ctx);
  const problems = [];
  const urlsIn = (css) => {
    const out = [];
    for (const m of css.matchAll(/@import\s+(?:url\(\s*)?["']?([^"')\s;]+)/gi)) out.push(m[1]);
    for (const m of css.matchAll(/url\(\s*["']?([^"')]+)["']?\s*\)/gi)) out.push(m[1]);
    return out;
  };
  for (const p of pages) {
    const where = `dist/${p.rel}`;
    for (const [tag, attrs] of [
      ['script', ['src']],
      ['link', ['href']],
      ['img', ['src', 'srcset']],
      ['source', ['src', 'srcset']],
      ['video', ['src', 'poster']],
      ['audio', ['src']],
      ['embed', ['src']],
      ['object', ['data']],
      ['form', ['action']],
    ]) {
      for (const t of tagsOf(p.html, tag)) {
        // canonical y hreflang (rel="alternate") son metadatos SEO con URL absoluta del propio
        // sitio (site/base de astro.config, tarea 22.10): no cargan ningún recurso externo.
        if (tag === 'link' && /\b(?:canonical|alternate)\b/.test((t.attrs.rel ?? '').toLowerCase())) {
          const href = t.attrs.href ?? '';
          if (isExternal(href) && !isSelfSiteUrl(ctx, href)) {
            problems.push(`${where}: <link rel="${t.attrs.rel}"> apunta fuera del sitio (${href})`);
          }
          continue;
        }
        for (const a of attrs) {
          const v = t.attrs[a];
          if (v && v.split(',').some((part) => isExternal(part.trim().split(/\s+/)[0] ?? ''))) {
            problems.push(`${where}: <${tag}> con ${a} externo (${v})`);
          }
        }
      }
    }
    if (tagsOf(p.html, 'iframe').length > 0) problems.push(`${where}: contiene un <iframe>`);
    for (const a of tagsOf(p.html, 'a')) {
      const href = a.attrs.href ?? '';
      if (/^https?:\/\//i.test(href) || href.startsWith('//')) {
        if (!allowed.has(href)) problems.push(`${where}: enlace externo ${href} que no viene de release.json ni de contact.json`);
      }
    }
    for (const css of styleBlocksOf(p.html)) for (const u of urlsIn(css)) if (isExternal(u)) problems.push(`${where}: <style> con recurso externo (${u})`);
    for (const s of inlineScripts(p.html)) problems.push(...scanJs(s.body, `${where}: script en línea`));
  }
  for (const css of loadDistText(ctx, '.css')) {
    for (const u of urlsIn(css.text)) if (isExternal(u)) problems.push(`dist/${css.rel}: recurso externo (${u})`);
  }
  for (const js of loadDistText(ctx, '.js')) problems.push(...scanJs(js.text, `dist/${js.rel}`));
  return verdict(id, name, problems);
}

/** Peticiones de red y URLs literales en JavaScript. */
function scanJs(code, where) {
  const out = [];
  for (const re of [/\bfetch\s*\(/, /\bXMLHttpRequest\b/, /\bsendBeacon\b/, /\bWebSocket\b/, /\bEventSource\b/]) {
    const m = re.exec(code);
    if (m) out.push(`${where}: usa ${m[0].replace(/\s*\($/, '')}`);
  }
  for (const m of code.matchAll(/https?:\/\/[^\s"'`)]+/g)) {
    if (!/^https?:\/\/www\.w3\.org\//.test(m[0])) out.push(`${where}: URL literal ${m[0]}`);
  }
  return out;
}

// --- 18: almacenamiento -------------------------------------------------------------------------------------
// R16.13 prohíbe geolocalización, huella digital e identificadores persistentes. NO prohíbe leer
// la cadena del agente de usuario: R24.7 permite la detección de iPhone/iPad "que solo lee la cadena
// del agente de usuario, sin guardarla ni enviarla". Por eso `navigator.userAgent` queda fuera de la
// lista (su exfiltración la seguiría marcando scanJs: fetch, sendBeacon, localStorage, etc.), pero
// `userAgentData`, `platform`, `hardwareConcurrency`, `deviceMemory`, `plugins` y `mimeTypes` siguen
// prohibidos porque son vectores de huella y no hacen falta.
const FORBIDDEN_APIS = [
  [/\bsessionStorage\b/, 'sessionStorage'],
  [/\bindexedDB\b/, 'indexedDB'],
  [/document\s*\.\s*cookie\b/, 'document.cookie'],
  [/navigator\s*\.\s*geolocation\b/, 'navigator.geolocation'],
  [/navigator\s*\.\s*(userAgentData|platform|hardwareConcurrency|deviceMemory|plugins|mimeTypes)\b/, 'identificadores del navegador (navigator.*)'],
];
const ALLOWED_METHODS = ['getItem', 'setItem', 'removeItem'];
const THEME_KEY = 'fuga-tema';

function scanStorage(code, where) {
  const out = [];
  const keys = new Set();
  for (const [re, label] of FORBIDDEN_APIS) if (re.test(code)) out.push(`${where}: referencia a ${label}`);
  const total = [...code.matchAll(/localStorage/g)].length;
  let matched = 0;
  for (const m of code.matchAll(/localStorage\s*\.\s*(\w+)\s*\(\s*([^,)]*)/g)) {
    matched++;
    if (!ALLOWED_METHODS.includes(m[1])) {
      out.push(`${where}: localStorage.${m[1]}() no está permitido`);
      continue;
    }
    const arg = m[2].trim();
    const lit = /^(['"`])(.*)\1$/.exec(arg);
    if (lit) {
      keys.add(lit[2]);
      if (lit[2] !== THEME_KEY) out.push(`${where}: localStorage usa la clave "${lit[2]}" (solo se permite ${THEME_KEY})`);
    } else if (/^[A-Za-z_$][\w$]*$/.test(arg)) {
      const defs = [...code.matchAll(new RegExp(`(?<![\\w$.])${arg.replace(/\$/g, '\\$')}\\s*=\\s*([\`'"])([^\`'"]*)\\1`, 'g'))].map((d) => d[2]);
      if (defs.length === 0) out.push(`${where}: la clave de localStorage (${arg}) no es un literal comprobable`);
      for (const d of defs) {
        keys.add(d);
        if (d !== THEME_KEY) out.push(`${where}: localStorage usa la clave "${d}" (solo se permite ${THEME_KEY})`);
      }
    } else {
      out.push(`${where}: la clave de localStorage (${arg}) no es un literal comprobable`);
    }
  }
  if (matched < total) out.push(`${where}: acceso a localStorage que no es getItem, setItem o removeItem con una clave literal`);
  return { problems: out, keys };
}

export function checkStorage(ctx) {
  const id = 'almacenamiento';
  const name = 'Solo la clave fuga-tema en localStorage; sin otras APIs de almacenamiento ni identificadores (R16.9, R16.10)';
  const pages = loadPages(ctx);
  if (pages.length === 0) return noDist(id, name);
  const problems = [];
  const keys = new Set();
  const visit = (code, where) => {
    const r = scanStorage(code, where);
    problems.push(...r.problems);
    for (const k of r.keys) keys.add(k);
  };
  for (const js of loadDistText(ctx, '.js')) visit(js.text, `dist/${js.rel}`);
  for (const p of pages) for (const s of inlineScripts(p.html)) visit(s.body, `dist/${p.rel}: script en línea`);
  return verdict(id, name, problems, [`claves de localStorage: ${[...keys].join(', ') || 'ninguna'}`]);
}

export const run = (ctx) => [
  checkMeta(ctx),
  checkJsBudget(ctx),
  checkInitialLoad(ctx),
  checkImages(ctx),
  checkCsp(ctx),
  checkExternalResources(ctx),
  checkStorage(ctx),
];
