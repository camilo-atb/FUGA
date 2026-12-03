// Texto exacto del script anti-parpadeo que Base.astro emite en línea.
// Una sola fuente: el layout lo inserta tal cual y calcula su hash sha256 para la CSP
// (Requisito 16.5); el Verificador y las pruebas lo recalculan sobre el HTML construido.
// La lógica replica resolveTheme() de theme.ts (hay una prueba que lo comprueba).

export const THEME_STORAGE_KEY = 'fuga-tema';
export const THEME_COLOR_DAY = '#F2F6F3';
export const THEME_COLOR_NIGHT = '#0E1B20';

export const THEME_SCRIPT: string =
  "(function(){try{" +
  "var d=new Date(),h=d.getHours()+d.getMinutes()/60,s=null;" +
  "try{s=localStorage.getItem('fuga-tema')}catch(e){}" +
  "var m=(s==='dia'||s==='noche')?s:'auto';" +
  "var t=m==='auto'?(h>=6&&h<18?'dia':'noche'):m;" +
  "var r=document.documentElement;" +
  "r.setAttribute('data-tema',t);" +
  "r.setAttribute('data-modo',m);" +
  "r.setAttribute('data-hora',h.toFixed(2));" +
  "var c=document.querySelector('meta[name=\"theme-color\"]');" +
  "if(c)c.setAttribute('content',t==='noche'?'#0E1B20':'#F2F6F3')" +
  "}catch(e){}})();";
