<p align="center">
  <img src="composeApp/icons/aoimelody.png" alt="Icono de AoiMelody" width="128">
</p>

<h1 align="center">AoiMelody · 青い旋律</h1>

<p align="center">
  Reproductor de música local para Windows con estética J-pop,<br>
  letras sincronizadas, logros y una mascota pixel art que te acompaña.
</p>

<p align="center">
  <img src="docs/reproduciendo.png" alt="Pantalla «Reproduciendo» con un vinilo y el visualizador" width="49%">
  <img src="docs/logros.png" alt="Pantalla de logros con la mascota, las misiones diarias y los rangos" width="49%">
</p>

## Características

**Música**
- Biblioteca por canciones, álbumes, artistas, géneros y carpetas, con playlists, favoritas y valoraciones.
- Reproduce MP3, FLAC, OGG, WAV, M4A/AAC, ALAC, Opus, WMA, APE, WavPack y más. No hay que instalar códecs.
- Ecualizador de 10 bandas con preajustes, velocidad de reproducción y temporizador de apagado.
- Teclas multimedia de Windows.
- Modo Gaming: una barra pequeña encima del juego, con todos los controles al pasar el ratón y atajos globales. En juegos a pantalla completa exclusiva la barra no se ve, pero los atajos funcionan.
- Discord: enseña en tu perfil la canción que suena, con portada, progreso y enlaces. Viene desactivado; se activa en Ajustes y necesita Discord de escritorio.
- Ayuda y soporte: desde Ajustes puedes contar un problema, un error, una recomendación o un reclamo en [GitHub](https://github.com/NamiDev-79/AoiMelody-Desktop/issues).
- Descargas con [yt-dlp](https://github.com/yt-dlp/yt-dlp), que se instala desde la propia app.

**Letras**
- Sincronizadas, desde el archivo, un `.lrc` o internet.
- Lectura en kana y romaji para canciones en japonés, sin conexión.
- Traducción de las letras.

**Personalización**
- 9 temas, color de acento, fondos de acuarela o imagen propia, y ajustes de esquinas, tarjetas y navegación.
- 6 plantillas para «Reproduciendo» y 8 visualizadores.
- 7 mini reproductores: Clásico, Cápsula, Espectro, Vinilo, Polaroid, Karaoke y Burbuja.

**Progreso**
- 46 logros, misiones diarias, rachas y niveles.
- Estadísticas de escucha y resúmenes mensuales y anuales.
- Mascotas que evolucionan, bailan y duermen, con 24 accesorios desbloqueables. También puedes importar los tuyos.

<p align="center">
  <img src="tools/pixelart/hoja.png" alt="Todos los dibujos pixel art de logros, rangos y accesorios" width="80%">
</p>

## Instalación

1. Descarga `AoiMelody-x.y.z.exe` desde [Releases](https://github.com/NamiDev-79/AoiMelody-Desktop/releases).
2. Ejecútalo y sigue el asistente. Java y FFmpeg van incluidos.
3. Abre AoiMelody y elige la carpeta donde tienes tu música.

Requiere Windows de 64 bits. La búsqueda de portadas usa Microsoft Edge WebView2, que Windows 11 ya incluye.

> El instalador no está firmado, así que Windows puede mostrar «Windows protegió su PC». Pulsa **Más información** y luego **Ejecutar de todas formas**.

## Atajos de teclado

| Tecla | Acción |
|---|---|
| `Espacio` | Reproducir o pausar |
| `←` / `→` | Retroceder o avanzar 5 segundos |
| `Ctrl` + `←` / `→` | Canción anterior o siguiente |
| `Ctrl` + `↑` / `↓` | Subir o bajar el volumen |
| `Ctrl` + `S` / `R` | Aleatorio / repetición |
| `Ctrl` + `D` | Marcar como favorita |
| `Ctrl` + `L` / `Q` | Letras / cola |
| `Ctrl` + `E` | Ecualizador |
| `Ctrl` + `M` | Mini reproductor |
| `Ctrl` + `G` | Modo Gaming |
| `Ctrl` + `F` | Buscar |
| `Ctrl` + `O` | Añadir archivos |
| `Ctrl` + `Mayús` + `N` | Nueva playlist |
| `F11` | Pantalla «Reproduciendo» |

En el modo Gaming, también con el juego delante:

| Atajo | Acción |
|---|---|
| `Ctrl` + `Alt` + `Espacio` | Reproducir o pausar |
| `Ctrl` + `Alt` + `←` / `→` | Canción anterior o siguiente |
| `Ctrl` + `Alt` + `↑` / `↓` | Subir o bajar el volumen |
| `Ctrl` + `Alt` + `H` | Mostrar u ocultar la barra |

## Mascotas y accesorios propios

Se importan desde la sección **Mascota**.

- **Mascota:** una carpeta con `mascota.json` y una hoja PNG por etapa (8 columnas, fotogramas de 96×96 px, 8 fps), o un GIF, WebP o APNG animado de hasta 96×96 px.
- **Accesorio:** un PNG de hasta 128×128 px con fondo transparente, o una carpeta con `accesorio.json`. El botón **Ver formato** muestra los detalles.

## Datos y privacidad

La biblioteca, las estadísticas y los ajustes se guardan en tu equipo, en `%APPDATA%\AoiMelody`. No hace falta ninguna cuenta.

La app se conecta a internet para:
- **Letras:** envía el título y el artista a LRCLIB o lyrics.ovh. La búsqueda automática viene activada.
- **Traducción:** envía la letra a Google Translate o MyMemory cuando la usas.
- **Portadas y descargas:** abre los sitios que elijas y descarga yt-dlp desde GitHub.

Descarga solo contenido que tengas derecho a usar.

## Desarrollo

Hecho con Kotlin Multiplatform y Compose Desktop. Necesitas Windows y JDK 21.

```powershell
git clone https://github.com/NamiDev-79/AoiMelody-Desktop.git
cd AoiMelody-Desktop
.\gradlew.bat :composeApp:run
```

| Comando | Resultado |
|---|---|
| `.\gradlew.bat :composeApp:desktopTest` | Ejecuta los tests |
| `.\gradlew.bat :composeApp:packageExe` | Crea el instalador en `composeApp/build/compose/binaries/main/exe` |
| `python tools/pixelart/generar.py` | Regenera los dibujos de logros y accesorios (requiere Pillow) |

Usa una ruta sin acentos ni eñes, porque la compilación puede fallar. Si Gradle muestra «Unable to establish loopback connection», arranca la app con `ejecutar.bat`.

```text
composeApp/src/commonMain    Interfaz y lógica
composeApp/src/desktopMain   Audio, integración con Windows y recursos
composeApp/src/desktopTest   Tests
tools/                       Generadores de pixel art y puente con Windows
aoimelody-design-system/     Logotipos, iconos y tipografías
```

## Créditos

[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) · [FFmpeg](https://ffmpeg.org) mediante [JavaCV](https://github.com/bytedeco/javacv) · [jaudiotagger](https://bitbucket.org/ijabz/jaudiotagger) · [Kuromoji](https://github.com/atilika/kuromoji) · [yt-dlp](https://github.com/yt-dlp/yt-dlp) · [LRCLIB](https://lrclib.net)

Tipografías: Oxygen, Kaisei Decol, Stick y Dancing Script.
