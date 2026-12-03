// Comprobaciones estructurales: i18n, independencia de Gradle, símbolos, datos (release, contacto,
// medios), Tabla_Fuentes y archivos de referencia fuera del sitio.
import { join, basename } from 'node:path';
import { createHash } from 'node:crypto';
import { diffKeys, findEmpty, entries, getPath } from '../../src/lib/i18n.ts';
import { parseReleaseConfig, isHttpsUrl } from '../../src/lib/release.ts';
import { compareGeometry } from '../../src/lib/symbol.ts';
import { pass, fail, pending, verdict, readText, readBytes, readJson, exists, walk, loadPages } from '../lib/util.mjs';

const readDict = (ctx, lang) => readJson(join(ctx.i18nDir, `${lang}.json`), null);
const rel = (ctx, p) => p.replace(ctx.landingDir, 'landing').replaceAll('\\', '/');

// --- 1 y 2: i18n -----------------------------------------------------------------------------
export function checkI18nParity(ctx) {
  const id = 'i18n-paridad';
  const name = 'Paridad de claves i18n ES/EN (R2.3)';
  const es = readDict(ctx, 'es');
  const en = readDict(ctx, 'en');
  if (!es || !en) return fail(id, name, ['src/i18n/es.json o en.json no existe o no es JSON válido']);
  const diffs = diffKeys(es, en, 'es.json', 'en.json').map((d) => `src/i18n/${d}`);
  return verdict(id, name, diffs, [`${entries(es).length} claves en cada idioma`]);
}

export function checkI18nEmpty(ctx) {
  const id = 'i18n-vacios';
  const name = 'Valores i18n no vacíos ni solo espacios (R2.4)';
  const problems = [];
  for (const lang of ['es', 'en']) {
    const d = readDict(ctx, lang);
    if (!d) return fail(id, name, [`src/i18n/${lang}.json no existe o no es JSON válido`]);
    for (const key of findEmpty(d)) problems.push(`src/i18n/${lang}.json: la clave ${key} está vacía`);
  }
  return verdict(id, name, problems);
}

// --- 3: independencia de Gradle --------------------------------------------------------------
const GRADLE_SKIP = ['node_modules', '.git', '.gradle', '.venv', 'build', '.kotlin', '.validation-scratch', 'landing', 'dist', '.astro', 'assets'];
export function checkGradle(ctx) {
  const id = 'gradle';
  const name = 'La cadena "landing" no aparece en settings.gradle* ni build.gradle* (R1.7)';
  const problems = [];
  const files = walk(ctx.repoDir, GRADLE_SKIP).filter((f) => /(^|\/)(settings|build)\.gradle(\.kts)?$/.test(f));
  for (const f of files) {
    readText(join(ctx.repoDir, f))
      .split(/\r?\n/)
      .forEach((line, i) => {
        if (/landing/i.test(line)) problems.push(`${f}: línea ${i + 1} contiene "landing"`);
      });
  }
  return verdict(id, name, problems, [`${files.length} archivos Gradle revisados`]);
}

// --- 4: símbolos y favicon -------------------------------------------------------------------
export function checkSymbols(ctx) {
  const id = 'simbolos';
  const name = 'Símbolo y favicon idénticos a branding/ (R6.8, R6.10)';
  const dualFile = join(ctx.brandingDir, 'fuga-symbol.svg');
  const monoFile = join(ctx.brandingDir, 'fuga-symbol-mono.svg');
  if (!exists(dualFile) || !exists(monoFile)) return fail(id, name, ['branding/fuga-symbol.svg o fuga-symbol-mono.svg no existe']);
  const dual = readText(dualFile);
  const mono = readText(monoFile);
  const problems = [];
  let found = 0;
  for (const page of loadPages(ctx)) {
    for (const m of page.html.matchAll(/<svg\b[^>]*\bclass="simbolo simbolo--(noche|dia)[^"]*"[^>]*>[\s\S]*?<\/svg>/g)) {
      found++;
      const r =
        m[1] === 'noche'
          ? compareGeometry(dual, m[0])
          : compareGeometry(mono, m[0], { 'var(--primario)': '#8ED1AA' });
      for (const d of r.differences) problems.push(`dist/${page.rel}: símbolo de ${m[1]}: ${d}`);
    }
  }
  if (found === 0) problems.push('dist/: no se encontró ningún símbolo (svg.simbolo)');

  const favicons = [join(ctx.publicDir, 'favicon.svg'), join(ctx.distDir, 'favicon.svg')].filter(exists);
  if (favicons.length === 0) problems.push('public/favicon.svg no existe');
  for (const file of favicons) {
    const fav = readText(file);
    const where = rel(ctx, file);
    if (!/<rect\b[^>]*\bwidth="96"[^>]*\bheight="96"[^>]*\bfill="#0E1B20"/i.test(fav)) {
      problems.push(`${where}: falta el <rect> de fondo sólido #0E1B20`);
    }
    for (const d of compareGeometry(dual, fav).differences) problems.push(`${where}: ${d}`);
    const scale = Number(/scale\(([\d.]+)\)/.exec(fav)?.[1]);
    if (!(scale > 0 && scale <= 0.7)) problems.push(`${where}: la escala del símbolo (${scale}) debe ser como máximo 0,7`);
  }
  return verdict(id, name, problems, [`${found} símbolos en dist/ y ${favicons.length} favicon(s) comprobados`]);
}

