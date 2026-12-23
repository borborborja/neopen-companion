<p align="center">
  <img src="assets/icono.svg" width="112" alt="neopen" />
</p>

<h1 align="center">neopen · Android</h1>

<p align="center">
  App Android para el <b>Neo smartpen</b>: captura tu escritura por Bluetooth y guárdala en el móvil o sincronízala con un servidor <a href="https://github.com/borborborja/neopen">neopen</a>.
</p>

<p align="center">
  <a href="README.md">English</a> · <b>Español</b> · <a href="README.ca.md">Català</a>
</p>

> ⚠️ **Pensado para Neo smartpen que expongan el protocolo Bluetooth Ncode compatible.**

## Qué es

La contraparte Android de [**neopen**](https://github.com/borborborja/neopen). Conecta con el Neo smartpen por **Bluetooth LE**, capta tu escritura (en vivo y desde la memoria offline del boli) y puede:

- **Modo servidor** — sube las páginas a tu servidor neopen, que las archiva en cuadernos y lo mantiene todo sincronizado; o
- **Modo local** — lo guarda todo **en el móvil**, sin servidor. Puedes vincular un servidor más tarde sin perder nada.

Cuadernos, bandeja, transcripción (con conexión), detección de trazos superpuestos y finalizar páginas funcionan en el dispositivo, igual que en la web.

<p align="center">
  <img src="assets/screenshots/recent.png" width="270" alt="Últimas ediciones en Android" />
  <img src="assets/screenshots/share.png" width="270" alt="Compartir una hoja desde Android" />
</p>

## Funciones

- 🖊️ **Captura BLE** de Neo smartpen — en vivo y volcando la memoria offline del boli.
- 📴 **Modo local** (sin servidor) o **modo servidor** (sync con neopen).
- 🗂️ **Cuadernos y bandeja** en el dispositivo, organiza y etiqueta.
- Pulsa **Compartir** en la lista o en el visor y elige PDF, PNG, SVG o solo texto. El menú del cuaderno permite compartir todas sus hojas en un PDF.
- Busca por nombre, texto o etiqueta y amplía una hoja con dos toques.
- ⚠️ **Detección de trazos superpuestos** con corte por línea de tiempo, y **finalizar hoja** (sellada de forma permanente al reescribir la misma página Ncode).
- 🔤 Corrige una transcripción sin conexión. En modo completo se sincroniza al recuperar la conexión.
- 🔔 **Servicio en segundo plano** opcional para mantener el boli conectado.
- 🔒 Contraseña del servidor **cifrada en reposo** (Android Keystore) y excluida del backup en la nube.
- 🌍 Traducida (16 idiomas) con temas claro/oscuro.

## Compilar

1. Abre el proyecto en **Android Studio** (o compila por CLI con **JDK 17**).
2. `minSdk 26`, `targetSdk 34`. Hace falta un **dispositivo físico** con BLE (el emulador no tiene Bluetooth).
3. La app pide acceso al Bluetooth al conectar el boli y solicita las notificaciones al activar los controles que las usan.

```bash
JAVA_HOME=/ruta/al/jdk-17 ./gradlew :neopen:assembleDebug
```

### APK (GitHub Actions)

La CI compila `neopen.apk` con R8 en cada PR y al actualizar `main`. El APK mantiene la firma de las versiones anteriores de GitHub.

- **Artifact**: pestaña *Actions* → run → artefacto APK.
- **Release**: al subir un tag `vX.Y.Z`, el APK se adjunta a la release de GitHub.

## Aviso legal

Esta app es un proyecto independiente y comunitario. **No está afiliado, autorizado, respaldado ni patrocinado por NeoLAB Convergence Inc.** «Neo smartpen», «Ncode», «N-code» y los nombres y logotipos relacionados son marcas de NeoLAB Convergence Inc. y de sus respectivos titulares, usados aquí solo para describir compatibilidad.

Las constantes del protocolo BLE se reconstruyeron a partir del SDK GPL-3.0 de NeoLAB (no hay código copiado, solo valores del protocolo). El software se ofrece **«tal cual», sin ninguna garantía**, en la medida permitida por la ley.

## Licencia

[GPL-3.0](LICENSE).
