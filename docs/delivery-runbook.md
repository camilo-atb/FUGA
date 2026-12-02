# Runbook de entrega de FUGA (29 nov 2026)

Fecha límite: **vie 4 dic 2026, 2:00 p. m. PT** (5:00 p. m. en Colombia, UTC-5; compruébalo con tu hora local). Entregar el **mié 2 o el jue 3 dic**.

Este documento ordena los 7 bloques de la entrega y dice quién hace cada paso. Los textos para pegar en Devpost y GitHub siguen en inglés en sus documentos: [docs/release-devpost-checklist.md](release-devpost-checklist.md) (notas de la Release, instrucciones para los jueces, formulario) y [docs/delivery-state.md](delivery-state.md) (limitaciones en inglés y español). Los comandos de firma están en [docs/release-signing.md](release-signing.md). No se repiten aquí los textos largos.

**Etiquetas de cada paso**

| Etiqueta | Significado |
|---|---|
| **[AGENTE, sin confirmación]** | El agente lo hace solo. Es solo lectura o edita documentos. |
| **[CONFIRMACIÓN DEL PROPIETARIO]** | El agente se detiene y espera un "sí" explícito en el chat antes de hacerlo. |
| **[SOLO EL PROPIETARIO]** | Lo hace el propietario con sus manos: contraseñas, publicar, subir, grabar. El agente no lo ejecuta ni escribe contraseñas. |

## Resumen (orden recomendado por días)

1. **Dom 29 y lun 30 nov:** código congelado y decisiones cerradas (D17, F4, canal antiguo, F13). Los APK sin firmar ya se revisaron en solo lectura. El propietario decide el tema final de la demo (bloque 6); el Demo Feed se adjunta (decidido el 1 dic). Las pruebas manuales que faltan (TalkBack no se hará) son opcionales.
2. **Mar 1 dic, mañana:** bloque 1, crear el keystore y las dos copias [SOLO EL PROPIETARIO]. Solicitar créditos de Kiro antes de las 12:00 p. m. PT solo si se quieren.
3. **Mar 1 dic:** bloque 2, construir y firmar los dos APK en la sesión del propietario, con nombres finales fuera del repositorio.
4. **Mar 1 dic:** bloque 3, verificación en solo lectura (firma, versiones, no debuggable, permisos sin INTERNET, SHA-256) [AGENTE, sin confirmación].
5. **Mar 1 dic, noche:** bloque 7, copia de solo lectura de la base y, con confirmación, instalación limpia del release firmado (borra todos los datos del teléfono).
6. **Mié 2 dic, mañana:** bloque 6, preparar los datos de la demo, grabar (menos de 3:00), subir a YouTube y verlo sin sesión.
7. **Mié 2 dic:** bloque 4, repositorio público y GitHub Release `v1.0.0` con los dos APK y los SHA-256, probado con la sesión cerrada.
8. **Mié 2 dic, tarde:** bloque 5, el agente rellena los marcadores del README y las notas con las URL y los hashes que dé el propietario; el propietario llena el borrador de Devpost.
9. **Jue 3 dic:** comprobar enlaces sin sesión y **enviar** el formulario; guardar la confirmación.
10. **Vie 4 dic:** solo emergencias, antes de las 2:00 p. m. PT. No cambiar código ni la Release después de enviar.

**Orden de ejecución real.** Los bloques llevan el número que les dio el propietario, pero el 7 (instalar el release limpio) va antes del 6 (grabar con la build que se publica), y el 5 va al final porque necesita las URL.

## Decisiones ya cerradas (29 nov 2026)

