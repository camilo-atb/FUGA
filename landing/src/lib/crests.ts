// Geometría de las tres crestas del Claro, única fuente de verdad.
// La escena del héroe (ClaroScene) las usa a tamaño completo (viewBox 1440×720);
// la Claro_Reprise (ClaroReprise) las reutiliza escaladas en vertical a un viewBox de 1440×280.
// Así la reprise siempre queda dentro de ±4 unidades de la escena escalada (Requisito 23.2),
// y el cambio en ClaroScene es puramente de importación (las curvas no cambian).

/** Altura del viewBox completo del Claro (ClaroScene). */
export const CLARO_HEIGHT = 720;
/** Ancho del viewBox del Claro y de la reprise. */
export const CLARO_WIDTH = 1440;

/** Rutas de las crestas (lejana, media, cercana) a tamaño completo, en el viewBox de 1440×720. */
export const CRESTAS = {
  lejana:
    'M0,430 C180,385 300,335 480,352 C700,376 800,300 1000,312 C1200,322 1320,382 1440,362 L1440,720 L0,720 Z',
  media:
    'M0,525 C200,475 380,440 560,470 C760,505 900,425 1100,435 C1260,442 1360,482 1440,470 L1440,720 L0,720 Z',
  cercana:
    'M0,615 C220,585 420,562 640,592 C860,622 1040,572 1240,582 C1340,588 1400,602 1440,598 L1440,720 L0,720 Z',
} as const;

/**
 * Escala una ruta SVG en vertical a una altura destino, conservando la x.
 * Solo admite las rutas de CRESTAS (comandos M/C/L y un cierre Z), con pares x,y;
 * redondea a tres decimales para no arrastrar ruido de coma flotante.
 */
export function scaleCrest(path: string, targetHeight: number, sourceHeight = CLARO_HEIGHT): string {
  const sy = targetHeight / sourceHeight;
  return path.replace(/(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)/g, (_m, x: string, y: string) => {
    const ny = Math.round(Number(y) * sy * 1000) / 1000;
    return `${x},${ny}`;
  });
}

/** Las tres crestas escaladas a una altura destino (por defecto, los 280 de la reprise). */
export function scaledCrests(targetHeight: number): { lejana: string; media: string; cercana: string } {
  return {
    lejana: scaleCrest(CRESTAS.lejana, targetHeight),
    media: scaleCrest(CRESTAS.media, targetHeight),
    cercana: scaleCrest(CRESTAS.cercana, targetHeight),
  };
}
