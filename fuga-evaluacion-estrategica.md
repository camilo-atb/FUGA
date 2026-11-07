# Evaluación estratégica de FUGA

> Informe de evaluación (6 de noviembre de 2026). No modifica ningún documento del proyecto. Quedan 28 días hasta el 4 de diciembre a las 2:00 PM PT.

**Estado de los documentos.** En `.kiro/specs/fuga-mvp/` solo existe `requirements.md` (con `.config.kiro`). No hay `discovery.md`, `design.md`, `tasks.md` ni steering. El informe de Discovery solo existió en el chat. `reglas.txt` sigue vacío. No hay evidencia de PoC ejecutadas.

Etiquetas usadas:
- **[Comprobado]:** fuente oficial o proyectos reales consultados.
- **[Hipótesis]:** razonable, sin verificar en esta sesión.
- **[Decisión]:** de producto, tuya.
- **[PoC]:** hay que probarlo en el Motorola.

---

## 0. Diagnóstico

**Tu crítica a las misiones es correcta.** El diseño actual manda esta cadena: detecto uso largo, exijo una acción arbitraria y la verifico. Tiene tres problemas:
- El "por qué" lo pone FUGA y no la persona.
- La verificación (NFC) acredita proximidad, no que la actividad ocurriera.
- Cada Intervención compite por atención, justo lo que FUGA dice evitar.

**El riesgo de la nueva visión es el alcance.** Tus ideas nuevas son seis productos distintos: intenciones, contextos, estadísticas, IA, modos de concentración y launcher. Con 28 días y las PoC pendientes, solo una parte cabe. El criterio de corte es qué pieza hace que la invitación tenga un porqué personal y una demo física creíble.

---

## A. Definición del producto

**¿La nueva visión resuelve un problema más concreto?** Sí, pero solo si se recorta. El problema concreto sería: *"Noto que llevo rato en una app y no sé qué hacer con ese momento. Nada me conecta con lo que quería hacer de mi día."* La versión original no resolvía eso, solo interrumpía.

**Qué debería ser FUGA.** Una herramienta local que conecta tres cosas:
1. **Una señal digital:** llevas rato en una app que elegiste observar.
2. **Una intención tuya:** algo que dijiste que te importa.
3. **Un ancla física opcional:** un lugar o un objeto que marca el paso hacia ello.

**Propuesta de valor diferenciadora.** Las apps de bienestar digital miden o bloquean. Las de hábitos o tareas recuerdan por calendario. FUGA actúa en el momento de uso automático, con tus propias razones, y sin castigar. La combinación de detección en el momento, intención personal y ancla física no la ofrece ninguna de las dos categorías.

**Qué la haría parecer a otras apps:**
- Rachas, puntos y metas diarias: parece un tracker de hábitos.
- Listas de tareas con fechas: parece un gestor de tareas.
- Bloqueo de apps: parece Digital Wellbeing o Moto Unplugged.
- Resúmenes de tiempo de pantalla sin vínculo con intenciones: parece cualquier panel de estadísticas.

**Qué debe hacer extraordinariamente bien.** Un solo momento: *"estás en una app, llevas rato, y se te ofrece, sin presionar, volver a algo que tú dijiste que te importa"*. Todo lo demás es apoyo o evolución posterior.

---

## B. Coherencia del producto

| Pieza | ¿Sirve al momento central? | Veredicto |
|---|---|---|
| Detección de sesión | Es el disparador | Núcleo |
| Intenciones (objetivos) | Dan el porqué | Núcleo |
| NFC / "Mis espacios" | Ancla física y cambio de contexto | Núcleo, en versión mínima |
| Estadísticas | Dan evidencia y confianza | Apoyo, versión simple |
| Recomendaciones | Elegir entre pocas intenciones es trivial con reglas | Se reduce a reglas simples |
| IA | Concretar "retomar mi proyecto" en un primer paso | Opcional |
| Contextos manuales | Mucha fricción, datos que caducan | Diferir |
| Widget | Superficie discreta para pausar o ver contexto | Opcional |
| Focus / Terminal / launcher | Actúan *antes* de abrir una app, no durante la sesión | Fuera del MVP |

