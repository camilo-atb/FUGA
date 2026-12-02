# Revisión visual del logo, ícono y splash en el Motorola (D33)

Estado: **NOT VERIFIED ON DEVICE**. Todo está implementado y probado solo en el PC (1 dic 2026). Lo siguiente lo mira el propietario con un APK instalado por él.

- [ ] **Ícono en el launcher, forma de círculo.** El símbolo (punto de luz violeta y dos crestas verdes sobre fondo `#0E1B20`) se ve entero, centrado y con margen; nada queda cortado.
- [ ] **Ícono en la forma del tema del teléfono** (cuadrado redondeado, gota u otra). Igual: entero y con margen.
- [ ] **Ícono temático monocromo (Android 13+).** Con "Íconos temáticos" activado, el símbolo se tiñe de una sola tinta y se reconoce (punto y dos crestas).
- [ ] **Splash al abrir en frío.** Con la app cerrada del todo: fondo `#0E1B20`, símbolo centrado, sin texto, sin animación propia.
- [ ] **Transición al tema de la app.** Del splash a la primera pantalla (claro y oscuro) no aparece un parpadeo nuevo ni un fondo blanco. El parpadeo conocido al cambiar de idioma (F13) es otro tema.
- [ ] **Barra superior.** Sigue mostrando el texto "FUGA" en Figtree 600.
- [ ] **Notificaciones.** El ícono pequeño de la notificación no cambió (círculo simple); cambiarlo es opcional y lo decide el propietario.
- [ ] Si algo no gusta, solo cambian recursos (`app/src/main/res/drawable/ic_launcher_*.xml`, `ic_splash_symbol.xml`, `values/colors.xml`); no hay lógica implicada.
