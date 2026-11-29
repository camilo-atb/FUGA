# Rato (R1 a R3): comprobaciones físicas pendientes en el Motorola

Dispositivo de referencia: Motorola Edge 60 Fusion, Android 16. **Nada de esta lista se ha probado en el teléfono.** Cada fila es NOT VERIFIED ON DEVICE hasta que la persona propietaria la ejecute y escriba el resultado real debajo. No registrar resultados que no se observaron.

Qué sí hay (PC, JVM y Robolectric, R3): orden de foco igual al visual, objetivos táctiles de 48 dp y acción de 56 dp, una sola región en vivo cortés por mensaje, el tiempo sin región en vivo, fuente 1,3 y 2,0, Bosque y Mar en claro y oscuro, contraste de los pares usados (`RatoContrastTest`), cierre de la ruta si el Rato ya no existe, cadenas EN/ES y neutralidad. Esas pruebas no sustituyen a las de abajo: TalkBack, píxeles y NFC real solo se comprueban en el teléfono.

Reglas al probar: no imprimir número de serie, tokens, hashes, texto de intenciones ni paquetes de terceros. Leer la base de datos solo en una copia. Instalación limpia o actualización sobre la base 8 (la migración 8 a 9 debe conservar todas las filas).

| # | Comprobación | Resultado esperado | Estado |
|---|---|---|---|
| R-1 | Actualizar sobre una base de versión 8 con datos y abrir la app | Abre sin cierre ni pérdida de datos; sin Ratos al principio | NOT VERIFIED ON DEVICE |
| R-2 | Tocar una etiqueta registrada con una Intención activa y sin Rato | Tarjeta de Llegada con anillo, vibración breve, texto vigente y dos acciones del mismo tamaño ("Empezar un rato" y "Solo registrar la llegada"); no se cierra sola | NOT VERIFIED ON DEVICE |
| R-3 | Elegir "Solo registrar la llegada" | La tarjeta se cierra; la Llegada queda en el Historial; no hay Rato | NOT VERIFIED ON DEVICE |
| R-4 | Elegir "Empezar un rato" | Mensaje "Rato empezado" unos 3 s; Inicio muestra la línea "En (Espacio) desde (hora) · (tiempo)" y "Terminar el rato" como única acción primaria | NOT VERIFIED ON DEVICE |
| R-5 | Tocar la misma etiqueta con el Rato activo | El Rato termina, no se anota una Llegada nueva; mensaje "Rato terminado: N min en (Espacio)" | NOT VERIFIED ON DEVICE |
| R-6 | Doble lectura rápida de la misma etiqueta (menos de 5 s) | Ni empieza ni termina nada por duplicado | NOT VERIFIED ON DEVICE |
| R-7 | Tocar la etiqueta de otro Espacio con un Rato activo | La Llegada se anota, el Rato sigue, no hay pregunta | NOT VERIFIED ON DEVICE |
| R-8 | Empezar un Rato a mano desde Inicio (una Intención y varias) | Una Intención empieza directo; varias abren la hoja; la línea no deja huecos sin Espacio | NOT VERIFIED ON DEVICE |
| R-9 | Terminar con el botón desde Inicio y desde la ruta del Rato activo | El Rato se guarda con minutos enteros; la ruta se cierra sola | NOT VERIFIED ON DEVICE |
| R-10 | Cerrar la app a la fuerza con un Rato activo y reabrir | El Rato sigue activo con el tiempo correcto | NOT VERIFIED ON DEVICE |
| R-11 | Reiniciar el teléfono con un Rato activo | El Rato sigue activo al abrir la app (sin servicio ni aviso propio) | NOT VERIFIED ON DEVICE |
| R-12 | Girar la pantalla con la ruta del Rato activo, con Inicio y con la hoja de Intenciones | El destino, el Rato y la hoja se conservan | NOT VERIFIED ON DEVICE |
| R-13 | Con un Rato activo, cruzar el umbral de una app observada | No hay Invitación, tampoco en modo Demo, y no queda registro de una Invitación suprimida | NOT VERIFIED ON DEVICE |
| R-14 | Dejar un Rato activo 12 h (o adelantar la hora del teléfono) | Se cierra como "Rato sin cerrar" y no se muestran las 12 h | NOT VERIFIED ON DEVICE |
| R-15 | Historial con una Llegada con Rato, un Rato manual, uno menor de 1 min y uno sin cerrar | Duración en la misma fila de la Llegada; Rato manual en fila propia; "Menos de 1 min"; "Rato sin cerrar"; sin segundos ni totales | NOT VERIFIED ON DEVICE |
| R-16 | TalkBack en Inicio con Rato, ruta del Rato activo, tarjeta de Llegada con oferta y hoja de Intenciones | Orden de foco igual al visual; la intención se anuncia como encabezado; el tiempo se lee "En curso, N minutos" solo al enfocarlo, nunca solo; el mensaje de Rato empezado o terminado se anuncia una sola vez; la tarjeta de Llegada se anuncia una sola vez | NOT VERIFIED ON DEVICE |
| R-17 | TalkBack en el Historial con filas de Rato y de Llegada | Una fila = una oración, "Demo" primero | NOT VERIFIED ON DEVICE |
| R-18 | Fuente al 200 % en Inicio con Rato, ruta del Rato activo, tarjeta con oferta, hoja y Historial | Sin texto cortado, todo accesible con scroll, Intención completa | NOT VERIFIED ON DEVICE |
| R-19 | Animación del sistema en 0 (`ANIMATOR_DURATION_SCALE`) | La luz del Claro cambia sin transición; el anillo aparece asentado; el tiempo del Rato no se anima | NOT VERIFIED ON DEVICE |
| R-20 | Bosque y Mar, claro y oscuro, en todas las pantallas del Rato | Legible y sin colores fuera de los tokens; el selector de paisaje cambia en vivo sin relanzar | NOT VERIFIED ON DEVICE |
| R-21 | Jerarquía visual N8 (decisión provisional) | "Empezar un rato" tonal se lee como secundaria y no compite con "Iniciar la detección" ni con "Terminar el rato" | NOT VERIFIED ON DEVICE (la valida la persona propietaria a ojo) |
| R-22 | Corrida de 5 minutos de la cadena central (detección, Invitación, Llegada, Historial) con el Rato incluido | Funciona como antes; la lista de permisos no cambió y no hay INTERNET | NOT VERIFIED ON DEVICE |
