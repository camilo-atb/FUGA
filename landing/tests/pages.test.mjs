import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const raw = readFileSync(here(`../dist/${file}`), 'utf8');
  const html = decode(raw);
  const d = dicts[lang];

  test(`${file}: lang y título aprobados (D-L7) y descripción propia`, () => {
    assert.match(raw, new RegExp(`<html[^>]*\\blang="${lang}"`));
    assert.ok(html.includes(`<title>${d.meta.title}</title>`));
    assert.ok(html.includes(`<meta name="description" content="${d.meta.description}"`));
  });

  test(`${file}: un único <h1> y jerarquía de encabezados sin saltos de nivel`, () => {
    assert.equal((raw.match(/<h1\b/g) ?? []).length, 1);
    const niveles = [...raw.matchAll(/<h([1-6])\b/g)].map((m) => Number(m[1]));
    assert.equal(niveles[0], 1);
    for (let i = 1; i < niveles.length; i++) {
      assert.ok(niveles[i] <= niveles[i - 1] + 1, `salto de h${niveles[i - 1]} a h${niveles[i]} (posición ${i})`);
    }
  });

  test(`${file}: estructura semántica: header, nav con nombre, main, footer y secciones con aria-labelledby`, () => {
    assert.equal((raw.match(/<header\b/g) ?? []).length, 1);
    assert.equal((raw.match(/<main\b/g) ?? []).length, 1);
    assert.equal((raw.match(/<footer\b/g) ?? []).length, 1);
    for (const nav of raw.matchAll(/<nav\b[^>]*>/g)) assert.match(nav[0], /aria-label="[^"]+"/);
    const secciones = [...raw.matchAll(/<section\b[^>]*>/g)].map((m) => m[0]);
    // héroe, qué es, cómo funciona, privacidad, cómo probarla, especificaciones, preguntas,
    // detrás de FUGA, hacia dónde crecer y descargar (D-L9, tareas 18 y 22).
    assert.equal(secciones.length, 10);
    for (const s of secciones) {
      const ref = /aria-labelledby="([^"]+)"/.exec(s)?.[1];
      assert.ok(ref, `sección sin aria-labelledby: ${s}`);
      assert.ok(new RegExp(`\\bid="${ref}"`).test(raw), `no existe id=${ref}`);
    }
  });

  test(`${file}: una sección por ancla del encabezado, con un h2 coherente con el id`, () => {
    for (const name of ['what', 'how', 'privacy', 'download']) {
      const id = d.anchors[name];
      const s = new RegExp(`<section\\b[^>]*\\bid="${id}"[^>]*>[\\s\\S]*?</section>`).exec(raw)?.[0] ?? '';
      assert.ok(s, `falta la sección ${id}`);
      assert.equal((s.match(/<h2\b/g) ?? []).length, 1, id);
      assert.ok(s.includes(`id="${id}-titulo"`), id);
    }
  });

  test(`${file}: "Saltar al contenido" apunta a <main id="contenido" tabindex="-1">`, () => {
    assert.match(raw, /<body><a class="skip-link" href="#contenido">/);
    assert.match(raw, /<main\b[^>]*\bid="contenido"[^>]*\btabindex="-1"|<main\b[^>]*\btabindex="-1"[^>]*\bid="contenido"/);
  });

  test(`${file}: todas las anclas y aria-controls resuelven a un id`, () => {
    for (const m of raw.matchAll(/href="#([^"]+)"/g)) assert.ok(new RegExp(`\\bid="${m[1]}"`).test(raw), `ancla #${m[1]}`);
    for (const m of raw.matchAll(/aria-controls="([^"]+)"/g)) assert.ok(new RegExp(`\\bid="${m[1]}"`).test(raw), m[1]);
  });

  test(`${file}: sin atributos style, <style>, iframes ni scripts externos; los scripts propios son archivos`, () => {
    assert.ok(!/\sstyle="/.test(raw));
    assert.ok(!/<style[\s>]/.test(raw));
    assert.equal((raw.match(/<iframe\b/g) ?? []).length, 0);
    for (const s of raw.matchAll(/<script\b[^>]*\bsrc="([^"]+)"/g)) {
      assert.ok(s[1].startsWith('/') && !s[1].startsWith('//'), `script externo: ${s[1]}`);
    }
    // Ningún recurso cargable (hoja de estilo, preload, icono, modulepreload) apunta a un host externo.
    // canonical/alternate(hreflang) sí son https: son metadatos SEO, no cargan recursos (tarea 22.10).
    for (const l of raw.matchAll(/<link\b[^>]*>/g)) {
      const rel = /rel="([^"]+)"/.exec(l[0])?.[1] ?? '';
      if (/canonical|alternate/.test(rel)) continue;
      assert.ok(!/href="https?:/.test(l[0]), `recurso <link> externo: ${l[0]}`);
    }
    assert.ok(!/<img\b[^>]*src="https?:/.test(raw));
  });

  test(`${file}: los enlaces internos son rutas del sitio (pasan por withBase) y los externos llevan rel seguro`, () => {
    for (const a of raw.matchAll(/<a\b[^>]*>/g)) {
      const href = /href="([^"]*)"/.exec(a[0])?.[1];
      assert.ok(href !== undefined, a[0]);
      if (/^https?:/.test(href)) assert.match(a[0], /rel="[^"]*noopener[^"]*"/);
      else assert.ok(href.startsWith('#') || href.startsWith('/') || href.startsWith('mailto:'), href);
    }
    // El idioma enlaza a la ruta equivalente (con el prefijo de base /FUGA/, tarea 22.10).
    assert.ok(raw.includes(lang === 'es' ? 'href="/FUGA/en/"' : 'href="/FUGA/"'));
  });

  test(`${file}: sin las palabras Visita/Visit ni Session como nombre del Rato o la Llegada`, () => {
    const visible = raw.replace(/<script[\s\S]*?<\/script>/g, '').replace(/<[^>]+>/g, ' ');
    assert.ok(!/\bvisitas?\b|\bvisits?\b/i.test(visible));
    assert.ok(!/\bsessions?\b/i.test(visible));
    assert.ok(!/[!¡]/.test(visible.replace(/&[a-z#0-9]+;/gi, '')));
  });

  test(`${file}: cada texto visible de las secciones sale del diccionario (idioma coherente)`, () => {
    assert.ok(html.includes(d.hero.h1));
    assert.ok(html.includes(d.privacy.title));
    assert.ok(html.includes(d.footer.privacyNote));
  });

  test(`${file}: el favicon declarado (con base /FUGA/) existe en public/`, () => {
    const href = /<link rel="icon"[^>]*href="([^"]+)"/.exec(raw)?.[1];
    assert.equal(href, '/FUGA/favicon.svg');
    assert.ok(existsSync(here('../public/favicon.svg')));
  });
}

test('con el CTA deshabilitado no hay ningún botón con relleno primario (D-L8); el CTA es tonal', () => {
  for (const file of ['index.html', 'en/index.html']) {
    const raw = readFileSync(here(`../dist/${file}`), 'utf8');
    assert.ok(!/class="[^"]*\bbtn--primario\b/.test(raw), 'ningún relleno --primario con el CTA en Próximamente');
    const tonales = [...raw.matchAll(/<span\b[^>]*data-cta="soon"/g)].length;
    assert.equal(tonales, 2, 'el CTA del héroe y el de la sección Descargar (nunca ambos en el mismo viewport)');
    // Los únicos `btn--secundario` admitidos con la Release vacía son los enlaces salientes de la
    // sección "Descargar" (video de la demo y, si existe, Devpost): son <a href rel="noopener …">,
    // no CTAs de descarga inventados. El video ya existe aunque la Release no (tarea 20.1, R12.10).
    const secundarios = [...raw.matchAll(/<a\b[^>]*class="[^"]*btn--secundario[^"]*"[^>]*>/g)].map((m) => m[0]);
    for (const s of secundarios) {
      assert.match(s, /rel="noopener noreferrer"/, `el botón secundario debe ser un enlace saliente: ${s}`);
      assert.match(s, /href="https:\/\//, `el botón secundario debe apuntar a una URL https saliente: ${s}`);
    }
    // Ningún <span>/<button> con relleno secundario que simule un CTA sin href.
    assert.ok(!/<(?:span|button)\b[^>]*class="[^"]*btn--secundario/.test(raw), 'sin pseudo-botones secundarios sin enlace');
  }
});

test('no se publican archivos de referencia en dist/', () => {
  for (const f of ['landing-design.md', 'escena-dia.svg', 'escena-noche.svg', 'referencia-escena.png', 'fuga-mark-concept.png']) {
    assert.ok(!existsSync(here(`../dist/${f}`)), f);
  }
});
