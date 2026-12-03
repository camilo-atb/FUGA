import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { diffKeys, findEmpty, entries, getPath } from '../src/lib/i18n.ts';
import { checkEntries, normalizeText } from '../src/lib/palabras.ts';

const readJson = (rel) => JSON.parse(readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8'));
const es = readJson('../src/i18n/es.json');
const en = readJson('../src/i18n/en.json');
const negations = readJson('../src/data/negations.json');
const fuentes = readJson('../src/data/fuentes.json');
const dicts = { es, en };
const cp = (s) => Array.from(s).length;

test('paridad de claves entre es.json y en.json', () => {
  assert.deepEqual(diffKeys(es, en, 'es.json', 'en.json'), []);
});

test('ninguna cadena vacía ni de solo espacios', () => {
  assert.deepEqual(findEmpty(es), []);
  assert.deepEqual(findEmpty(en), []);
});

test('los marcadores {…} coinciden entre idiomas', () => {
  for (const [path, text] of entries(es)) {
    const a = (text.match(/\{[a-zA-Z]+\}/g) ?? []).sort().join();
    const b = (getPath(en, path)?.match(/\{[a-zA-Z]+\}/g) ?? []).sort().join();
    assert.equal(a, b, path);
  }
});

test('sin "!" ni "¡", sin emoji ni flechas en el texto visible', () => {
  const emoji = /[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}\u{200D}]/u;
  for (const [name, d] of Object.entries(dicts)) {
    for (const [path, text] of entries(d)) {
      assert.ok(!/[!¡]/.test(text), `${name}:${path} contiene ! o ¡`);
      assert.ok(!emoji.test(text), `${name}:${path} contiene emoji`);
      assert.ok(!/→|->/.test(text), `${name}:${path} contiene una flecha`);
    }
  }
});

test('títulos aprobados (D-L7) y longitudes de título y descripción', () => {
  assert.equal(es.meta.title, 'FUGA: app para Android que te ayuda a volver a lo importante');
  assert.equal(en.meta.title, 'FUGA: an Android app to help you come back to what matters');
  for (const d of [es, en]) {
    assert.ok(cp(d.meta.title) >= 1 && cp(d.meta.title) <= 60, d.meta.title);
    assert.ok(cp(d.meta.description) >= 1 && cp(d.meta.description) <= 155, d.meta.description);
  }
  assert.notEqual(es.meta.description, en.meta.description);
});

test('héroe (D-L8): subtítulo de una oración ≤140, línea del CTA ≤60, etiqueta de la frase y nombre accesible del idioma', () => {
  for (const d of [es, en]) {
    assert.ok(cp(d.hero.subtitle) <= 140, d.hero.subtitle);
    assert.equal(d.hero.subtitle.split(/[.!?]+/).filter((s) => s.trim()).length, 1);
    assert.ok(cp(d.cta.soonNote) <= 60, d.cta.soonNote);
    assert.ok(cp(d.hero.phraseLabel) > 0);
  }
  assert.equal(es.hero.phraseLabel, 'Una intención, con tus palabras');
  assert.equal(en.hero.phraseLabel, 'An intention, in your own words');
  assert.equal(es.lang.switchLabel, 'Read in English');
  assert.equal(en.lang.switchLabel, 'Leer en español');
});

test('H1 y requisito de Android del héroe', () => {
  assert.equal(es.hero.h1, 'Vuelve a lo que querías hacer.');
  assert.equal(es.hero.requirement.replace('{version}', '10'), 'Para Android 10 o superior');
  assert.equal(es.footer.privacyNote, 'Esta página no usa cookies ni analíticas. Solo guarda tu preferencia de tema en este navegador.');
});

test('"Qué es FUGA": texto literal aprobado (D-L4), ≤4 frases y sin cifras', () => {
  assert.equal(
    es.whatIs.body,
    'A veces abres una app por un momento y terminas lejos de lo que querías hacer. FUGA no te regaña ni te bloquea: te recuerda, con tus propias palabras, a qué querías volver.',
  );
  for (const d of [es, en]) {
    // Frases del cuerpo por signos de cierre, más la cita (una sola frase).
    const n = d.whatIs.body.split(/[.!?]+/).filter((s) => s.trim()).length + 1;
    assert.ok(n <= 4, `${n} frases`);
    assert.ok(!/\d/.test(d.whatIs.body + d.whatIs.quote), 'contiene dígitos');
  }
});

