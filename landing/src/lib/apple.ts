// Detección en cliente de iPhone/iPad (Requisito 24.7, 12.14). Función pura: recibe la cadena del
// agente de usuario y no lee ni guarda nada. El aviso se muestra en cliente sin ocultar el CTA y sin
// identificadores persistentes (Requisito 16.13). Un iPad que se declara como Mac NO se detecta: para
// distinguirlo haría falta leer más datos del dispositivo (touch, plataforma), lo que entra en la
// huella digital prohibida; ese límite se documenta en el README.
export function isAppleMobile(userAgent: unknown): boolean {
  if (typeof userAgent !== 'string') return false;
  return /\b(iPhone|iPad|iPod)\b/i.test(userAgent);
}
