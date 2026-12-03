// Comprobación de desbordamiento horizontal (tarea 16.1, R19.13 y R19.14).
//
// Uso (con `npm run preview` corriendo en otra terminal):
//   node scripts/check-widths.mjs [URL_BASE]      (por defecto http://localhost:4321)
//   node scripts/check-widths.mjs --self-test     (prueba el propio script con una página que desborda)
//
// Para 320, 360, 768 y 1280 px, Temas dia y noche y las rutas / y /en/, comprueba que
// document.documentElement.scrollWidth <= clientWidth. También informa, como datos y sin
// juzgarlos, si el h1, la línea "Para Android" y el CTA caben en el primer viewport
// (360x800 y 1280x720). Usa Edge o Chrome ya instalados, el protocolo de depuración y el
// WebSocket global de Node. Sin dependencias. No forma parte de `npm run check`.

import { spawn, spawnSync } from 'node:child_process';
import { existsSync, mkdtempSync } from 'node:fs';
import { rm } from 'node:fs/promises';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const ANCHOS = [320, 360, 768, 1280];
const TEMAS = ['dia', 'noche'];
const RUTAS = ['/', '/en/'];
const PRIMER_VIEWPORT = [
  { ancho: 360, alto: 800 },
  { ancho: 1280, alto: 720 },
];
const NAVEGADORES = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
  'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
];

const esperar = (ms) => new Promise((r) => setTimeout(r, ms));

export function buscarNavegador() {
  return NAVEGADORES.find((p) => existsSync(p)) ?? null;
}

class Cdp {
  constructor(ws) {
    this.ws = ws;
    this.id = 0;
    this.pendientes = new Map();
    this.escuchas = [];
    ws.addEventListener('message', (ev) => {
      const msg = JSON.parse(ev.data);
      if (msg.id !== undefined) {
        const p = this.pendientes.get(msg.id);
        if (!p) return;
        this.pendientes.delete(msg.id);
        if (msg.error) p.reject(new Error(`${msg.error.message} (${msg.error.code})`));
        else p.resolve(msg.result);
      } else {
        for (const l of [...this.escuchas]) l(msg);
      }
    });
  }
  static conectar(url) {
    return new Promise((resolve, reject) => {
      const ws = new WebSocket(url);
      const t = setTimeout(() => reject(new Error('Tiempo agotado al conectar con el protocolo de depuración')), 10000);
      ws.addEventListener('open', () => {
        clearTimeout(t);
        resolve(new Cdp(ws));
      });
      ws.addEventListener('error', () => {
        clearTimeout(t);
        reject(new Error('Falló la conexión WebSocket con el protocolo de depuración'));
      });
    });
  }
  enviar(method, params = {}) {
    const id = ++this.id;
    return new Promise((resolve, reject) => {
      this.pendientes.set(id, { resolve, reject });
      this.ws.send(JSON.stringify({ id, method, params }));
    });
  }
  esperarEvento(method, ms = 15000) {
    return new Promise((resolve, reject) => {
      const t = setTimeout(() => {
        this.escuchas = this.escuchas.filter((l) => l !== escucha);
        reject(new Error(`Tiempo agotado esperando ${method}`));
      }, ms);
      const escucha = (msg) => {
        if (msg.method === method) {
          clearTimeout(t);
          this.escuchas = this.escuchas.filter((l) => l !== escucha);
          resolve(msg.params);
        }
      };
      this.escuchas.push(escucha);
    });
  }
  async evaluar(expresion) {
    const r = await this.enviar('Runtime.evaluate', {
      expression: expresion,
      returnByValue: true,
      awaitPromise: true,
    });
    if (r.exceptionDetails) throw new Error(`Error al evaluar: ${r.exceptionDetails.text}`);
    return r.result.value;
  }
  cerrar() {
    try {
      this.ws.close();
    } catch {
      /* nada */
    }
  }
}