**Conclusión:** forman un producto coherente si el eje es *detección → intención → espacio*. Con todo lo que propones a la vez, es una suite sin eje.

---

## C. Sistema de misiones: transformarlo

**Mantener la mecánica, quitar la obligación y el verbo "misión".** Vocabulario propuesto [Decisión]:
- **Intención:** lo que a la persona le importa (una frase corta).
- **Invitación:** lo que FUGA propone (reemplaza a "Misión" e "Intervención").
- **Espacio:** un lugar físico con etiqueta NFC.
- **Llegada:** escanear la etiqueta. Reemplaza a "completar misión".

**Flujo de una recomendación, de oportunidad a decisión:**
1. **Oportunidad.** El Servicio_Monitor detecta que se cumple la regla de sesión (D2, sigue abierta).
2. **Filtros de respeto, antes de mostrar nada.** Solo se continúa si se cumple todo:
   - FUGA no está en pausa ni en horas de silencio.
   - No se alcanzó el tope diario de invitaciones.
   - No hubo otra invitación en esta sesión.
   - Las últimas invitaciones no fueron ignoradas varias veces seguidas. En ese caso se espacian, sin concluir que a la persona no le gusta algo.
3. **Candidatos.** Se toman las intenciones de la persona, hasta tres. Si no configuró ninguna, se usa un catálogo mínimo fijo de pausas genéricas ("descansar la vista", "estirarte"). Así FUGA es útil sin configurar.
4. **Aviso discreto.** Una sola notificación, sin conteos ni reproches, con un texto como "Llevas un rato aquí. ¿Un momento para tu proyecto?" y las acciones *Ver opciones / Más tarde / Hoy no*.
5. **Pantalla de opciones.** Dos o tres alternativas, "Otras opciones" y "Ahora no". Elegir *Ahora no* es una respuesta igual de válida.
6. **Ayuda de transición, solo si la persona eligió algo.** Si la intención tiene un Espacio: "Cuando llegues, toca la etiqueta". Si tiene una app asociada, un botón para abrirla. Sin temporizadores ni seguimiento.
7. **Cierre.** Se guarda un registro con redacción neutra. FUGA no vuelve a insistir.

**¿Todas necesitan verificación?** No. Verificar cada acción es lo que cansa. La Llegada por NFC debe ser opcional y se llama registro, no prueba. Es honesto con lo que NFC demuestra y reduce la fricción.

**Evitar recomendaciones repetitivas.** Con reglas simples: no ofrecer lo mismo dos veces seguidas y rotar entre las intenciones activas. El aprendizaje implícito queda fuera del MVP.

**Distinguir transición y destino.** FUGA ayuda a *empezar* (ir al escritorio, abrir la app del proyecto). Nunca registra avance, duración ni cumplimiento de la actividad.

**Evitar que sea un gestor de tareas.** Una intención es una frase, sin fecha, sin subtareas, sin checkbox, sin recordatorios programados.

**Aprender sin malinterpretar rechazos.** Solo con señales explícitas: un botón "No sugerir esto" y "Menos a menudo". Una omisión es ambigua (puede ser mal momento, no desinterés), así que solo sirve para espaciar la frecuencia.

---

## D. NFC y Mis espacios

**Valor real.** Convierte una intención abstracta en un lugar físico. En la demo, el gesto de levantarse, caminar y tocar la etiqueta del escritorio se ve y se entiende de inmediato.

**Sinergia importante.** Tocar la etiqueta de un Espacio puede *establecer* el contexto ("ahora estudio") sin selector manual ni geolocalización. Eso aporta la parte buena de los contextos sin la fricción de mantenerlos.

**Límite que hay que decir.** Leer una etiqueta demuestra que acercaste el teléfono a ella, no que hiciste la actividad. La interfaz debe hablar de *llegada*, no de *cumplimiento*. Esto ya está en 6.7 y 12.7.

**¿MVP?** Sí, en versión mínima: un Espacio es un nombre más una etiqueta, enlazado a cero o una intención.