// --- 5 y 6: release.json ---------------------------------------------------------------------
function releaseErrors(ctx) {
  const file = join(ctx.dataDir, 'release.json');
  if (!exists(file)) return { missing: true, errors: ['src/data/release.json no existe'] };
  const raw = readJson(file, null);
  if (raw === null) return { missing: true, errors: ['src/data/release.json no es JSON válido'] };
  return { missing: false, ...parseReleaseConfig(raw) };
}

export function checkReleaseUrls(ctx) {
  const id = 'release-urls';
  const name = 'URLs de release.json con esquema https:// (R12.6)';
  const r = releaseErrors(ctx);
  const problems = r.errors.filter((e) => /Url:|^(fecha|version|minAndroid):|no existe|no es JSON/.test(e)).map((e) => `src/data/release.json: ${e}`);
  return verdict(id, name, problems);
}

export function checkReleaseFields(ctx) {
  const id = 'release-campos';
  const name = 'sha256 (64 hexadecimales) y tamanoMB (número finito > 0) de release.json (R12.7)';
  const r = releaseErrors(ctx);
  const problems = r.errors.filter((e) => /^(sha256|tamanoMB):/.test(e)).map((e) => `src/data/release.json: ${e}`);
  return verdict(id, name, problems);
}

// --- contacto --------------------------------------------------------------------------------
export function checkContact(ctx) {
  const id = 'contacto';
  const name = 'Datos de contact.json válidos (R13.6)';
  const raw = readJson(join(ctx.dataDir, 'contact.json'), null);
  if (raw === null) return fail(id, name, ['src/data/contact.json no existe o no es JSON válido']);
  const problems = [];
  for (const f of ['portafolio', 'github', 'linkedin']) {
    const v = raw[f];
    if (v !== undefined && v !== null && v !== '' && !isHttpsUrl(v)) problems.push(`src/data/contact.json: ${f}: debe ser una URL https:// válida`);
  }
  const c = raw.correo;
  if (c !== undefined && c !== null && c !== '' && !(typeof c === 'string' && /^[^\s@:]+@[^\s@]+\.[^\s@]+$/.test(c))) {
    problems.push('src/data/contact.json: correo: debe ser una dirección de correo sin "mailto:"');
  }
  return verdict(id, name, problems);
}

/** Datos reales que faltan: se informan como PENDIENTE, nunca como fallo. */
export function checkReleasePending(ctx) {
  const id = 'pendientes-datos';
  const name = 'Release, contacto y datos reales pendientes (informativo)';
  const details = [];
  const rel = readJson(join(ctx.dataDir, 'release.json'), {}) ?? {};
  for (const f of ['version', 'fecha', 'apkUrl', 'releaseUrl', 'repoUrl', 'tamanoMB', 'sha256', 'demoUrl', 'devpostUrl']) {
    const v = rel[f];
    if (v === undefined || v === null || v === '') details.push(`release.json: ${f} pendiente`);
  }
  const contact = readJson(join(ctx.dataDir, 'contact.json'), {}) ?? {};
  const empty = ['nombre', 'portafolio', 'github', 'linkedin', 'correo'].filter((f) => !contact[f]);
  if (empty.length === 5) details.push('contact.json: sin datos de contacto (el bloque de contacto se omite)');
  else if (empty.length > 0) details.push(`contact.json: campos vacíos: ${empty.join(', ')}`);
  return details.length > 0 ? pending(id, name, details) : pass(id, name);
}

