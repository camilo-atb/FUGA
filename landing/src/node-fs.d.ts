// Declaraciones mínimas de `node:fs`, `node:path` y `process.cwd()` para que Footer.astro compruebe,
// al construir, si existe el archivo LICENSE de la raíz del repositorio (Requisito 13.3).
// Evita añadir @types/node (las dependencias siguen siendo solo astro, @astrojs/check y typescript).
declare module 'node:fs' {
  export function existsSync(path: string): boolean;
}
declare module 'node:path' {
  export function resolve(...segments: string[]): string;
}
declare const process: { cwd(): string };