**Modelo de datos conceptual (sin cerrar el diseño):**
- **Intención:** texto, Espacio opcional, app asociada opcional, activa o archivada.
- **Espacio:** nombre y SHA-256 del token (D15).
- **Invitación (registro):** fecha, app observada, segundos de sesión, intenciones ofrecidas, elegida (opcional), resultado, llegada (opcional).
- **Ajustes:** tope diario, horas de silencio, pausa activa hasta, modo demo.

**Riesgos:** etiquetas clonables; el usuario debe comprar y pegar etiquetas; no todos tienen NFC (queda la invitación sin Espacio); la lectura con la app cerrada depende de cómo se despache el intent [PoC-4 ampliada].

---

## E. Estadísticas, IA y privacidad

### Estadísticas

**Qué hace falta en el MVP:** una vista simple de "hoy y últimos 7 días", solo para las apps que la persona eligió observar, con franjas horarias y un texto neutro generado por plantillas. Ejemplo: "Esta semana, la mayor parte de tu tiempo en X fue después de las 21 h." No requiere IA y reutiliza la reconstrucción de sesiones que ya necesitas.

**Qué no es necesario ahora:** comparación entre días laborales y fines de semana, correlación por contexto y análisis de cambios de hábito. Necesitan semanas de datos, y los datos del sistema podrían no llegar tan atrás [Hipótesis H11]. La PoC lo comprobará.

**Dos contradicciones con requisitos vigentes:**
- **Req. 12.10** descarta los eventos de apps no observadas. "Apps que concentran más tiempo" exigiría leer todas. Recomiendo limitar las estadísticas a apps observadas.
- **Req. 12.11** prohíbe persistir eventos. Guardar agregados por hora para análisis largo es una categoría nueva de datos y exige un cambio explícito. Recomiendo no hacerlo en el MVP y calcular desde los datos del sistema.

### IA: qué funciones la justifican

| Función | ¿Necesita IA? | Recomendación |
|---|---|---|
| Interpretar estadísticas | No, bastan plantillas | Reglas locales |
| Elegir entre 1 a 3 intenciones | No | Reglas locales |
| Convertir "avanzar en mi proyecto" en un primer paso concreto de 10 minutos | Sí, es lo único donde aporta | **Única función candidata** |
| Decidir cuándo intervenir | No debe | Nunca IA |

**Si se incluye, solo como función iniciada por la persona** ("Ayúdame a concretar este momento"), nunca automática.

**Qué se enviaría.** Solo el texto de la intención y, si la persona lo permite, la franja horaria. Nunca nombres de apps ni historial.

**Contradicción grave con los requisitos actuales.** Una llamada a un proveedor externo exige el permiso `INTERNET`. Eso rompe el Req. 11.2, el 11.4, la RN5 y el principio "los datos no salen del dispositivo". Opciones [Decisión]:
- **a)** IA fuera del MVP. Es la más limpia.
- **b)** Dos variantes de compilación: la base sin `INTERNET` (verificable) y otra con IA. Preserva el mensaje de privacidad, pero añade complejidad de compilación.
- **c)** Un solo APK con `INTERNET`. Es la más simple y la que más debilita la promesa.

Mi inclinación es **a), con b) como extra si el núcleo termina a tiempo**.

**Protección de la API key:**
- Se escribe en tiempo de ejecución, nunca en el repositorio.
- Se cifra con una clave de Android Keystore [Hipótesis: verificar qué biblioteca de cifrado recomienda hoy la documentación, porque algunas se marcaron como obsoletas].
- Se excluye de copias (ya cubierto por 12.4).
- Solo HTTPS y sin registrar peticiones.
- La pantalla muestra con claridad qué se enviará antes de cada uso.