// --- 13 y 14: medios -------------------------------------------------------------------------
export function checkMedia(ctx) {
  const id = 'medios-rutas';
  const name = 'Las rutas de media.json existen en public/media/ (R10.12)';
  const slots = readJson(join(ctx.dataDir, 'media.json'), null);
  if (!Array.isArray(slots)) return fail(id, name, ['src/data/media.json no existe o no es una lista']);
  const problems = [];
  for (const s of slots) {
    for (const f of ['dia', 'noche']) {
      const v = s[f];
      if (typeof v === 'string' && v.trim() !== '' && !exists(join(ctx.publicDir, 'media', v.replace(/^\/+/, '')))) {
        problems.push(`src/data/media.json: ranura ${s.id}, campo ${f}: public/media/${v} no existe`);
      }
    }
  }
  return verdict(id, name, problems, [`${slots.length} ranuras`]);
}

export function checkMediaPending(ctx) {
  const id = 'medios-pendientes';
  const name = 'Ranuras_Captura pendientes o parciales (informativo, R10.13)';
  const slots = readJson(join(ctx.dataDir, 'media.json'), []) ?? [];
  const details = [];
  for (const s of slots) {
    const d = String(s.dia ?? '').trim();
    const n = String(s.noche ?? '').trim();
    if (d === '' && n === '') details.push(`${s.id}: pendiente (sin captura)`);
    else if (d === '' || n === '') details.push(`${s.id}: parcial (falta la variante de ${d === '' ? 'día' : 'noche'})`);
  }
  return details.length > 0 ? pending(id, name, details) : pass(id, name, ['todas las ranuras tienen ambas variantes']);
}

// --- 15: Tabla_Fuentes -----------------------------------------------------------------------
export const ALLOWED_SOURCES = ['README.md', 'docs/delivery-state.md', 'app/src/main/AndroidManifest.xml'];

const splitRow = (line) =>
  line
    .trim()
    .replace(/^\|/, '')
    .replace(/\|$/, '')
    .split(/(?<!\\)\|/)
    .map((c) => c.trim().replaceAll('\\|', '|'));

/** Filas de la Tabla_Fuentes del README de la landing: seis columnas, la primera "Sxx". */
export function parseFuentesTable(markdown) {
  const rows = [];
  for (const line of markdown.split(/\r?\n/)) {
    if (!line.trim().startsWith('|')) continue;
    const c = splitRow(line);
    if (c.length >= 6 && /^S\d+$/.test(c[0])) {
      rows.push({ id: c[0], es: c[1], en: c[2], origen: c[3], ubicacion: c[4], estado: c[5] });
    }
  }
  return rows;
}

