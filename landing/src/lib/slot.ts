// Modelo de vista de una Ranura_Captura. Funciones puras (sin DOM ni Astro).
// Las rutas salen relativas a `public/media/`; el componente aplica withBase().

import type { ImageDim, MediaSlot } from './types.ts';

export type Frame = 'phone' | 'photo';

/**
 * Proporción nominal del marco CSS. NO son las dimensiones del <img>: desde 19.2 cada <img>
 * emite el width/height REAL de su archivo (ver `slotView`). El marco reserva su proporción por
 * CSS (`aspect-ratio`), así que el layout no depende del width/height del <img>. Esta constante
 * queda como respaldo para una ranura sin `dim` (no debería ocurrir con un archivo presente).
 */
export const FRAME_SIZE: Record<Frame, { width: number; height: number }> = {
  phone: { width: 360, height: 780 },
  photo: { width: 640, height: 480 },
};

export interface SlotImage {
  /** Ruta absoluta del sitio, sin `base` (p. ej. "/media/inicio-dia.png"). */
  src: string;
  /** `dia` o `noche` si hay una imagen por tema; `ambos` si solo hay una. */
  theme: 'dia' | 'noche' | 'ambos';
  alt: string;
  width: number;
  height: number;
}

export interface SlotView {
  kind: 'pendiente' | 'imagenes';
  id: string;
  frame: Frame;
  images: SlotImage[];
}

export function frameOf(slot: Pick<MediaSlot, 'tipo'>): Frame {
  return slot.tipo === 'foto' ? 'photo' : 'phone';
}

const mediaPath = (file: string): string => `/media/${file.replace(/^\/+/, '')}`;

/**
 * - ambas rutas vacías: marcador "pendiente";
 * - ambas definidas: dos imágenes, una por tema;
 * - una sola definida: una imagen para ambos temas (sin marcador).
 */
export function slotView(slot: MediaSlot, lang: 'es' | 'en'): SlotView {
  const frame = frameOf(slot);
  const fallback = FRAME_SIZE[frame];
  const alt = slot.alt[lang];
  const dia = slot.dia.trim();
  const noche = slot.noche.trim();
  // Dimensiones reales por variante (19.2). `variant` es la variante de la que salen las dimensiones:
  // para 'ambos' se toma la del archivo que existe (día o noche). Si falta el dato, se usa el marco.
  const dimOf = (variant: 'dia' | 'noche'): ImageDim | undefined => slot.dim?.[variant];
  const sizeFor = (variant: 'dia' | 'noche'): { width: number; height: number } => {
    const d = dimOf(variant);
    return d ? { width: d.w, height: d.h } : { width: fallback.width, height: fallback.height };
  };
  const make = (file: string, theme: SlotImage['theme'], variant: 'dia' | 'noche'): SlotImage => {
    const { width, height } = sizeFor(variant);
    return { src: mediaPath(file), theme, alt, width, height };
  };
  if (dia === '' && noche === '') return { kind: 'pendiente', id: slot.id, frame, images: [] };
  if (dia !== '' && noche !== '') {
    return { kind: 'imagenes', id: slot.id, frame, images: [make(dia, 'dia', 'dia'), make(noche, 'noche', 'noche')] };
  }
  const variant: 'dia' | 'noche' = dia !== '' ? 'dia' : 'noche';
  return { kind: 'imagenes', id: slot.id, frame, images: [make(variant === 'dia' ? dia : noche, 'ambos', variant)] };
}

/** "hero-inicio" -> "slot.expected.heroInicio"; "paso-3" -> "slot.expected.paso3". */
export function expectedKey(id: string): string {
  const camel = id.replace(/-([a-z0-9])/g, (_m, c: string) => c.toUpperCase());
  return `slot.expected.${camel}`;
}
