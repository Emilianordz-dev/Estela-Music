# Carátulas y metadatos

Estela muestra la **carátula real** que venga dentro del archivo de audio. La
mayoría de las canciones ya suelen traer una; si el archivo no la trae, la app
dibuja una portada abstracta de respaldo (la que se ve en las capturas de la
demo).

Para que se vea la carátula real, **tus canciones deben llevarla incrustada en
la metadata del archivo**, no solo como una imagen suelta en la misma carpeta.

## Formatos que lee

- **MP3 / AAC**: marco `APIC` de ID3v2 (el habitual en Mp3tag).
- **FLAC**: bloque `PICTURE` de los metadatos Vorbis.
- **OGG / Opus**: `METADATA_BLOCK_PICTURE`.
- **M4A / MP4**: átomo `covr`.
- **MediaStore**: si Android ya tiene una carátula asociada al álbum, Estela
  también puede usarla.

La carátula puede ser JPG o PNG. Se recomienda cuadrada y de al menos
500 × 500 px.

## Incrustar la carátula

### Mp3tag (Windows)

1. Arrastra los archivos a Mp3tag.
2. Selecciona las pistas y abre **Etiqueta → Carátula**.
3. Añade la imagen y guarda (`Ctrl+S`).

### ffmpeg

MP3:

```bash
ffmpeg -i cancion.mp3 -i portada.jpg \
  -map 0:a -map 1:v -c copy -id3v2_version 3 \
  -metadata:s:v title="Album cover" \
  -metadata:s:v comment="Cover (front)" \
  salida.mp3
```

M4A:

```bash
ffmpeg -i cancion.m4a -i portada.jpg \
  -map 0:a -map 1:v -c copy -disposition:v attached_pic \
  salida.m4a
```

FLAC:

```bash
metaflac --import-picture-from=portada.jpg cancion.flac
```

Después de cambiar la metadata, vuelve a copiar el archivo al teléfono y pulsa
**Escanear** en Estela. Si Android guardó una carátula antigua en caché, puede
hacer falta borrar los datos de la app o reiniciar el teléfono.

## La demo

Las 10 pistas CC0 de [`DEMO-MUSIC.md`](DEMO-MUSIC.md) se dejaron **sin carátula
incrustada** para no añadir arte de terceros al repositorio. Por eso las
capturas muestran la portada abstracta que genera Estela. Es el respaldo, no
una carátula de ejemplo: con tus archivos, incrusta la imagen en la metadata y
se verá la real.