test('la cita es una de las frases de ejemplo del héroe', () => {
  for (const d of [es, en]) {
    const frases = [...Object.values(d.hero.phrasesDay), ...Object.values(d.hero.phrasesNight)];
    assert.ok(frases.includes(d.whatIs.quote), d.whatIs.quote);
  }
});

test('cinco frases de día y cinco de noche por idioma', () => {
  for (const d of [es, en]) {
    assert.equal(Object.keys(d.hero.phrasesDay).length, 5);
    assert.equal(Object.keys(d.hero.phrasesNight).length, 5);
  }
});

test('pasos de ≤160 caracteres y motivos de permiso de ≤25 palabras', () => {
  for (const d of [es, en]) {
    for (const k of ['step1', 'step2', 'step3', 'step4']) assert.ok(cp(d.how[k].text) <= 160, `${k}: ${cp(d.how[k].text)}`);
    for (const k of ['usageStats', 'notifications', 'nfc', 'foregroundService', 'specialUse']) {
      const words = d.privacy.permissions[k].reason.trim().split(/\s+/).length;
      assert.ok(words <= 25, `${k}: ${words} palabras`);
    }
  }
});

test('el verificador de permisos no remite a Ajustes → Apps (R11.8)', () => {
  for (const d of [es, en]) {
    const texto = JSON.stringify(d.privacy);
    assert.ok(!/Ajustes|Settings/.test(texto), 'menciona la ruta de Ajustes');
  }
});

test('vocabulario: nunca Visita/Visit ni Session como nombre del Rato; FUGA siempre en mayúsculas', () => {
  for (const [name, d] of Object.entries(dicts)) {
    for (const [path, text] of entries(d)) {
      assert.ok(!/\bvisitas?\b|\bvisits?\b/i.test(text), `${name}:${path} usa Visita/Visit`);
      assert.ok(!/\bsessions?\b|\bsesi[oó]n(es)?\b/i.test(text), `${name}:${path} usa Session/Sesión`);
      // Se admite "fuga" solo dentro de identificadores técnicos (com.fuga.app).
      assert.ok(!/(?<![.\w])[Ff]uga(?![.\w])/.test(text), `${name}:${path} escribe Fuga/fuga`);
      assert.ok(!/le[ií]ste|entrenaste|lo lograste|completaste|you read/i.test(text), `${name}:${path} asume la actividad`);
    }
  }
});

test('Palabras_Prohibidas: solo dentro de frases de la Lista_Negaciones', () => {
  for (const lang of ['es', 'en']) {
    const fallos = checkEntries(entries(dicts[lang]), lang, negations, `${lang}.json`);
    assert.deepEqual(fallos, []);
  }
});

test('cada entrada de la Lista_Negaciones aparece de verdad en su clave e idioma', () => {
  for (const n of negations) {
    const text = getPath(dicts[n.lang], n.key);
    assert.ok(text !== undefined, `clave inexistente ${n.lang}:${n.key}`);
    assert.ok(normalizeText(text).includes(normalizeText(n.phrase)), `${n.lang}:${n.key} no contiene "${n.phrase}"`);
  }
});

test('fuentes.json: las claves existen y los identificadores están definidos', () => {
  for (const [key, ids] of Object.entries(fuentes.afirmaciones)) {
    assert.ok(getPath(es, key) !== undefined, `clave ${key} no existe en es.json`);
    assert.ok(getPath(en, key) !== undefined, `clave ${key} no existe en en.json`);
    for (const id of ids) assert.ok(fuentes.ids[id], `id ${id} sin definición (${key})`);
  }
  for (const [id, f] of Object.entries(fuentes.ids)) {
    assert.ok(f.origen && f.ubicacion, id);
    assert.ok(Object.values(fuentes.afirmaciones).some((ids) => ids.includes(id)), `id ${id} no se usa`);
  }
});
