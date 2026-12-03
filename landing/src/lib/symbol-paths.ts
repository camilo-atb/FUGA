// Geometría del símbolo C aprobado (D33), transcrita de branding/fuga-symbol.svg.
// Una prueba (symbol.unit.test.mjs) la compara con el archivo de origen: cualquier
// divergencia de un carácter falla. `dual` es la tinta de la versión de dos tintas (noche).

export const SYMBOL_VIEWBOX = '0 0 96 96';

export const SYMBOL_PATHS: ReadonlyArray<{ readonly d: string; readonly dual: string }> = [
  { dual: '#BBA9F0', d: 'M25 27a9 9 0 1 0 18 0 9 9 0 1 0-18 0Z' },
  {
    dual: '#8ED1AA',
    d: 'M10.21 54C26 54 34 38 52 38c16 0 24 6 33.52 6a38 38 0 0 1-.6 15C76 59 68 55 56 53c-16-2-26 10-43.71 10a38 38 0 0 1-2.08-9Z',
  },
  {
    dual: '#8ED1AA',
    d: 'M14.53 68C30 68 40 56 56 58c12 2 20 6 27.33 6A38 38 0 0 1 48 88a38 38 0 0 1-33.47-20Z',
  },
];