| Tema | Decisión |
|---|---|
| Desarrollo funcional | Congelado. Solo documentos desde aquí. |
| D17 y F4 | Cerradas por el propietario. |
| Canal antiguo `invitations` | Se conserva sin eliminar; sin migraciones ni cambios de canal. |
| F13, parpadeo al pasar de "Idioma del sistema" a un idioma concreto | Hallazgo aceptado (opción A). Queda en `docs/validation/final-device-round.md` y en `docs/delivery-state.md`. NO va en las limitaciones principales de Devpost, README ni Release. |
| Decisiones abiertas | D2, D10 y D12. Nada más se cierra. |
| TalkBack | El propietario decidió no hacerlo; sigue como limitación. |

**Decisiones pendientes del propietario antes de seguir** (anótalas aquí o en el chat):

- Adjuntar `fuga-demo-feed-0.1.0.apk` a la Release (opción A de `release-signing.md`): **`[x] sí`  `[ ] no`** (decidido por el propietario el 1 dic 2026).
- Tema final de la demo (claro u oscuro, paisaje): lo elige y documenta el propietario antes de grabar. **Tema elegido: ________________** (campo vacío a propósito).
- Nombre de la clave (`<ALIAS>`): **`fuga`** (solo el alias; la contraseña no se escribe en ningún archivo).

---

## Bloque 1. Keystore (crear la clave una sola vez) — HECHO el 1 dic 2026

Estado: el propietario creó el keystore `C:\Users\USER\.fuga-signing\fuga-release.jks`, alias `fuga`, con dos copias (una fuera del PC) y la contraseña en su gestor. No regenerar. Lo que sigue queda como referencia.

Todo es **[SOLO EL PROPIETARIO]**. El agente nunca ejecuta `keytool -genkeypair`, no pide ni escribe contraseñas. Texto completo y advertencias: `docs/release-signing.md`.

