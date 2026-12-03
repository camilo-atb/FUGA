/**
 * Antepone `base` de Astro a una ruta interna. Mientras `base` sea `undefined`
 * (P0, D-L5), Astro expone BASE_URL como "/" y la ruta se devuelve sin cambios.
 */
export function withBase(path: string, baseUrl: string = import.meta.env.BASE_URL ?? '/'): string {
  const base = baseUrl.replace(/\/+$/, '');
  if (base === '') return path;
  if (/^[a-z][a-z0-9+.-]*:/i.test(path) || path.startsWith('#')) return path;
  return base + (path.startsWith('/') ? path : '/' + path);
}
