import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { ctaView, verifyCommands } from '../src/lib/cta.ts';
import { isHttpsUrl } from '../src/lib/release.ts';

const dist = (p) => fileURLToPath(new URL(`../dist/${p}`, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(fileURLToPath(new URL(rel, import.meta.url)), 'utf8'));

const VACIO = {
  version: '',
  fecha: '',
  apkUrl: '',
  releaseUrl: '',
  repoUrl: '',
  tamanoMB: null,
  sha256: '',
  minAndroid: '10 (API 29)',
  demoUrl: '',
  devpostUrl: '',
};
const SHA = 'a'.repeat(64);
const COMPLETO = {
  ...VACIO,
  version: '2.3.4',
  apkUrl: 'https://example.org/dl/fuga.apk',
  releaseUrl: 'https://example.org/releases/2.3.4',
  tamanoMB: 12.5,
  sha256: SHA,
  demoUrl: 'https://example.org/demo',
  devpostUrl: 'https://example.org/devpost',
};

// --- Modelo de vista con fixtures ---
test('configuración vacía: "Próximamente", sin destino y sin detalles', () => {
  const v = ctaView(VACIO);
  assert.equal(v.state, 'proximamente');
  assert.equal(v.href, null);
  assert.equal(v.version, undefined);
  assert.equal(v.sizeMB, undefined);
  assert.equal(v.sha256, undefined);
  assert.equal(v.demoUrl, undefined);
  assert.equal(v.devpostUrl, undefined);
});

test('ambas URLs válidas: habilitado y el destino es releaseUrl, nunca apkUrl', () => {
  const v = ctaView(COMPLETO);
  assert.equal(v.state, 'habilitado');
  assert.equal(v.href, COMPLETO.releaseUrl);
  assert.notEqual(v.href, COMPLETO.apkUrl);
  assert.equal(v.rel, 'noopener noreferrer');
});

test('una URL inválida mantiene "Próximamente"', () => {
  assert.equal(ctaView({ ...COMPLETO, apkUrl: 'http://example.org/a.apk' }).state, 'proximamente');
  assert.equal(ctaView({ ...COMPLETO, releaseUrl: 'https://' }).state, 'proximamente');
  assert.equal(ctaView({ ...COMPLETO, releaseUrl: '' }).state, 'proximamente');
});

test('versión, tamaño y huella se muestran solo si son válidos; cada dato ausente se omite', () => {
  const v = ctaView(COMPLETO);
  assert.equal(v.version, '2.3.4');
  assert.equal(v.sizeMB, 12.5);
  assert.equal(v.sha256, SHA);
  const sinSha = ctaView({ ...COMPLETO, sha256: 'xyz' });
  assert.equal(sinSha.sha256, undefined);
  assert.equal(sinSha.commands, undefined, 'sin huella no hay comandos');
  assert.equal(sinSha.version, '2.3.4');
  const sinTam = ctaView({ ...COMPLETO, tamanoMB: -1 });
  assert.equal(sinTam.sizeMB, undefined);
  assert.equal(sinTam.sha256, SHA);
});

test('comandos de verificación Get-FileHash y sha256sum, con la huella en cualquier caso', () => {
  const v = ctaView({ ...COMPLETO, sha256: SHA.toUpperCase() });
  assert.ok(v.commands.windows.startsWith('Get-FileHash'));
  assert.ok(v.commands.unix.startsWith('sha256sum'));
  assert.deepEqual(verifyCommands('1.0.0'), {
    windows: 'Get-FileHash .\\fuga-1.0.0.apk -Algorithm SHA256',
    unix: 'sha256sum fuga-1.0.0.apk',
  });
});

test('enlaces a demo y Devpost solo con https válido; sin ellos se omiten', () => {
  const v = ctaView(COMPLETO);
  assert.equal(v.demoUrl, COMPLETO.demoUrl);
  assert.equal(v.devpostUrl, COMPLETO.devpostUrl);
  const w = ctaView({ ...COMPLETO, demoUrl: 'http://x.example', devpostUrl: '' });
  assert.equal(w.demoUrl, undefined);
  assert.equal(w.devpostUrl, undefined);
});

test('los detalles solo se ofrecen con el CTA habilitado', () => {
  const v = ctaView({ ...VACIO, version: '1.0.0', tamanoMB: 3, sha256: SHA, demoUrl: 'https://example.org/demo' });
  assert.equal(v.state, 'proximamente');
  assert.equal(v.version, undefined);
  assert.equal(v.commands, undefined);
  assert.equal(v.demoUrl, 'https://example.org/demo', 'la demo no depende del CTA (R12.10)');
});

test('demoUrl válida con Release vacía: el video se expone y el CTA sigue en "Próximamente"', () => {
  // Caso real de la tarea 20.1: solo demoUrl de YouTube; el resto de release.json vacío.
  const v = ctaView({ ...VACIO, demoUrl: 'https://youtu.be/jxIrA9hohls' });
  assert.equal(v.state, 'proximamente', 'sin apkUrl/releaseUrl el CTA no se habilita');
  assert.equal(v.href, null);
  assert.equal(v.demoUrl, 'https://youtu.be/jxIrA9hohls');
  assert.equal(v.devpostUrl, undefined);
});

test('demoUrl vacía: no se expone ningún enlace de video', () => {
  const v = ctaView(VACIO);
  assert.equal(v.demoUrl, undefined);
});

test('release.json real ya enlaza el video de la demo (youtu.be https válida)', () => {
  const real = json('../src/data/release.json');
  assert.equal(real.demoUrl, 'https://youtu.be/jxIrA9hohls');
  assert.equal(isHttpsUrl(real.demoUrl), true, 'youtu.be pasa isHttpsUrl');
  assert.equal(ctaView(real).demoUrl, real.demoUrl);
});

// --- HTML construido con la configuración real (vacía) ---
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = readFileSync(dist(file), 'utf8');
  const d = dicts[lang].cta;
  const dl = dicts[lang].download;

  test(`${file}: "${d.soon}" es un <span> no interactivo, sin href, role ni tabindex`, () => {
    const spans = [...html.matchAll(/<span\b[^>]*class="btn btn--tonal btn--inactivo[^"]*"[^>]*>[^<]*<\/span>/g)].map((m) => m[0]);
    assert.ok(spans.length >= 1);
    for (const s of spans) {
      assert.ok(s.includes(`>${d.soon}</span>`), s);
      assert.ok(!/href=|role=|tabindex=|aria-disabled/.test(s), s);
    }
  });

  test(`${file}: la línea que explica que no hay APK está aparte del control y a opacidad completa`, () => {
    const notas = html.match(new RegExp(d.soonNote.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'g')) ?? [];
    assert.ok(notas.length >= 1);
    assert.ok(!/class="btn[^"]*"[^>]*>[^<]*sin APK/.test(html));
    // El control con opacidad reducida no contiene la nota.
    for (const m of html.matchAll(/<span\b[^>]*btn--inactivo[^>]*>([^<]*)<\/span>/g)) assert.ok(!m[1].includes(d.soonNote));
  });

  test(`${file}: no hay enlace de descarga, ni insignias de tienda ni logotipo de Android`, () => {
    assert.ok(!html.includes(`>${d.download}<`));
    assert.ok(!/Google Play|play\.google|robot de Android|android-logo/i.test(html));
    assert.ok(!/\.apk/.test(html), 'sin rutas a APK');
  });

  // Enlace al video de la demo (tarea 20.1): el video YA existe aunque la Release siga vacía
  // (CTA en "Próximamente"). Debe aparecer en la sección "Descargar" como <a href> saliente.
  test(`${file}: el enlace al video "${dl.demo}" aparece con href a youtu.be y rel noopener, aun sin Release`, () => {
    // Con la Release vacía el CTA sigue en "Próximamente": el video no depende de eso (R12.10).
    const spans = [...html.matchAll(/<span\b[^>]*btn--inactivo[^>]*>([^<]*)<\/span>/g)].map((m) => m[1]);
    assert.ok(spans.includes(d.soon), 'el CTA sigue en "Próximamente"');

    const anchors = [...html.matchAll(/<a\b[^>]*>[\s\S]*?<\/a>/g)].map((m) => m[0]);
    const demoAnchor = anchors.find((a) => new RegExp(`>\\s*${dl.demo.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\s*<`).test(a));
    assert.ok(demoAnchor, `falta el <a> del video (${dl.demo})`);
    assert.match(demoAnchor, /href="https:\/\/youtu\.be\/jxIrA9hohls"/);
    assert.match(demoAnchor, /rel="noopener noreferrer"/);
  });

  test(`${file}: el video de la demo es un enlace saliente, no un reproductor incrustado`, () => {
    assert.ok(!/<iframe\b/i.test(html), 'sin <iframe>');
    assert.ok(!/<video\b/i.test(html), 'sin reproductor <video>');
    assert.ok(!/youtube\.com\/embed/i.test(html), 'sin reproductor de YouTube incrustado');
    // youtu.be solo aparece como destino de <a href>, nunca como src de un recurso cargado.
    for (const m of html.matchAll(/\b(?:src|data|poster)="([^"]*youtu[^"]*)"/gi)) {
      assert.fail(`youtu.be no debe cargarse como recurso: ${m[0]}`);
    }
  });
}

test('el CSS del control inactivo aplica opacidad 38 % solo al control', () => {
  const dir = dist('_astro');
  const css = readFileSync(`${dir}/${readFileSync(dist('index.html'), 'utf8').match(/_astro\/([^"]+\.css)/)[1]}`, 'utf8');
  assert.match(css, /\.btn--inactivo[^{]*\{[^}]*opacity:\.38/);
  assert.ok(!/\.cta__nota[^{]*\{[^}]*opacity/.test(css));
});