| Paso | Quién | Qué |
|---|---|---|
| 1.1 | [SOLO EL PROPIETARIO] | Guardar primero la contraseña en el gestor de contraseñas (y el alias junto al nombre del archivo). Crear la carpeta fuera del repositorio. |
| 1.2 | [SOLO EL PROPIETARIO] | Crear la clave. `keytool` pregunta las contraseñas; no las escribas en la línea de comandos. El nombre y la organización quedan dentro del certificado, que es público. |
| 1.3 | [SOLO EL PROPIETARIO] | Probar la clave con `keytool -list` y la contraseña guardada. Si falla, crearla de nuevo antes de firmar nada. |
| 1.4 | [SOLO EL PROPIETARIO] | Hacer **dos copias** en dos lugares distintos, fuera del repositorio: la de trabajo en `%USERPROFILE%\.fuga-signing\` y otra offline (disco o USB) o en un archivo cifrado. Nunca una copia sin cifrar en la nube. Las dos copias se hacen **antes** del primer APK firmado. |
| 1.5 | [SOLO EL PROPIETARIO] | Comprobar que Git no puede tomarlo (comandos abajo). |
| 1.6 | [AGENTE, sin confirmación] | Después de que el propietario avise: verificar en solo lectura que no hay ningún `.jks`, `.keystore` ni `.p12` en el repositorio ni en `git status`. |

```
New-Item -ItemType Directory -Force "$env:USERPROFILE\.fuga-signing" | Out-Null
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$env:USERPROFILE\.fuga-signing\fuga-release.jks" -alias <ALIAS> -keyalg RSA -keysize 4096 -validity 10000
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -keystore "$env:USERPROFILE\.fuga-signing\fuga-release.jks"
```

Comprobaciones de Git (desde la carpeta del repositorio):

```
git check-ignore -v fuga-release.jks      # debe imprimir la regla *.jks
git ls-files "*.jks" "*.keystore" "*.p12" # no debe imprimir nada
git status --short                        # no debe mostrar .jks ni signing.properties
```

Si pierdes el keystore o su contraseña no se puede publicar una actualización firmada con la misma clave (ver "If you lose the keystore" en `release-signing.md`).

---

## Bloque 2. APK firmados — HECHO el 1 dic 2026

Estado: el propietario construyó y firmó los dos APK en su sesión desde el commit `e278336` (su código es igual al de la build aprobada `0b93084`). Están en `C:\Users\USER\fuga-release\`, fuera del repositorio. El Demo Feed se adjuntará (decisión: sí). Lo que sigue queda como referencia.

Deja los archivos finales **fuera del árbol del repositorio**, por ejemplo en `%USERPROFILE%\fuga-release\`. No se versionan APK.

| Paso | Quién | Qué |
|---|---|---|
| 2.1 | [AGENTE, sin confirmación] | Confirmar que el árbol está limpio y anotar el commit desde el que se construye (`git rev-parse HEAD`, `git status --short`). Antes de construir, recordar que en la sesión de PowerShell del propietario existan las variables `FUGA_*` solo ahí. |
| 2.2 | [SOLO EL PROPIETARIO] | En **su** sesión de PowerShell: definir las variables `FUGA_*` y escribir las contraseñas en el aviso (`Read-Host -AsSecureString`). Construir `:app:assembleRelease :demo-feed:assembleRelease`. Copiar el APK de FUGA como `fuga-1.0.0.apk`. Cerrar la ventana al terminar (o `Remove-Item Env:FUGA_*`). |
| 2.3 | [CONFIRMACIÓN DEL PROPIETARIO] | Decidido el 1 dic 2026: **sí** se adjunta el Demo Feed (opción A). Si fuera no, se saltan 2.4 y las partes del Demo Feed de los bloques 3 a 6. |
| 2.4 | [SOLO EL PROPIETARIO] | Firmar el Demo Feed con el **mismo** keystore: `zipalign -c -v 4` (solo comprobar), luego `apksigner sign`, que pide la contraseña en su propio aviso. Salida: `fuga-demo-feed-0.1.0.apk`. |
| 2.5 | [AGENTE, sin confirmación] | Preparar y dejar escritos los comandos (abajo). Si el propietario lo pide, ejecutar solo los de solo lectura del bloque 3 sobre los archivos finales. El agente no escribe contraseñas ni firma. |

Comandos para el propietario (la contraseña se escribe en el aviso, no en la línea):

```
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:FUGA_KEYSTORE_FILE = "$env:USERPROFILE\.fuga-signing\fuga-release.jks"
$env:FUGA_KEY_ALIAS = "<ALIAS>"
$s = Read-Host "Keystore password" -AsSecureString
$env:FUGA_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
$s = Read-Host "Key password" -AsSecureString
$env:FUGA_KEY_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
.\gradlew.bat :app:assembleRelease :demo-feed:assembleRelease
New-Item -ItemType Directory -Force "$env:USERPROFILE\fuga-release" | Out-Null
Copy-Item "app\build\outputs\apk\release\app-release.apk" "$env:USERPROFILE\fuga-release\fuga-1.0.0.apk"
# Demo Feed (misma clave, opción A):
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\37.0.0"
$in = "demo-feed\build\outputs\apk\release\demo-feed-release-unsigned.apk"
& "$bt\zipalign.exe" -c -v 4 $in
& "$bt\apksigner.bat" sign --ks "$env:USERPROFILE\.fuga-signing\fuga-release.jks" --ks-key-alias "<ALIAS>" --out "$env:USERPROFILE\fuga-release\fuga-demo-feed-0.1.0.apk" $in
Remove-Item Env:FUGA_KEYSTORE_FILE, Env:FUGA_KEY_ALIAS, Env:FUGA_KEYSTORE_PASSWORD, Env:FUGA_KEY_PASSWORD
```

Si `zipalign -c` dijera que no está alineado, alinear **antes** de firmar (ver `release-signing.md`). El pre-check del 29 nov dio `Verification successful` para el APK sin firmar del Demo Feed.

---

## Bloque 3. Verificación (solo lectura) — HECHO el 1 dic 2026

Todo **[AGENTE, sin confirmación]**: solo lee los dos archivos finales. La tabla lleva los valores reales de la verificación del 1 dic 2026 (`apksigner` y `aapt2` de build-tools 37.0.0). El `.idsig` que generó `apksigner` (firma v4) no se incluye en la Release. Valores de referencia del pre-check de los APK **sin firmar** (29 nov 2026) en `docs/release-signing.md`.

```
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\37.0.0"
$d = "$env:USERPROFILE\fuga-release"
foreach ($f in "fuga-1.0.0.apk", "fuga-demo-feed-0.1.0.apk") {
  "=== $f"
  & "$bt\apksigner.bat" verify --print-certs -v "$d\$f"
  & "$bt\aapt2.exe" dump badging "$d\$f" | Select-String "^package:|versionName|sdkVersion|targetSdk|debuggable"
  & "$bt\aapt2.exe" dump permissions "$d\$f"
  & "$bt\aapt2.exe" dump permissions "$d\$f" | Select-String "INTERNET"   # no debe imprimir nada
  (Get-FileHash "$d\$f" -Algorithm SHA256).Hash
}
```

| Comprobación | Esperado | `fuga-1.0.0.apk` (real) | `fuga-demo-feed-0.1.0.apk` (real) |
|---|---|---|---|
| Un solo firmante, sin errores (`apksigner verify`) | Sí | Sí, 1 firmante, esquema v2 | Sí, 1 firmante, esquema v3 |
| Certificado SHA-256 del firmante | Igual en los dos archivos | `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a` | `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a` (igual) |
| Paquete | `com.fuga.app` / `com.fuga.demofeed` | `com.fuga.app` | `com.fuga.demofeed` |
| versionName / versionCode | `1.0.0` / `1` y `0.1.0` / `1` | `1.0.0` / `1` | `0.1.0` / `1` |
| minSdk / targetSdk | 29 / 36 | 29 / 36 | 29 / 36 |
| `application-debuggable` | Ausente (no imprime nada) | Ausente | Ausente |
| Permisos de FUGA | Exactamente: `android.permission.PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, y `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declarado y usado) | Coincide exactamente con la lista | n/a |
| Permisos del Demo Feed | Exactamente: `com.fuga.demofeed.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declarado y usado) | n/a | Coincide: solo ese permiso interno |
| `android.permission.INTERNET` | Ninguno (0 coincidencias) | 0 | 0 |
| SHA-256 del archivo (`Get-FileHash`) | Se anota; es el que va a las notas de la Release | `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4` | `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17` |

