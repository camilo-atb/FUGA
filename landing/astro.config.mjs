// astro.config.mjs
import { defineConfig } from 'astro/config';

// `site` y `base` quedan sin definir en P0 (la URL pública sigue pendiente, D-L5).
// Documentado para cuando el propietario decida publicar en GitHub Pages:
//   site: 'https://<usuario>.github.io',
//   base: '/FUGA',
// Todas las rutas de recursos, enlaces internos y <link href> de fuentes en este
// proyecto se construyen con el helper `withBase()` (src/lib/base.ts)
// para que activar `base` más adelante no exija tocar cada componente.
export default defineConfig({
  output: 'static',
  site: undefined,
  base: undefined,
  trailingSlash: 'always',
  build: {
    inlineStylesheets: 'never', // Requisito 16.3: nunca <style> ni style= generado por el framework
  },
  vite: {
    build: {
      // Los scripts propios se sirven siempre como archivos (CSP sin 'unsafe-inline', Requisito 16.5):
      // sin esto Vite incrusta los scripts pequeños en el HTML.
      assetsInlineLimit: 0,
    },
  },
  i18n: {
    defaultLocale: 'es',
    locales: ['es', 'en'],
    routing: {
      prefixDefaultLocale: false, // es en /, en en /en/ (Requisito 2.1)
    },
  },
});
