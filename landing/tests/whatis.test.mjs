import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const fuentes = json('../src/data/fuentes.json');
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

const VERBOS_DE_EFECTO = [
  /\bmejora(r|n|s)?\b/i,
  /\breduce\b|\breducir\b/i,
  /\baumenta\b|\baumentar\b/i,
  /\bcura\b|\bcurar\b/i,
  /ayuda a concentrarte/i,
  /\bimproves?\b/i,
  /\breduces?\b/i,
  /\bincreases?\b/i,
  /\bcures?\b/i,
  /helps? you (focus|concentrate)/i,
];

const LITERAL_ES =
  'A veces abres una app por un momento y terminas lejos de lo que querías hacer. FUGA no te regaña ni te bloquea: te recuerda, con tus propias palabras, a qué querías volver.';

test('texto literal aprobado (D-L4) en español', () => {
  assert.equal(dicts.es.whatIs.body, LITERAL_ES);
});

for (const lang of ['es', 'en']) {
  const d = dicts[lang];
  test(`${lang}: máximo 4 frases (con la cita), sin cifras y sin verbos de efecto`, () => {
    const frases = d.whatIs.body.split(/[.!?]+/).filter((s) => s.trim()).length + 1;
    assert.ok(frases <= 4, `${frases} frases`);
    const todo = `${d.whatIs.body} ${d.whatIs.quote}`;
    assert.ok(!/\d/.test(todo));
    for (const re of VERBOS_DE_EFECTO) assert.ok(!re.test(todo), String(re));
  });

  test(`${lang}: la cita es una de las frases de ejemplo del héroe, sin comillas de testimonio`, () => {
    const frases = [...Object.values(d.hero.phrasesDay), ...Object.values(d.hero.phrasesNight)];
    assert.ok(frases.includes(d.whatIs.quote));
    assert.ok(!/["“”«»]/.test(d.whatIs.quote));
  });

  test(`${lang}: la Invitación se describe con exactamente tres acciones y sin obligación`, () => {
    const nota = d.how.step2.note;
    const acciones = lang === 'es' ? ['Ver opciones', 'Más tarde', 'Ahora no'] : ['View options', 'Later', 'Not now'];
    for (const a of acciones) assert.ok(nota.includes(a), a);
    assert.ok(!/\bdebes\b|tienes que|\bmust\b|have to/i.test(nota));
    assert.ok(/sin sonido ni vibración|no sound or vibration/.test(nota));
  });

  test(`${lang}: la Llegada es cercanía a una etiqueta y no asume la actividad`, () => {
    const nota = d.how.step3.note;
    assert.ok(/cerca|near/.test(nota));
    assert.ok(/ninguna actividad|any activity/.test(nota));
    assert.ok(!/le[ií]ste|you read/i.test(nota));
  });

  test(`${lang}: las cinco afirmaciones de "lo que FUGA no es" existen`, () => {
    for (const k of ['noBlock', 'noStreaks', 'noInternet', 'noAccount']) assert.ok(d.isNot[k]);
  });
}

test('cada afirmación de la sección lleva identificador de la Tabla_Fuentes', () => {
  for (const key of [
    'whatIs.body',
    'isNot.noBlock',
    'isNot.noStreaks',
    'isNot.noInternet',
    'isNot.noAccount',
    'how.step2.note',
  ]) {
    const ids = fuentes.afirmaciones[key];
    assert.ok(Array.isArray(ids) && ids.length > 0, `sin id para ${key}`);
    for (const id of ids) assert.ok(fuentes.ids[id], id);
  }
  // La Invitación sin sonido ni vibración se respalda en docs/delivery-state.md (R9.5).
  assert.equal(fuentes.ids.S07.origen, 'docs/delivery-state.md');
});

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];
  const id = d.anchors.what;
  const seccion = new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';

  test(`${file}: sección con id "${id}", aria-labelledby y un único <h2>`, () => {
    assert.ok(seccion.length > 0);
    assert.ok(seccion.includes(`aria-labelledby="${id}-titulo"`));
    assert.equal((seccion.match(/<h2\b/g) ?? []).length, 1);
    assert.ok(seccion.includes(`id="${id}-titulo"`));
    assert.ok(seccion.includes(`>${d.whatIs.title}</h2>`));
  });

  test(`${file}: el cuerpo aprobado y la cita en Fraunces (clase voz), sin <blockquote>`, () => {
    assert.ok(seccion.includes(d.whatIs.body));
    assert.match(seccion, /<p\b[^>]*class="[^"]*\bvoz\b[^"]*"[^>]*>[^<]*<\/p>/);
    assert.ok(seccion.includes(`>${d.whatIs.quote}</p>`));
    assert.ok(!/<blockquote|<q\b|<cite/.test(seccion));
  });

  test(`${file}: "lo que FUGA no es" como lista simple de cuatro afirmaciones`, () => {
    for (const k of ['noBlock', 'noStreaks', 'noInternet', 'noAccount']) assert.ok(seccion.includes(d.isNot[k]), k);
    assert.equal((seccion.match(/<li\b/g) ?? []).length, 4);
    assert.ok(!/<svg\b|<img\b/.test(seccion), 'sin iconos');
  });
}
