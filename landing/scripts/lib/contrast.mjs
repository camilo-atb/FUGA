// Contraste WCAG 2.x (luminancia relativa) y lectura de tokens.css.

function toRgb(hex) {
  let h = String(hex).trim().replace(/^#/, '');
  if (h.length === 3) h = [...h].map((c) => c + c).join('');
  if (!/^[0-9a-fA-F]{6}$/.test(h)) throw new Error(`color no válido: ${hex}`);
  return [0, 2, 4].map((i) => parseInt(h.slice(i, i + 2), 16) / 255);
}

export function luminance(hex) {
  const [r, g, b] = toRgb(hex).map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function contrastRatio(a, b) {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

/**
 * Variables de color por tema. `dia` = reglas con `:root` solo o `data-tema="dia"`;
 * `noche` = reglas con `data-tema="noche"`. Se guardan los valores hexadecimales (en mayúsculas) y los numéricos (opacidades, como cadena).
 */
export function parseTokens(css) {
  const clean = css.replace(/\/\*[\s\S]*?\*\//g, '');
  const out = { dia: {}, noche: {} };
  for (const m of clean.matchAll(/([^{}]+)\{([^{}]*)\}/g)) {
    const selectors = m[1].split(',').map((s) => s.trim());
    const themes = new Set();
    for (const s of selectors) {
      if (/^:root\[data-tema="noche"\]$/.test(s)) themes.add('noche');
      else if (/^:root\[data-tema="dia"\]$/.test(s) || s === ':root') themes.add('dia');
    }
    if (themes.size === 0) continue;
    for (const d of m[2].matchAll(/(--[\w-]+)\s*:\s*(#[0-9a-fA-F]{3,8}|\d*\.?\d+)\s*;/g)) {
      for (const t of themes) out[t][d[1]] = d[2].toUpperCase();
    }
  }
  return out;
}

/** Mezcla g con opacidad lpha sobre g (interpolación lineal por canal sRGB); devuelve #RRGGBB. */
export function blend(fg, bg, alpha) {
  const a = toRgb(fg);
  const b = toRgb(bg);
  const hex = a.map((c, i) => Math.round((c * alpha + b[i] * (1 - alpha)) * 255).toString(16).padStart(2, '0'));
  return ('#' + hex.join('')).toUpperCase();
}