**Alternativa local.** Existe la API GenAI Prompt de ML Kit sobre Gemini Nano, que corre en el dispositivo ([documentación](https://developers.google.com/ml-kit/genai/prompt/android)). **[Hipótesis]** Está limitada a dispositivos compatibles. Las listas que encontré mencionan sobre todo Pixel y Honor, y no confirmé si el Motorola Edge 60 Fusion está soportado. Una comprobación de 5 minutos con la API de estado lo aclara (PoC-8).

### Personalización: efecto sobre D13

D13 asumía datos de sensibilidad moderada "sin contenido". Las intenciones en texto libre ("ir a terapia", "dejar de beber") son más sensibles que un nombre de paquete. Hay que **reabrir D13**, o limitarse a intenciones tomadas de una lista, o cifrar solo ese campo. Es una decisión tuya antes de aceptar texto libre.

### Personalización: qué información es necesaria

| Dato | MVP |
|---|---|
| 1 a 3 intenciones (una frase, opcional Espacio y app) | **Sí** |
| Pregunta inicial "¿Qué te gustaría recuperar?" con opciones, omitible | Sí, un paso |
| Horas de silencio y tope diario | Sí (control de autonomía) |
| Preferencias de actividades que no gustan, tiempo disponible, social o individual | No, solo sirven con un motor de recomendación que aún no existe |
| Contexto manual (casa, trabajo...) | No. Lo sustituye tocar un Espacio |
| Geolocalización | No |

---

## F. Modos de concentración y launcher

| Capacidad | Qué ofrece Android | Qué necesita | Veredicto |
|---|---|---|---|
| **Escala de grises** | Es un ajuste del sistema. Una app normal no puede cambiarlo; requiere conceder `WRITE_SECURE_SETTINGS` por ADB una vez ([ejemplo](https://github.com/chrishuff225/grayscale-toggle)) | Una persona usuaria común no lo concederá | Fuera del MVP. Sirve para la demo en tu propio teléfono, pero no es una función entregable |
| **Launcher** | Una app que declara la categoría HOME y que la persona acepta como app de inicio mediante un diálogo del sistema ([RoleManager](https://developer.android.com/reference/kotlin/android/app/role/RoleManager)) | Que cambie su pantalla de inicio. Hay que implementar cajón de apps, widgets, iconos y gestos | Evolución posterior |
| **Terminal Mode** | Solo tiene sentido dentro de un launcher. Sin launcher, nada impide abrir otra app por otras vías | Launcher | Evolución posterior |
| **Bloquear o esconder apps ajenas** | Una app normal no puede ocultar ni bloquear otras apps. Moto Unplugged es una función del fabricante que oculta apps y notificaciones durante una sesión ([Motorola](https://help.motorola.com/hc/7162/16/global/en-us/CGT1811062324.html)) | Accesibilidad u overlay, ya excluidos por D3 y RN3 | Imposible dentro de nuestros principios |
| **No molestar programático** | **[Hipótesis]** Existe un permiso especial de "acceso a No molestar" que una app puede pedir | Acción explícita del usuario | Evolución posterior |

**¿Resuelven problemas distintos o redundantes?** Distintos:
- Launcher, Terminal y grises actúan **antes** de abrir una app, como prevención.
- FUGA actúa **durante** la sesión, como reconexión.

**Riesgo de un launcher en la demo.** Si falla, el teléfono queda inutilizable. Además contradice "útil sin configurar" y "no compite por atención": el launcher *es* la pantalla que más se ve.

**Idea barata que sí rescataría:** si una intención tiene una app asociada (por ejemplo, tus notas), la invitación puede incluir un botón "Abrir esa app". Es un `Intent` normal, sin launcher.

---

## G. Filosofía de experiencia frente a lo ya definido

| Requisito actual | Choque | Propuesta |
|---|---|---|
| Req. 5.10: canal de importancia alta | Heads-up con sonido o vibración es precisamente un estímulo | Tratar el nivel de discreción como decisión de producto y probarlo en PoC-3 |
| Req. 4.1: notificación persistente del servicio | Un estímulo permanente | Importancia mínima, texto neutro |
| Req. 5 y 8: no hay tope diario ni pausa | Permite insistir una vez por sesión, sin límite global | Añadir tope diario, horas de silencio y pausa rápida |
| Req. 9.1: resultados "ignorada" y "no entregada" | Etiquetas que suenan a reproche | Redacción neutra en la interfaz |
| Glosario: "Intervención", "Misión" | Vocabulario clínico y de obligación | Invitación, Intención, Espacio, Llegada |

**Coherencia general:** el sistema de detección encaja con la filosofía *siempre que* se añadan los límites de arriba. Lo que hay que cambiar es cuánto y cómo avisa.

**Aplicación principal y widget.** Estoy de acuerdo con ese reparto. El widget es útil como superficie discreta para pausar FUGA y ver el contexto. Es opcional, no núcleo.

**Cómo medir el éxito:** cuántas invitaciones terminan en una elección deliberada (cualquiera, incluido "ahora no") es una medida coherente. Medir tiempo fuera del teléfono contradice tu principio.

---

## H. Arquitectura e innovación

**Qué sigue siendo correcto:**
- **Kotlin + Compose + Room.** Se refuerza: widget (Glance), NFC, servicio y rol de launcher son todos nativos. Flutter no aporta nada aquí.
- **Sin Go, sin backend, sin sincronización.** Se mantiene.
- **specialUse, `<queries>` y exención de batería voluntaria.** Siguen dependiendo de PoC.

**Qué cambia:**
- **Motor de reglas:** funciones puras en Kotlin (filtros de respeto, selección de candidatos). Sin librerías. Es el corazón testable del producto.
- **Catálogo de actividades:** una lista estática en recursos, con atributos simples. No hace falta base de datos para él.
- **Dependencias nuevas, solo si se aprueban:** Glance si hay widget; un cliente HTTP si hay IA.

**Qué integración es realmente distinta.** No la cantidad de tecnologías, sino la cadena: *comportamiento digital medido localmente, decisión de la persona, ancla en un objeto físico*. Eso es lo que defendería ante los jueces como Frankenstein (D5), que sigue abierta.

---

## I. Viabilidad para Kiroween

Plan realista de 28 días: PoC (6 a 8 nov), decisiones y cierre de requisitos (9 a 11 nov), diseño corto, implementación del núcleo (hasta ~25 nov), congelar funciones (25 nov), pulido, demo y video (hasta el 3 dic).

| Clase | Funcionalidades |
|---|---|
| **Imprescindibles** | Detección + servicio; una notificación discreta; 1 a 3 intenciones; Espacios con NFC (mínimo); pantalla de opciones; tope diario, silencio y pausa; registro neutro; vista simple de hoy y 7 días; onboarding de permisos; modo demo |
| **Valiosas, opcionales** | Widget; botón "abrir app asociada"; IA para concretar un primer paso (BYO key); texto semanal por plantillas |
| **Evolución posterior** | Launcher, Terminal Mode, escala de grises, contextos manuales, comparación laborales vs fin de semana, aprendizaje de preferencias, IA local, iOS |
| **Descartar** | Rachas, puntos, insignias; geolocalización; IA que decida cuándo intervenir; bloqueo de apps por accesibilidad; catálogo grande de actividades; seguimiento de tareas |

Falta un dato: no sé cuántas personas trabajan ni cuántas horas por semana. Con una sola persona, recortaría las "Imprescindibles" aún más.

---

## J. Riesgos y omisiones

- **Fatiga de FUGA:** tope diario y espaciado automático.
- **Falsa precisión de las estadísticas:** el tiempo en primer plano que reporta Android incluye pantalla encendida sin interacción. El texto debe ser descriptivo, no valorativo.
- **Conflicto entre "útil sin configurar" y personalización:** el catálogo mínimo lo cubre, pero se siente genérico. Lo asumimos.
- **Datos sensibles nuevos:** intenciones y Espacios revelan hábitos y lugares. Reabrir D13.
- **API key en repositorio público:** nunca versionarla; documentarlo.
- **Batería:** un sondeo más frecuente (PoC-1) y la vista de estadísticas aumentan el consumo; hay que medirlo.
- **Sin NFC:** la intención sin Espacio debe funcionar igual.
- **Android 16 en un único dispositivo:** minSdk 29 sigue sin probarse.
- **Reglas oficiales sin verificar** y **trabajo previo al 30 de octubre sin confirmar:** siguen sin resolverse.

---

## K. Demo de dos minutos (Motorola, modo demo con umbral reducido)

Preparación: una etiqueta NFC en tu escritorio registrada como "Escritorio", enlazada a la intención "Avanzar en mi proyecto".

| Tiempo | Escena |
|---|---|
| 0:00 a 0:15 | Pantalla principal de FUGA: una intención ("Avanzar en mi proyecto"), un Espacio ("Escritorio"). Una línea: "FUGA no te quita el teléfono; te ayuda a volver a lo que dijiste que importa." |
| 0:15 a 0:35 | Abres una red social y haces scroll. Se ve la mano y el teléfono. |
| 0:35 a 0:55 | Llega una notificación discreta. La tocas. Aparecen tres opciones: "Retomar tu proyecto (Escritorio)", "Pausa de 5 minutos sin pantalla", "Ahora no". Eliges la primera. |
| 0:55 a 1:20 | FUGA muestra "Cuando llegues, toca la etiqueta". Dejas el teléfono, caminas al escritorio (plano físico) y lo acercas a la etiqueta. |
| 1:20 a 1:35 | La pantalla dice "Estás en Escritorio" y cambia el contexto, sin confeti ni puntos. |
| 1:35 a 1:50 | Vista de la semana, con una frase generada por plantilla: "Esta semana, casi todo tu tiempo en [app] fue después de las 21 h." |
| 1:50 a 2:00 | Modo avión y pantalla de permisos de la app: sin `INTERNET`. Cierre. |

El punto memorable es el paseo físico y la etiqueta, que muestran la cadena completa en un teléfono real.

---

## L. Definición propuesta

> **FUGA es una herramienta local y privada que, cuando notas que llevas rato en una app, te ofrece volver, con un gesto físico opcional, a algo que tú mismo dijiste que te importa.**

Versión corta: *FUGA no compite por tu atención. Te ayuda a decidir dónde ponerla.*

---

## M. Matriz de relación con el trabajo existente

| Elemento actual | Estado | Justificación | Acción recomendada |
|---|---|---|---|
| Req. 1 (apps observadas) | Conservar | Base de la detección y de las estadísticas | Sin cambio |
| Req. 2 (onboarding y permisos) | Modificar | Añade un paso opcional "¿Qué te gustaría recuperar?" | Actualizar tras decidir el alcance |
| Req. 3 (estados sin permiso) | Conservar | Sigue siendo necesario | Sin cambio |
| Req. 4 (monitoreo) | Conservar y modificar | Detección igual; 4.1 pide notificación persistente poco intrusiva | Ajustar texto e importancia |
| Req. 5 (notificación) | Modificar | Choca con el principio de baja intrusión; faltan tope, silencio y pausa | Reescribir con filtros de respeto |
| Req. 6 (Misión NFC) | Modificar | Pasa de verificación a Espacios con propósito | Reencuadrar como Llegada opcional |
| Req. 7 (misión alternativa, D4) | Modificar | Se convierte en catálogo mínimo; D4 puede cerrarse o desaparecer | Mantener D4 abierta hasta PoC |
| Req. 8 (omitir o cambiar) | Modificar | Se amplía a 2 o 3 opciones y "Ahora no" | Reescribir |
| Req. 9 (historial) | Modificar | Añade intención elegida y llegada; redacción neutra | Revisar campos y 12.5 |
| Req. 10 (modo demo) | Conservar | Necesario para la demo | Sin cambio |
| Req. 11 (sin conexión) | Conservar, con conflicto | La IA lo rompe | Decisión a, b o c |
| Req. 12 (privacidad) | Modificar | 12.10 y 12.11 chocan con estadísticas; D13 con texto libre | Reabrir D13 y revisar |
| Req. 13 (accesibilidad) | Conservar | Aplica a las pantallas nuevas | Sin cambio |
| Req. 14 (plataforma) | Conservar | Sin cambio | Validar D7 |
| RN1 a RN6 | Conservar | Coherentes con la visión | Añadir reglas de tope y silencio |
| **Nuevo:** Intenciones | Agregar | Aportan el porqué | Redactar si se aprueba |
| **Nuevo:** Espacios | Agregar | Anclan la intención | Redactar |
| **Nuevo:** Límites de invitación (tope, silencio, pausa, espaciado) | Agregar | Coherencia con la filosofía | Redactar |
| **Nuevo:** Vista de estadísticas simple | Agregar | Evidencia de uso, solo apps observadas | Redactar |
| **Nuevo (opcional):** Widget, IA | Agregar condicionado | Dependen de decisiones | No redactar aún |
| D1, D3, D6, D14, D15 | Conservar | Siguen siendo válidas | Sin cambio |
| D13 (sin SQLCipher) | **Reconsiderar** | Se asumió "sin contenido"; las intenciones lo contradicen | Reabrir |
| D8 (Motorola) | Conservar | Dispositivo de demo | Sin cambio |
| D2, D4 | Mantener abiertas | Dependen de PoC | Sin cambio |
| D5 (Frankenstein) | Mantener abierta | La cadena digital, intención, físico es candidata | Decidir con las reglas |
| D10, D11, D12 | Mantener propuestas | Dependen de PoC | Sin cambio |
| PoC-1 a PoC-6 | Conservar | Siguen siendo el núcleo técnico | Ejecutar |
| PoC-3 | Ampliar | Comparar niveles de discreción | Añadir variantes |
| PoC-4 | Ampliar | Varias etiquetas y lectura con la app cerrada | Añadir casos |
| **PoC-7 (nueva):** profundidad de datos de uso y precisión horaria | Agregar | Condiciona estadísticas | Ejecutar |
| **PoC-8 (nueva, opcional):** estado de Gemini Nano en el Motorola | Agregar | Define si hay alternativa local | Solo si se considera IA |
| H1 a H10 | Mantener | Siguen pendientes | PoC |
| **H11 a H14 (nuevas):** retención de datos de uso, soporte de Gemini Nano, rol de launcher, almacenamiento seguro de claves | Agregar | Sin verificar | Registrar |

**Contradicciones internas ya existentes:** el catálogo único "exactamente una misión alternativa" (Req. 7.1) frente a un catálogo; el máximo de etiquetas (6.6) frente a varios Espacios; y "estadísticas avanzadas" en la lista *Fuera*, que ahora pasa a ser parcialmente interna.

---

## N. Respuestas a las cinco preguntas

1. **El verdadero producto:** una herramienta que, durante el uso automático, ofrece volver a una intención propia, con un ancla física opcional. Misiones obligatorias no.
2. **Papel de objetivos, estadísticas, IA y misiones:**
   - Las **intenciones** son el motivo.
   - Las **estadísticas** dan evidencia simple y neutral.
   - La **IA** es opcional y sirve para una sola cosa: concretar un primer paso, a petición de la persona.
   - Las **misiones** se convierten en invitaciones elegibles.
3. **Lugar de NFC:** ancla de los Espacios y mecanismo de cambio de contexto. Es un registro de llegada, no una prueba.
4. **Conservar, modificar, descartar:** ver secciones I y M.
5. **MVP más coherente y construible:** detección, una invitación discreta con 2 o 3 opciones basadas en tus intenciones, Llegada por NFC en un Espacio, registro neutro y vista simple de hoy y 7 días. Widget e IA entran solo si el núcleo está listo antes del 25 de noviembre.

---

## O. Decisiones pendientes antes de tocar los documentos

1. **Alcance:** ¿aceptas el recorte de la sección I (intenciones + Espacios + límites + vista simple) como base?
2. **IA:** ¿opción a) fuera del MVP, b) variante de compilación, o c) un solo APK con `INTERNET`?
3. **Intenciones en texto libre:** ¿lo aceptas reabriendo D13, o prefieres una lista de opciones?
4. **Estadísticas:** ¿limitadas a las apps observadas?
5. **Vocabulario:** ¿Invitación, Intención, Espacio, Llegada?
6. **Equipo:** ¿cuántas personas y cuántas horas por semana?
7. **Elegibilidad y reglas:** ¿existe trabajo previo al 30 de octubre y puedes pegar el texto de las reglas oficiales de 2026? Sigue sin resolverse.

Con las respuestas y los resultados de las PoC, el siguiente paso es una propuesta concreta de cambios a `requirements.md`, que no se aplica hasta que la apruebes.
