// Declaración mínima de `node:crypto` para el cálculo del hash de la CSP en Base.astro.
// Evita añadir @types/node (las dependencias siguen siendo solo astro, @astrojs/check y typescript).
declare module 'node:crypto' {
  export function createHash(algorithm: 'sha256'): {
    update(data: string, inputEncoding: 'utf8'): { digest(encoding: 'base64' | 'hex'): string };
  };
}