Notas: el Demo Feed no tiene icono propio (`icon=''`) y mostrará el icono por defecto de Android. El certificado contiene el nombre del propietario (CN/OU/O) y L/ST = Bogotá, C=CO; el propietario aceptó que sea público.

Si algo no coincide, el agente se detiene y lo informa; no reconstruye ni toca código. Si se vuelve a construir, el hash cambia: se calcula de nuevo.

---

## Bloque 4. GitHub Release y repositorio público

**Estado (1 dic 2026): PENDIENTE de confirmación del propietario.** El tag `v1.0.0` y la Release NO se han creado ni subido, y el repositorio sigue privado. Los adjuntos serán **solo los dos `.apk`** (`fuga-1.0.0.apk` y `fuga-demo-feed-0.1.0.apk`); el `fuga-demo-feed-0.1.0.apk.idsig` (firma v4) NO se adjunta (decisión del propietario). En 4.1 el commit de build es `e278336`.

| Paso | Quién | Qué |
|---|---|---|
| 4.1 | [AGENTE, sin confirmación] | Comprobar que el código no cambió desde el commit del que se construyeron los APK: `git diff <commit_de_build> HEAD --stat -- app domain demo-feed build.gradle.kts settings.gradle.kts gradle` debe salir vacío. Escribir el archivo de notas de la Release fuera del repositorio, a partir de `docs/release-devpost-checklist.md` (sección 3), con los dos SHA-256 reales. |
| 4.2 | [SOLO EL PROPIETARIO] | Hacer el repositorio público: GitHub > Settings > General > Danger Zone > Change visibility. Después abrir la URL con la sesión cerrada y comprobar que About muestra "Apache-2.0" y que `/.kiro` se ve en la raíz. |
| 4.3 | [CONFIRMACIÓN DEL PROPIETARIO] | Crear y subir la etiqueta `v1.0.0` sobre el commit final. El agente redacta los comandos y no los ejecuta sin un "sí" explícito. |
| 4.4 | [CONFIRMACIÓN DEL PROPIETARIO] (o [SOLO EL PROPIETARIO] si usa la web) | Crear la Release: título "FUGA 1.0.0", notas del archivo, adjuntos `fuga-1.0.0.apk` y, si se aprobó, `fuga-demo-feed-0.1.0.apk`, ambos SHA-256 en las notas. |
| 4.5 | [SOLO EL PROPIETARIO] | Probar con una ventana privada (sesión cerrada): la página de la Release abre, las dos descargas funcionan y el hash descargado coincide con el de las notas. |

