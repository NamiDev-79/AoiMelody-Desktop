Usa AoiMelody como sistema por defecto: la app es 100% personalizable, así que estos valores son el punto de partida y se sustituyen por tokens, no por valores sueltos. Todo texto de interfaz en español o inglés va en Oxygen; todo texto en japonés va en Kaisei Decol.

Esencia y voz
Elegante sin ser ostentoso: pocos colores, un acento, y profundidad sutil. Las superficies son planas por defecto; el vidrio translúcido y los degradados suaves se reservan para lo que flota o presenta (mini reproductor, pantalla de reproducción, héroes). Un reproductor se usa horas: la marca se nota en los detalles, no en adornos.
Inspirada en el J-pop y la cultura japonesa con sobriedad: el kanji 青 (ao, azul) es la firma de la marca; no se usan motivos decorativos (sakura, olas, notas, destellos).
Escribe en español tuteando, frases cortas y verbos directos: "Reproducir", "Tu semana en música", "Subiste al nivel 12". Sin signos de exclamación ni emojis. Los textos en inglés siguen el mismo tono.
El japonés acompaña, no sustituye: títulos de pista y subetiquetas como 再生時間 o レベル van en Kaisei Decol junto al texto en español; nunca traduzcas nombres de pistas o artistas.
Casing: oraciones normales (solo la primera palabra en mayúscula) en botones, títulos y etiquetas. El nombre se escribe siempre AoiMelody, junto y con dos mayúsculas.
Logo
El isotipo es 青 en Stick con aoi entre unos audífonos simplificados (silueta de un solo color en ink) y cinco barras de sonido bajo el kanji. Ver el componente Logo y los grupos de assets.
Sobre surface claro usar los archivos -light; sobre oscuro, los -dark. No recolorear: el kanji y las barras son siempre #03A9F4.
Para 16 a 47px de alto usar isotipo-compact. Para app icon usar app-icon-light o app-icon-dark sin máscara propia.
El nombre AoiMelody se compone en Dancing Script Bold con "Aoi" en azul. En texto vivo (no en los archivos del logo) usar aoi-ink para "Aoi" sobre fondos claros.
El logo siempre es plano: sin degradados, transparencias, sombras, notas ni destellos (se debe leer a 16px). Prohibido también el color complementario sobre 青 y las esquinas muy redondeadas en el contenedor del icono (la máscara de la plataforma decide).
Color
La marca son tres colores: aoi #03A9F4 (acento), night #0A0F2C y paper #F3F6FF. El resto de tokens derivan de ellos para que el diseño funcione en claro y oscuro.

Fondo de pantalla: surface. Tarjetas y mini reproductor: surface-raised. Campos y pistas de progreso: surface-sunken. Texto: ink; secundario: ink-muted.
aoi es un relleno, no un color de texto sobre claro (2.5:1). Para texto, enlaces, progreso y selección usa aoi-ink; sobre aoi escribe con on-aoi.
Divisores con line; bordes de controles con line-strong. Foco: anillo de 2px focus con 2px de separación.
No hay color complementario ni de estado en la marca: los errores y avisos se comunican con texto y un icono de trazo en ink.
Degradados: suaves y solo entre colores análogos, aoi-cyan > aoi > aoi-azure (gradient-aoi) o los tintes gradient-tint-light y gradient-tint-dark. Sin degradados de tonos distantes ni brillos o destellos.
Vidrio y transparencia: glass-fill con glass-border y blur-glass (componente Glass) en superficies flotantes sobre degradado o carátula. Dentro del vidrio, texto siempre en ink. Texto, progreso, selección y foco no llevan degradado ni transparencia: usa aoi-ink plano.
La profundidad se completa con surface-raised, line y shadow-1/shadow-2.
Cada par de texto cumple 4.5:1 en claro y en oscuro; los bordes y marcas con significado, 3:1.
Tipografía
script (Dancing Script): solo el nombre AoiMelody. Estilo wordmark.
jp (Kaisei Decol): todo texto japonés. Pesos Regular, Medium y Bold. Estilos ja-title, ja-heading, ja-body, ja-caption.
sans (Oxygen): todo el texto de interfaz en español e inglés. Pesos Light (caption), Regular (body) y Bold (title, label, stat). Estilos title-lg, title, body, body-strong, label, caption, stat.
glyph (Stick): únicamente el kanji 青 como gráfico (carátula vacía, logo). No para texto corrido.
Cifras de duración y XP con font-variant-numeric: tabular-nums. Todas las fuentes se cargan de Google Fonts; los pesos se pueden variar dentro de lo que cada familia ofrece.
Forma, espacio y profundidad
Espaciado en pasos de 4px (space-1 a space-8). Márgenes de pantalla móvil space-4; escritorio space-8.
Radios pequeños: radius-sm 4px, radius-md 8px (botones, campos), radius-lg 12px (tarjetas, mini reproductor), radius-full solo para chips, barras de progreso y barras de sonido. No usar radios mayores en contenedores.
Superficies planas con contorno line de 1px; shadow-2 y el vidrio solo para lo que flota (mini reproductor, menús, hojas).
Movimiento: transiciones de 150ms de opacidad y color; sin rebotes ni animaciones decorativas.
Iconografía
Iconos de trazo de 1.8px en rejilla de 20px, extremos y uniones redondeados, un solo color (currentColor inline: ink-muted en reposo, aoi-ink activo). Controles de reproducción rellenos.
Sin emojis, sin iconos bicolores, sin ilustraciones decorativas. Si falta un icono, dibújalo con las mismas reglas.
Multiplataforma y personalización
Los mismos tokens sirven a móvil, tableta y escritorio de código abierto; solo cambia la escala de espaciado y la navegación.
Los valores de este sistema son el tema por defecto. Un tema personalizado debe redefinir los tokens de color con los mismos nombres y mantener 4.5:1 en texto y 3:1 en bordes; el logo por defecto se reemplaza solo si el usuario lo elige.