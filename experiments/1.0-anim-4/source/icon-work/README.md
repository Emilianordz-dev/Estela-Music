# Icono "Estela" - diseño desde cero

## Concepto elegido
**"Estela de luz que nace de una onda de audio"**: una onda sonora (sinusoidal) que se
disipa hacia la izquierda como una estela luminosa, terminando en una cabeza brillante a la
derecha que representa el frente de la musica en movimiento.

Se exploraron tres conceptos:
1. Onda sonora que se convierte en estela/cometa (elegido): la onda comunica musica y su
   desvanecimiento comunica "estela"; la cabeza brillante es el punto de avance.
2. Trazo luminoso que nace de una nota/onda: descartado por acercarse al cliché de la
   nota musical (evitado expresamente).
3. Espiral de luz que se disipa: descartado porque a 48 px la espiral pierde legibilidad y
   se confunde con un remolino generico.

El elegido equilibra musica (onda) + rastro de luz (estela) sin texto ni simbolos genericos.

## Por que encaja con "Estela"
"Estela" es la huella luminosa que deja algo al moverse. La cola se desvanece (estela) y la
cabeza avanza (la musica en reproduccion). El lema "Tu musica deja estela" se traduce
literalmente: el sonido (onda) deja un rastro de luz (violeta/lavanda).

## Paleta usada (max. 3 colores)
- Fondo: #1D1228 (violeta profundo nocturno)
- Estela / halo: #CDB2FF (luz lavanda)
- Cabeza brillante: #EFE5FF (luz viva)

El desvanecimiento se logra con opacidad decreciente, no con colores nuevos.

## Zona segura adaptativa (v2)
Viewport 108x108. El arte se mantiene dentro de la zona segura central de 66x66
(coordenadas 21..87 en ambos ejes), ahora llenando la silueta:
- Onda: x 22..70, y 30..78 (amplitud 24 px), trazo taper 3->11 px.
- Halo: centro (74,54), radio 13 -> 61..87.
- Cabeza: centro (74,54), radio 9 -> 65..83.
Nada toca los bordes (halo llega a 87 en el limite seguro); la silueta se mantiene en iconos redondos y squircle.

## Archivos
- master/estela-icon.svg (512x512, viewBox 108x108, escalable)
- android/drawable/ic_launcher_foreground.xml (VectorDrawable, viewport 108x108)
- android/values/ic_launcher_colors.xml (color de fondo adaptativo)
- android/mipmap-anydpi-v26/ic_launcher.xml y ic_launcher_round.xml (adaptive)
- android/mipmap-*/ic_launcher.png y ic_launcher_round.png (48/72/96/144/192)
- previews/estela-48.png, estela-192.png, estela-512.png, preview-sheet.png

## Instrucciones de integracion (para el agente padre)
1. Copiar `android/drawable/ic_launcher_foreground.xml` a `app/src/main/res/drawable/`.
2. Copiar `android/values/ic_launcher_colors.xml` a `app/src/main/res/values/` (mergear si ya existe `colors.xml`; el recurso clave es `ic_launcher_background`).
3. Copiar los dos XML de `android/mipmap-anydpi-v26/` a `app/src/main/res/mipmap-anydpi-v26/`.
4. Copiar cada `mipmap-*/ic_launcher.png` y `ic_launcher_round.png` a la carpeta `res/mipmap-*/` correspondiente.
5. El AndroidManifest ya referencia `@mipmap/ic_launcher`; no requiere cambios.
6. No se toco codigo Kotlin ni gradle.

## Cambios respecto a la version anterior (v1 -> v2)
- Silueta agrandada: onda de y=45..63 (18% alto) a y=30..78 (44% alto), x=22..70.
- Trazo con taper real y continuo: 40 segmentos cortos con stroke-linecap=butt y stroke-width creciente 2->11 (antes tramos con caps redondos que causaban abultamientos), opacidad 0.15->0.95. Sin abultamientos.
- Amplitud vertical aumentada (24 px) para legibilidad a 48 px.
- Cabeza luminosa mas grande/intensa: radio 9 (antes 7) con halo radio 13 (antes 12).

## Verificacion realizada
- PNGs verificados con Pillow: dimensiones exactas 48/72/96/144/192 y previews 48/192/512.
- Rasterizados con Chrome headless desde el SVG (no PNGs falsos).
- Version redonda generada con mascara circular (alpha) a partir del cuadrado.
- preview-sheet.png compone los 6 tamanos sobre fondo oscuro y claro.