Comandos redactados (no se ejecutan sin "sí"; `gh` puede no estar instalado, y en ese caso se usa la web de GitHub, Releases > Draft a new release):

```
git tag -a v1.0.0 -m "FUGA 1.0.0"
git push origin v1.0.0
gh release create v1.0.0 "$env:USERPROFILE\fuga-release\fuga-1.0.0.apk" "$env:USERPROFILE\fuga-release\fuga-demo-feed-0.1.0.apk" --title "FUGA 1.0.0" --notes-file "$env:USERPROFILE\fuga-release\release-notes.md"
```

La etiqueta `v1.0.0` debe coincidir con `versionName` `1.0.0`. Las notas se pegan de `docs/release-devpost-checklist.md` (sección 3, "Release notes"); en ellas las limitaciones **no** incluyen el parpadeo del idioma (F13). La URL esperada de la Release es `https://github.com/camilo-atb/FUGA/releases/tag/v1.0.0` (confírmala con la real). Los commits locales de documentos los puede hacer el agente; el **push** a un repositorio público es [CONFIRMACIÓN DEL PROPIETARIO].

---

## Bloque 5. README, instrucciones y notas de Devpost

Marcadores que quedan hoy y quién los rellena:

| Marcador | Dónde | Quién lo da | Quién lo escribe |
|---|---|---|---|
| `[RELEASE_URL]` | `README.md` (arriba y en "Install the APK"; quitar también "not published yet") | [SOLO EL PROPIETARIO] da la URL | [AGENTE, sin confirmación] edita; push [CONFIRMACIÓN DEL PROPIETARIO] |
| `[VIDEO_URL]` | `README.md` (arriba) | [SOLO EL PROPIETARIO] da la URL de YouTube | [AGENTE, sin confirmación] edita |
| `[CONFIRM: ...]` del Demo Feed | `README.md` ("Install the APK") | [CONFIRMACIÓN DEL PROPIETARIO] decide adjuntar sí o no | [AGENTE, sin confirmación]: quita el marcador; si es "no", quita también las líneas del Demo Feed de README, notas e instrucciones |
| `[SHA256_FUGA]`, `[SHA256_DEMO_FEED]` | Notas de la Release y `docs/release-devpost-checklist.md` | [AGENTE, sin confirmación] los calcula en el bloque 3 | [AGENTE, sin confirmación] |

Lista del formulario de Devpost (el propietario lo llena y lo envía; el agente prepara los textos, que están en `docs/release-devpost-checklist.md`, sección 5):

