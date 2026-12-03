// Modelo de vista de una Ranura_Captura. Funciones puras (sin DOM ni Astro).
// Las rutas salen relativas a `public/media/`; el componente aplica withBase().

import type { MediaSlot } from './types.ts';

export type Frame = 'phone' | 'photo';

/** Dimensiones declaradas en el <img> (reservan espacio y evitan CLS). Un archivo real debe respetar esta proporción. */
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
  const { width, height } = FRAME_SIZE[frame];
  const alt = slot.alt[lang];
  const dia = slot.dia.trim();
  const noche = slot.noche.trim();
  const make = (file: string, theme: SlotImage['theme']): SlotImage => ({
    src: mediaPath(file),
    theme,
    alt,
    width,
    height,
  });
  if (dia === '' && noche === '') return { kind: 'pendiente', id: slot.id, frame, images: [] };
  if (dia !== '' && noche !== '') {
    return { kind: 'imagenes', id: slot.id, frame, images: [make(dia, 'dia'), make(noche, 'noche')] };
  }
  return { kind: 'imagenes', id: slot.id, frame, images: [make(dia !== '' ? dia : noche, 'ambos')] };
}

/** "hero-inicio" -> "slot.expected.heroInicio"; "paso-3" -> "slot.expected.paso3". */
export function expectedKey(id: string): string {
  const camel = id.replace(/-([a-z0-9])/g, (_m, c: string) => c.toUpperCase());
  return `slot.expected.${camel}`;
}
