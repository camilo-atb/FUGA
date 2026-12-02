# FUGA — símbolo aprobado

## Archivos

- `fuga-symbol.svg`: símbolo a dos colores, fondo transparente.
- `fuga-symbol-mono.svg`: símbolo a una sola tinta, fondo transparente.

## Decisiones de marca

- Símbolo aprobado: opción C, círculo/retorno.
- Fondo del icono adaptativo: `#0E1B20`.
- Color principal del símbolo: `#8ED1AA`.
- Punto de luz: `#BBA9F0`.
- Splash Android 12+: usar el símbolo con `windowSplashScreenBackground` en `#0E1B20`.
- Android 10–11 (y todas las versiones): opción B con `androidx.core:core-splashscreen:1.2.0`, aprobada por el propietario el 1 dic 2026 (decisión D33). La opción A (sin `core-splashscreen`) queda superada.
- Splash: `windowSplashScreenBackground` `#0E1B20` en claro y oscuro; icono animado = símbolo C; `postSplashScreenTheme` hacia el tema de la app; `installSplashScreen()` antes de `super.onCreate()`; sin SplashActivity, sin wordmark, sin imagen a pantalla completa, sin animación propia, sin `setKeepOnScreenCondition`.
- El violeta `#BBA9F0` del punto de luz es una decisión de marca del propietario (excepción a "violeta solo para Intención", limitada al símbolo).
- `assets/brand/fuga-mark-concept.png` no se usa.
- Wordmark: mantener `FUGA` en Figtree 600; no hace falta SVG de wordmark para integrar la app.

## Reglas de uso

- El símbolo debe conservar proporción cuadrada y margen amplio.
- Para monocromo, usar `fuga-symbol-mono.svg` como fuente de la variante de una tinta.
- No añadir degradados, sombras, filtros, contornos, texto ni metadata incrustada.