- [ ] Nombre y eslogan: FUGA, "Return to what matters." [SOLO EL PROPIETARIO]
- [ ] Categoría Frankenstein [SOLO EL PROPIETARIO]
- [ ] Descripción de funciones, sin afirmar que FUGA mejora la atención [AGENTE escribe el texto, el propietario lo pega]
- [ ] Uso de Kiro, solo lo realmente usado (`docs/kiro-usage.md`) [AGENTE escribe, el propietario pega]
- [ ] URL del repositorio público y de la Release [SOLO EL PROPIETARIO]
- [ ] Instrucciones para los jueces (funcionan sin etiqueta NFC) [AGENTE escribe, el propietario pega]
- [ ] URL del vídeo de YouTube, menos de 3:00 [SOLO EL PROPIETARIO]
- [ ] Limitaciones: el bloque en inglés de `docs/delivery-state.md`, **sin** el parpadeo del idioma [AGENTE escribe]
- [ ] Bonos (blog, `#KiroweenHackathon26`, Best Demo) [SOLO EL PROPIETARIO]
- [ ] Campos que dependen de la página del hackathon (límite de descripción, formatos de imagen, equipo): **confirmar en la página** https://kiroween.devpost.com/rules
- [ ] Enviar y guardar la confirmación [SOLO EL PROPIETARIO]

---

## Bloque 6. Vídeo

Guion y plano B (sin etiqueta): `docs/demo-video-script.md`. Máximo 3:00 (objetivo 2:40), público en YouTube, en inglés o con subtítulos en inglés.

**Datos necesarios en el teléfono antes de grabar** (se preparan en la app, sin tocar la base):

| Dato | Detalle |
|---|---|
| 1 Intención creíble | Una frase corta y neutra, sin texto privado (por ejemplo, "Read a few pages"). Solo una activa. |
| 1 Espacio con etiqueta | La etiqueta ya registrada y vinculada a esa Intención. |
| Demo Feed observada | Solo `com.fuga.demofeed` en Apps observadas, para que no salga ninguna marca de terceros. |
| Demo activado | Con el aviso visible; reiniciar los límites de Demo si se agotó el tope. |
| Detección en marcha | Chip "Detección activa" en Inicio, uso de acceso y notificaciones concedidos. |
| Teléfono | Batería por encima del 60 % o cargador, NFC encendido, No molestar APAGADO (con No molestar la Invitación no asoma); para evitar notificaciones de otras apps, silenciarlas o pausarlas desde Ajustes de Android antes de grabar, o limpiar la barra; barra de notificaciones vacía salvo FUGA, idioma inglés, brillo fijo. |

**Tema final de la demo: ________________** (lo elige y documenta el propietario antes de grabar; el agente no lo decide).

| Paso | Quién |
|---|---|
| 6.1 Elegir y anotar el tema (arriba) | [SOLO EL PROPIETARIO] |
| 6.2 Prueba en seco con cronómetro; revisar la pantalla de Historial con una Llegada con Rato (no se revisó en pantalla) | [SOLO EL PROPIETARIO] |
| 6.3 Grabar con la build firmada ya instalada (bloque 7), sin marcas de terceros ni música con derechos, menos de 3:00 | [SOLO EL PROPIETARIO] |
| 6.4 Revisar el vídeo en el PC: ningún nombre, logo ni notificación ajena, ningún texto privado, sin número de serie ni contraseñas | [SOLO EL PROPIETARIO] |
| 6.5 Subir como Público a YouTube con subtítulos en inglés y verlo con la sesión cerrada; confirmar que dura menos de 3:00 | [SOLO EL PROPIETARIO] |
| 6.6 Si hay que extraer el vídeo con `adb pull` | [CONFIRMACIÓN DEL PROPIETARIO] (toca el teléfono) |

**Cómo dejar el teléfono después de grabar:** apagar Demo, detener la detección, dejar No molestar como estaba, volver el NFC, el brillo y la rotación a como estaban, y borrar los registros de Demo del Historial solo si el propietario lo aprueba (bloque 7). Anotar el estado final.

---

## Bloque 7. Limpieza de datos de demo e instalación del release

