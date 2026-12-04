// astro.config.mjs
import { defineConfig } from 'astro/config';

// Publicación aprobada en GitHub Pages (tarea 22.10): https://camilo-atb.github.io/FUGA/
//   site: 'https://camilo-atb.github.io'  -> activa canonical y hreflang (es, en, x-default)
//   base: '/FUGA'                         -> prefijo de todas las rutas servidas por Pages
// Todas las rutas de recursos, enlaces internos y <link href> de fuentes en este
// proyecto se construyen con el helper `withBase()` (src/lib/base.ts); las `url()`
// absolutas del CSS (fuentes) usan `/FUGA/` directamente porque Vite no reescribe
// `base` dentro de CSS. El despliegue lo hace .github/workflows/deploy-landing.yml.
export default defineConfig({
  output: 'static',
  site: 'https://camilo-atb.github.io',
  base: '/FUGA',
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