async function lanzarNavegador(exe) {
  const dir = mkdtempSync(join(tmpdir(), 'fuga-widths-'));
  const puerto = 9300 + Math.floor(Math.random() * 500);
  const proc = spawn(
    exe,
    [
      '--headless=new',
      `--remote-debugging-port=${puerto}`,
      '--remote-debugging-address=127.0.0.1',
      `--user-data-dir=${dir}`,
      '--no-first-run',
      '--no-default-browser-check',
      '--disable-extensions',
      '--disable-gpu',
      'about:blank',
    ],
    { stdio: 'ignore', windowsHide: true },
  );
  let salio = false;
  proc.on('exit', () => {
    salio = true;
  });
  const limpiar = async () => {
    if (!salio) spawnSync('taskkill', ['/PID', String(proc.pid), '/T', '/F'], { stdio: 'ignore' });
    for (let i = 0; i < 10; i++) {
      try {
        await rm(dir, { recursive: true, force: true });
        break;
      } catch {
        await esperar(300);
      }
    }
  };
  // Espera a que el puerto responda.
  let listo = false;
  for (let i = 0; i < 50 && !listo; i++) {
    try {
      const r = await fetch(`http://127.0.0.1:${puerto}/json/version`);
      listo = r.ok;
    } catch {
      await esperar(200);
    }
  }
  if (!listo) {
    await limpiar();
    throw new Error(`El navegador no abrió el puerto de depuración ${puerto}`);
  }
  return { puerto, limpiar };
}

async function abrirPagina(puerto) {
  let r = await fetch(`http://127.0.0.1:${puerto}/json/new?about:blank`, { method: 'PUT' });
  if (!r.ok) r = await fetch(`http://127.0.0.1:${puerto}/json/new?about:blank`);
  if (!r.ok) throw new Error(`No se pudo crear una pestaña (HTTP ${r.status})`);
  const t = await r.json();
  return Cdp.conectar(t.webSocketDebuggerUrl);
}

const MEDIDA = `(async () => {
  try { await document.fonts.ready; } catch (e) {}
  const r = document.documentElement;
  const caja = (sel) => {
    const el = document.querySelector(sel);
    if (!el) return null;
    const b = el.getBoundingClientRect();
    return { top: b.top, bottom: b.bottom, left: b.left, right: b.right };
  };
  return {
    scrollWidth: r.scrollWidth,
    clientWidth: r.clientWidth,
    tema: r.getAttribute('data-tema'),
    lang: r.getAttribute('lang'),
    h1: caja('h1'),
    requisito: caja('.hero__meta > span:first-child') ?? caja('.requisito__version'),
    cta: caja('.cta .btn'),
  };
})()`;

async function medir(cdp, base, ruta, tema, ancho, alto) {
  await cdp.enviar('Emulation.setDeviceMetricsOverride', {
    width: ancho,
    height: alto,
    deviceScaleFactor: 1,
    mobile: false,
  });
  // Fija el Tema en el origen y recarga.
  const origen = new URL(base).origin;
  let carga = cdp.esperarEvento('Page.loadEventFired');
  await cdp.enviar('Page.navigate', { url: `${origen}/404-origen-widths` });
  await carga.catch(() => {});
  await cdp.evaluar(`localStorage.setItem('fuga-tema', ${JSON.stringify(tema)}); true`);
  carga = cdp.esperarEvento('Page.loadEventFired');
  await cdp.enviar('Page.navigate', { url: new URL(ruta, base).href });
  await carga;
  return cdp.evaluar(MEDIDA);
}

function dentro(caja, alto) {
  if (!caja) return 'no existe';
  return caja.top >= 0 && caja.bottom <= alto ? 'dentro' : `fuera (bottom=${Math.round(caja.bottom)} px, alto=${alto} px)`;
}

export async function comprobar(base) {
  const exe = buscarNavegador();
  if (!exe) {
    throw Object.assign(new Error('No se encontró Edge ni Chrome en las rutas habituales'), { sinNavegador: true });
  }
  const { puerto, limpiar } = await lanzarNavegador(exe);
  let cdp;
  const filas = [];
  const viewport = [];
  try {
    cdp = await abrirPagina(puerto);
    await cdp.enviar('Page.enable');
    await cdp.enviar('Runtime.enable');
    for (const ruta of RUTAS) {
      for (const tema of TEMAS) {
        for (const ancho of ANCHOS) {
          const m = await medir(cdp, base, ruta, tema, ancho, 800);
          const ok = m.scrollWidth <= m.clientWidth && m.tema === tema;
          filas.push({ ruta, tema, ancho, scrollWidth: m.scrollWidth, clientWidth: m.clientWidth, temaAplicado: m.tema, ok });
        }
        for (const v of PRIMER_VIEWPORT) {
          const m = await medir(cdp, base, ruta, tema, v.ancho, v.alto);
          viewport.push({
            ruta,
            tema,
            tam: `${v.ancho}x${v.alto}`,
            h1: dentro(m.h1, v.alto),
            requisito: dentro(m.requisito, v.alto),
            cta: dentro(m.cta, v.alto),
          });
        }
      }
    }
  } finally {
    if (cdp) cdp.cerrar();
    await limpiar();
  }
  return { filas, viewport, navegador: exe };
}