**Estado (1 dic 2026): la instalación limpia del release firmado sigue PENDIENTE y NO está autorizada.** Decisión del propietario: no desinstalar FUGA ni borrar datos por ahora. No se hace la copia 7.1 ni se desinstala nada hasta un "sí" explícito. Instalar el release firmado exige desinstalar el debug y borra todos los datos del teléfono.

Detalle y advertencias: [docs/demo-data-cleanup.md](demo-data-cleanup.md). Orden: primero la copia, después cualquier borrado o desinstalación.

| Paso | Quién | Qué |
|---|---|---|
| 7.1 | [AGENTE con confirmación] | **Copia de solo lectura** previa de la base y del DataStore con `adb exec-out run-as ... cat` hacia `%USERPROFILE%\fuga-backup\` (fuera del repositorio; contiene tu texto, no se versiona). Toca el teléfono por adb, así que primero espera un "sí" explícito. Solo funciona con la build **debug**: debe hacerse antes de instalar el release. Comprobar que ningún archivo mide 0 bytes. |
| 7.2 | [CONFIRMACIÓN DEL PROPIETARIO] | Decidir: conservar la Intención y el Espacio actuales o reemplazarlos por unos neutros para el vídeo. |
| 7.3 | [CONFIRMACIÓN DEL PROPIETARIO] | **Opción 1:** borrar el Historial desde la app (no borra Intenciones, Espacios ni los límites; no borra un Rato activo, que se termina antes). Reiniciar los límites de Demo. |
| 7.4 | [CONFIRMACIÓN DEL PROPIETARIO] | **Opción 2, instalación limpia del release firmado.** El APK firmado con una clave nueva **no se puede instalar sobre el debug** (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`): hay que desinstalar `com.fuga.app`, y **eso borra TODOS los datos de FUGA** (Intenciones, Espacios, Ratos, Historial, ajustes y límites). Las etiquetas NFC conservan su token y hay que registrarlas de nuevo como Espacios. Tampoco se recupera nada desde la copia 7.1 (FUGA no tiene importación). Lo mismo para `com.fuga.demofeed` debug (no guarda datos). El agente no desinstala ni instala por su cuenta. |
| 7.5 | [SOLO EL PROPIETARIO] | Repetir los pasos del primer arranque (acceso de uso, notificaciones; batería y NFC son opcionales), escribir la Intención neutra y registrar la etiqueta. |
| 7.6 | [SOLO EL PROPIETARIO] | Recorrer una vez el release firmado: primer arranque, Intención, detección, Demo. |

Si el propietario prefiere conservar los datos y grabar con la build debug, puede hacerlo (opción (a) de `release-signing.md`), pero entonces el APK de la Release firmado no se habrá probado en el teléfono; recomendado: probar el release firmado al menos una vez.

---

## Lo que el agente NO hará sin un sí explícito

- Tocar el teléfono: cualquier `adb`, instalar, desinstalar, `pm clear`, copiar archivos, cambiar ajustes o grabar la pantalla (incluida la copia de solo lectura del paso 7.1).
- Borrar datos: Historial, Espacios, Intenciones, límites, archivos de scratch o respaldos.
- Crear un keystore, pedir, ver o escribir contraseñas, definir variables `FUGA_*` con contraseñas, o firmar un APK.
- Crear o subir la etiqueta `v1.0.0`, crear la Release, subir o reemplazar adjuntos.
- Hacer público el repositorio, publicar o enviar el formulario de Devpost, subir el vídeo.
- Hacer `git push` hacia un repositorio público ni cambiar el historial de Git (rebase, amend, force push).
- Modificar código, Gradle, manifiestos o recursos (el desarrollo funcional está congelado).
- Cerrar decisiones abiertas (D2, D10 y D12) o añadir el parpadeo del idioma (F13) a las limitaciones principales.
- Ejecutar `gradlew --stop` ni cambiar la configuración global de Git o de Gradle.
- Commitear `scratch\`, `.validation-scratch\`, `assets\`, APK, bases de datos o keystores.