export function checkFuentes(ctx) {
  const id = 'tabla-fuentes';
  const name = 'Tabla_Fuentes: cada afirmación tiene fila y cada fila Confirmada tiene origen válido (R9.7, R9.8)';
  const fuentes = readJson(join(ctx.dataDir, 'fuentes.json'), null);
  const readme = join(ctx.landingDir, 'README.md');
  if (!fuentes) return fail(id, name, ['src/data/fuentes.json no existe o no es JSON válido']);
  if (!exists(readme)) return fail(id, name, ['landing/README.md no existe (aquí vive la Tabla_Fuentes)']);
  const es = readDict(ctx, 'es') ?? {};
  const en = readDict(ctx, 'en') ?? {};
  const rows = parseFuentesTable(readText(readme));
  const byId = new Map(rows.map((r) => [r.id, r]));
  const ids = fuentes.ids ?? {};
  const claims = fuentes.afirmaciones ?? {};
  const problems = [];

  for (const [key, list] of Object.entries(claims)) {
    if (getPath(es, key) === undefined) problems.push(`fuentes.json: la clave i18n ${key} no existe en es.json`);
    for (const sid of list) if (!ids[sid]) problems.push(`${sid}: referenciado por ${key} pero sin entrada en fuentes.json`);
  }
  const allIds = [...new Set(Object.values(claims).flat())];
  for (const sid of allIds) {
    if (!byId.has(sid)) {
      const keys = Object.entries(claims).filter(([, l]) => l.includes(sid)).map(([k]) => k);
      problems.push(`${sid}: referenciado por ${keys.join(', ')} sin fila en la Tabla_Fuentes del README`);
    }
  }

  const referencedBy = (sid) => Object.entries(claims).filter(([, l]) => l.includes(sid)).map(([k]) => k);
  const pendientes = [];
  let confirmadas = 0;
  for (const row of rows) {
    const meta = ids[row.id];
    if (!meta) {
      problems.push(`${row.id}: fila de la Tabla_Fuentes sin entrada en fuentes.json`);
      continue;
    }
    if (row.origen !== (meta.origen ?? '') || row.ubicacion !== (meta.ubicacion ?? '')) {
      problems.push(`${row.id}: el origen o la ubicación de la fila no coincide con fuentes.json`);
    }
    const keys = referencedBy(row.id);
    if (keys.length > 0) {
      if (!keys.some((k) => getPath(es, k)?.trim() === row.es)) problems.push(`${row.id}: el texto ES de la fila no coincide con ninguna de las claves ${keys.join(', ')}`);
      if (!keys.some((k) => getPath(en, k)?.trim() === row.en)) problems.push(`${row.id}: el texto EN de la fila no coincide con ninguna de las claves ${keys.join(', ')}`);
    }
    if (row.estado === 'Pendiente') {
      pendientes.push(row.id);
    } else if (row.estado === 'Confirmada') {
      confirmadas++;
      if (!ALLOWED_SOURCES.includes(row.origen)) problems.push(`${row.id}: origen no permitido (${row.origen || 'vacío'}); solo ${ALLOWED_SOURCES.join(', ')}`);
      else if (!exists(join(ctx.repoDir, row.origen))) problems.push(`${row.id}: el archivo de origen ${row.origen} no existe`);
      if (row.ubicacion === '') problems.push(`${row.id}: falta la ubicación en el archivo de origen`);
    } else {
      problems.push(`${row.id}: el estado debe ser Confirmada o Pendiente (es "${row.estado}")`);
    }
  }
  const details = [`${rows.length} filas: ${confirmadas} Confirmada, ${pendientes.length} Pendiente`];
  if (pendientes.length > 0) details.push(`Pendiente: ${pendientes.join(', ')}`);
  return verdict(id, name, problems, details);
}

// --- Archivos de referencia fuera de dist/ y public/ (R1.10) --------------------------------
const REFERENCE = ['landing-design.md', 'escena-dia.svg', 'escena-noche.svg', 'referencia-escena.png', 'fuga-mark-concept.png'];
export function checkReferenceFiles(ctx) {
  const id = 'referencias-fuera';
  const name = 'Los archivos de referencia no están en public/ ni en dist/ (R1.10)';
  const hash = (b) => createHash('sha256').update(b).digest('hex');
  const known = new Set();
  for (const f of REFERENCE) {
    const p = join(ctx.landingDir, f);
    if (exists(p)) known.add(hash(readBytes(p)));
  }
  const problems = [];
  for (const [dirName, dir] of [['public', ctx.publicDir], ['dist', ctx.distDir]]) {
    for (const f of walk(dir)) {
      if (REFERENCE.includes(basename(f))) problems.push(`${dirName}/${f}: es un archivo de referencia`);
      else if (known.has(hash(readBytes(join(dir, f))))) problems.push(`${dirName}/${f}: su contenido es idéntico a un archivo de referencia`);
    }
  }
  return verdict(id, name, problems);
}

export const run = (ctx) => [
  checkI18nParity(ctx),
  checkI18nEmpty(ctx),
  checkGradle(ctx),
  checkSymbols(ctx),
  checkReleaseUrls(ctx),
  checkReleaseFields(ctx),
  checkContact(ctx),
  checkMedia(ctx),
  checkMediaPending(ctx),
  checkReleasePending(ctx),
  checkFuentes(ctx),
  checkReferenceFiles(ctx),
];