function imprimir({ filas, viewport, navegador }) {
  console.log(`Navegador: ${navegador}`);
  console.log('\nDesbordamiento horizontal (scrollWidth <= clientWidth):');
  for (const f of filas) {
    console.log(
      `  [${f.ok ? 'PASS' : 'FAIL'}] ${f.ruta.padEnd(4)} ${f.tema.padEnd(6)} ${String(f.ancho).padStart(4)} px  scrollWidth=${f.scrollWidth} clientWidth=${f.clientWidth} tema aplicado=${f.temaAplicado}`,
    );
  }
  console.log('\nPrimer viewport (datos, sin juicio):');
  for (const v of viewport) {
    console.log(`  ${v.ruta.padEnd(4)} ${v.tema.padEnd(6)} ${v.tam}: h1 ${v.h1}; "Para Android" ${v.requisito}; CTA ${v.cta}`);
  }
  const fallos = filas.filter((f) => !f.ok).length;
  console.log(`\nResultado: ${filas.length - fallos} PASS, ${fallos} FAIL de ${filas.length} combinaciones.`);
  return fallos;
}

async function autoPrueba() {
  const html = `<!doctype html><html lang="es"><head><meta charset="utf-8"><title>fixture</title></head>
<body><h1>Fixture</h1><p class="requisito__version">x</p><div class="cta"><span class="btn">x</span></div>
<div style="width:2000px;height:10px;background:#c00"></div></body></html>`;
  const srv = createServer((req, res) => {
    if (req.url.includes('404-origen')) {
      res.writeHead(404, { 'content-type': 'text/html; charset=utf-8' });
      res.end('<!doctype html><title>x</title>');
      return;
    }
    res.writeHead(200, { 'content-type': 'text/html; charset=utf-8' });
    res.end(html);
  });
  await new Promise((r) => srv.listen(0, '127.0.0.1', r));
  const base = `http://127.0.0.1:${srv.address().port}/`;
  try {
    const res = await comprobar(base);
    // En la fixture no hay data-tema, así que todas fallan por tema; lo que importa es el desbordamiento.
    const desborda = res.filas.filter((f) => f.scrollWidth > f.clientWidth).length;
    console.log(`Autoprueba: ${desborda} de ${res.filas.length} combinaciones detectaron desbordamiento.`);
    for (const f of res.filas.slice(0, 4)) console.log(`  ${f.ancho} px: scrollWidth=${f.scrollWidth} clientWidth=${f.clientWidth}`);
    return desborda > 0 ? 0 : 1;
  } finally {
    srv.close();
  }
}

async function principal() {
  const args = process.argv.slice(2);
  try {
    if (args.includes('--self-test')) {
      const c = await autoPrueba();
      console.log(c === 0 ? 'Autoprueba APROBADA: el script detecta el desbordamiento.' : 'Autoprueba FALLIDA: el script no detectó el desbordamiento.');
      process.exit(c);
    }
    const base = args[0] ?? 'http://localhost:4321';
    const res = await comprobar(base);
    process.exit(imprimir(res) === 0 ? 0 : 1);
  } catch (e) {
    if (e.sinNavegador) {
      console.log(`NOT VERIFIED: ${e.message}. Combinaciones sin comprobar: ${RUTAS.length * TEMAS.length * ANCHOS.length}.`);
      process.exit(2);
    }
    console.error(`NOT VERIFIED: la comprobación no pudo ejecutarse: ${e.message}`);
    process.exit(2);
  }
}

import { fileURLToPath } from 'node:url';
if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  principal();
}
