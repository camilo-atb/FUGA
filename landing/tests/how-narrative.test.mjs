import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { distCss, ruleBodies } from './helpers/dist-css.mjs';

// D-L9 / tarea 17.2: estructura de la narrativa de "Cómo funciona" sobre dist/.
const here = (p) => fileURLToPath(new URL(p, import.meta.url));
const json = (rel) => JSON.parse(readFileSync(here(rel), 'utf8'));
const dicts = { es: json('../src/i18n/es.json'), en: json('../src/i18n/en.json') };
const decode = (s) => s.replace(/&#39;|&#x27;/g, "'").replace(/&quot;/g, '"').replace(/&amp;/g, '&');

for (const [file, lang] of [
  ['index.html', 'es'],
  ['en/index.html', 'en'],
]) {
  const html = decode(readFileSync(here(`../dist/${file}`), 'utf8'));
  const d = dicts[lang];
  const id = d.anchors.how;
  const seccion = new RegExp(`<section\\b[^>]*id="${id}"[\\s\\S]*?</section>`).exec(html)?.[0] ?? '';
  const ol = /<ol\b[^>]*class="pasos"[\s\S]*?<\/ol>/.exec(seccion)?.[0] ?? '';
  const pasos = [...ol.matchAll(/<li\b[^>]*class="paso"[^>]*>[\s\S]*?<\/li>/g)].map((m) => m[0]);
  const fijo = /<div\b[^>]*class="telefono-fijo"[\s\S]*$/.exec(seccion)?.[0] ?? '';
  const capas = [...fijo.matchAll(/<div\b[^>]*class="telefono-fijo__capa"[^>]*>/g)].map((m) => m[0]);
  const ranuraN = (s, n) => (s.match(new RegExp(`data-slot="paso-${n}"`, 'g')) ?? []).length;

  test(`${file}: la sección es .narrativa, sin data-viva en el HTML compilado`, () => {
    assert.match(seccion, /<section\b[^>]*class="seccion narrativa"/);
    assert.ok(!/data-viva/.test(html), 'data-viva lo escribe solo el script');
  });

  test(`${file}: ol.pasos con cuatro li.paso (data-paso 1 a 4), paso 1 activo por defecto`, () => {
    assert.equal(pasos.length, 4);
    pasos.forEach((p, i) => {
      const abre = /^<li\b[^>]*>/.exec(p)[0];
      assert.ok(abre.includes(`data-paso="${i + 1}"`), `data-paso ${i + 1}`);
      if (i === 0) {
        assert.ok(abre.includes('data-activo="true"') && abre.includes('aria-current="step"'));
      } else {
        assert.ok(!abre.includes('data-activo') && !abre.includes('aria-current'), `paso ${i + 1} inactivo`);
      }
    });
  });

  test(`${file}: cada paso con h3, frase ≤160, nodo aria-hidden, "Paso N de 4" y captura en línea`, () => {
    pasos.forEach((p, i) => {
      const n = i + 1;
      assert.equal((p.match(/<h3\b/g) ?? []).length, 1, `h3 del paso ${n}`);
      assert.match(p, /<span\b[^>]*class="paso__nodo"[^>]*aria-hidden="true"/);
      const frase = new RegExp('<p\\b[^>]*class="paso__frase"[^>]*>([\\s\\S]*?)</p>').exec(p)?.[1] ?? '';
      assert.equal(frase, d.how[`step${n}`].text);
      assert.ok(Array.from(frase).length <= 160);
      const etiqueta = d.how.stepOf.replace('{n}', String(n)).replace('{total}', '4');
      assert.match(p, new RegExp(`<span\\b[^>]*class="sr-only"[^>]*>${etiqueta}</span>`));
      assert.match(p, /class="paso__captura"/);
      assert.equal(ranuraN(p, n), 1, `ranura paso-${n} en línea`);
    });
    assert.equal(d.how.stepOf.replace('{n}', '1').replace('{total}', '4'), lang === 'es' ? 'Paso 1 de 4' : 'Step 1 of 4');
  });

  test(`${file}: un único .telefono-fijo con cuatro capas y cada ranura paso-N exactamente dos veces`, () => {
    assert.equal((seccion.match(/class="telefono-fijo"/g) ?? []).length, 1);
    assert.equal(capas.length, 4);
    capas.forEach((c, i) => {
      assert.ok(c.includes(`data-paso="${i + 1}"`));
      assert.equal(c.includes('data-activo="true"'), i === 0, `capa ${i + 1}`);
    });
    for (let n = 1; n <= 4; n++) {
      assert.equal(ranuraN(seccion, n), 2, `paso-${n} en total`);
      const capa = new RegExp(`class="telefono-fijo__capa"[^>]*data-paso="${n}"[\\s\\S]*?data-slot="paso-${n}"`);
      assert.match(fijo, capa, `paso-${n} dentro de su capa`);
    }
    assert.ok(!/class="telefono-fijo"[^>]*aria-hidden/.test(seccion), 'sin aria-hidden en el teléfono fijo');
  });

  test(`${file}: aclaración NFC una vez bajo el paso 3 y texto neutral del paso 4 sin cambios`, () => {
    assert.ok(pasos[2].includes(d.how.nfcHint));
    assert.equal(seccion.split(d.how.nfcHint).length - 1, 1);
    assert.ok(pasos[3].includes(d.how.step4.text));
    assert.ok(!/le[ií]ste|lo lograste|completaste|you read|you completed/i.test(pasos[3]));
  });

  test(`${file}: ranuras pendientes con la superficie tonal; marco genérico y tipo foto sin bisel`, () => {
    const texto = d.slot.pending;
    // tarea 19.1: los cuatro pasos tienen captura, ya no queda marcador pendiente en la narrativa.
    assert.equal(seccion.split(`>${texto}</p>`).length - 1, 0);
    // paso-1 tiene día y noche (2 imgs); paso-2, 3 y 4 una sola (1 img); cada paso aparece dos
    // veces (en línea y en la capa): (2 + 1 + 1 + 1) × 2 = 10 imágenes.
    assert.equal((seccion.match(/<img\b/g) ?? []).length, 10);
    assert.equal((seccion.match(/class="telefono telefono--inline telefono--foto"|class="telefono telefono--inline"/g) ?? []).length, 4);
    assert.equal((seccion.match(/class="telefono telefono--fijo telefono--foto"|class="telefono telefono--fijo"/g) ?? []).length, 4);
    assert.equal((seccion.match(/telefono--foto/g) ?? []).length, 2, 'solo el paso 3 es foto (en línea y en la capa)');
    assert.ok(!/notch|muesca|camera|c[aá]mara|iphone|pixel|samsung|galaxy/i.test(seccion));
    // Toda <img> lleva los atributos antiCLS y carga diferida (K4).
    for (const img of seccion.match(/<img\b[^>]*>/g) ?? []) {
      for (const attr of ['width', 'height', 'alt']) assert.ok(new RegExp(`\\s${attr}=`).test(img), `${attr} en ${img}`);
      assert.ok(/loading="lazy"/.test(img), `loading lazy en ${img}`);
      assert.ok(/decoding="async"/.test(img), `decoding async en ${img}`);
    }
  });
}

test('HTML compilado sin atributos style= ni dashed', () => {
  for (const f of ['index.html', 'en/index.html']) {
    const h = readFileSync(here(`../dist/${f}`), 'utf8');
    assert.ok(!/\sstyle\s*=/.test(h), `${f}: style=`);
    assert.ok(!/dashed/.test(h), `${f}: dashed`);
  }
});

test('CSS compilado: sticky solo dentro de @media (min-width: 960px) y en .telefono-fijo', () => {
  const css = distCss();
  assert.ok(!/dashed/.test(css));
  const i = css.indexOf('position:sticky');
  assert.ok(i > 0, 'position:sticky existe');
  assert.equal((css.match(/position:\s*sticky/g) ?? []).length, 1);
  // Recorre hacia atrás hasta la apertura del bloque @media que lo contiene.
  let depth = 0;
  let start = -1;
  for (let k = i; k >= 0; k--) {
    if (css[k] === '}') depth++;
    if (css[k] === '{') {
      if (depth === 0) {
        // `{` de la regla; el siguiente `{` hacia atrás sin cerrar es el de @media.
        for (let j = k - 1, dd = 0; j >= 0; j--) {
          if (css[j] === '}') dd++;
          if (css[j] === '{') {
            if (dd === 0) {
              start = j;
              break;
            }
            dd--;
          }
        }
        break;
      }
      depth--;
    }
  }
  assert.ok(start > 0, 'la regla con sticky está dentro de un bloque anidado');
  const cabecera = css.slice(Math.max(0, css.lastIndexOf('}', start) + 1), start);
  // El minificador de Astro reescribe (min-width: 960px) como (width>=960px).
  assert.match(cabecera, /@media\s*\((min-width:\s*960px|width\s*>=\s*960px)\)/);
  const regla = ruleBodies(css, '.telefono-fijo').find((b) => b.includes('sticky')) ?? '';
  assert.ok(regla.includes('sticky'), 'sticky en un selector .telefono-fijo');
});

test('CSS compilado: sin overflow de desplazamiento ni scroll-snap en la narrativa', () => {
  const css = distCss();
  assert.ok(!/scroll-snap/.test(css));
  for (const sel of ['.narrativa', '.pasos', '.paso', '.telefono-fijo', '.narrativa__cuerpo', '.contenedor']) {
    for (const cuerpo of ruleBodies(css, sel)) {
      assert.ok(!/overflow(-y)?:\s*(hidden|auto|scroll)/.test(cuerpo), `${sel}: ${cuerpo}`);
    }
  }
});

test('CSS compilado: capas con fundido de 300 ms y sin @keyframes ni animation', () => {
  const css = distCss();
  assert.ok(!/@keyframes|animation:/.test(css.replace(/animation-(duration|delay):\s*0ms\s*!important/g, '')));
  const capa = ruleBodies(css, '.telefono-fijo__capa').join(';');
  assert.match(capa, /transition:[^;]*opacity (300ms|\.3s)/);
});

test('CSS compilado: el cambio de pantalla añade un leve desplazamiento vertical (transform 300 ms)', () => {
  const css = distCss();
  // La capa inactiva parte desplazada (translateY) y la activa vuelve a translateY(0); transform a 300 ms.
  const capa = ruleBodies(css, '.telefono-fijo__capa').join(' ;; ');
  assert.match(capa, /transform:\s*translateY\(10px\)/);
  assert.match(capa, /transition:[^;]*transform (300ms|\.3s)/);
  const activa = ruleBodies(css, '.telefono-fijo__capa[data-activo=true]').concat(ruleBodies(css, ".telefono-fijo__capa[data-activo='true']")).join(' ;; ');
  assert.match(activa, /transform:\s*translateY\(0\)/);
});

test('CSS compilado: la entrada de los pasos solo actúa bajo .narrativa[data-reveal] (gating de reduced-motion y no-JS)', () => {
  const css = distCss();
  // El estado oculto inicial del paso está detrás de [data-reveal]: sin el atributo (sin JS o con
  // movimiento reducido, cuando el script no lo escribe) los pasos quedan visibles.
  const oculto = ruleBodies(css, '.narrativa[data-reveal] .paso').join(' ;; ');
  assert.match(oculto, /opacity:\s*0/);
  assert.match(oculto, /translateY\(10px\)/);
  const visto = ruleBodies(css, '.narrativa[data-reveal] .paso[data-visto]').join(' ;; ');
  assert.match(visto, /opacity:\s*1/);
  assert.match(visto, /translateY\(0\)/);
  // El estado oculto de los pasos SIEMPRE lleva el prefijo [data-reveal]: no hay ninguna regla
  // `.paso{opacity:0}` sin gating (evita que, sin JS o con movimiento reducido, los pasos no se vean).
  const ocultoSinGating = [...css.matchAll(/(^|[,}])([^{},]*\.paso)\{([^}]*)\}/g)].filter((m) => /opacity:\s*0\b/.test(m[3]) && !/data-reveal/.test(m[2]));
  assert.equal(ocultoSinGating.length, 0, `hay un .paso oculto sin [data-reveal]: ${ocultoSinGating.map((m) => m[2]).join(', ')}`);
});

test('componente: la entrada de pasos usa IntersectionObserver una vez y respeta reduced-motion', () => {
  const src = readFileSync(here('../src/components/HowItWorks.astro'), 'utf8');
  assert.match(src, /prefers-reduced-motion/);
  assert.match(src, /data-reveal/);
  assert.match(src, /data-visto/);
  assert.match(src, /unobserve/); // "una sola vez"
  assert.ok(!/setAttribute\(\s*['"`]style['"`]/.test(src), 'nunca setAttribute("style")');
});

test('línea de recorrido de 2 px en --contorno y nodos de 14 px', () => {
  const css = distCss();
  const linea = ruleBodies(css, '.paso:before').join(';');
  assert.match(linea, /width:\s*2px/);
  assert.match(linea, /background-color:\s*var\(--contorno\)/);
  assert.match(css, /--nodo:\s*14px/);
});
