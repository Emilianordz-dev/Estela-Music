# Estela 1.0.3 — Dependencias

Lista completa de dependencias (extraida de `app/build.gradle.kts`).
Versiones fijas salvo las marcadas con `$composeVersion = 1.7.6`.

## Plugins
- com.android.application 8.7.3
- org.jetbrains.kotlin.android 2.0.21
- org.jetbrains.kotlin.plugin.compose 2.0.21

## AndroidX Core / Lifecycle / Activity
- androidx.core:core-ktx 1.13.1
- androidx.lifecycle:lifecycle-runtime-ktx 2.8.7
- androidx.lifecycle:lifecycle-viewmodel-compose 2.8.7
- androidx.lifecycle:lifecycle-service 2.8.7
- androidx.activity:activity-compose 1.9.3

## Compose (1.7.6)
- androidx.compose.ui:ui
- androidx.compose.ui:ui-graphics
- androidx.compose.ui:ui-tooling-preview
- androidx.compose.material3:material3 1.3.1
- androidx.compose.material:material-icons-extended
- androidx.navigation:navigation-compose 2.8.5

## Media (ExoPlayer / Media3)
- androidx.media3:media3-exoplayer 1.5.1
- androidx.media3:media3-ui 1.5.1
- androidx.media3:media3-session 1.5.1
- androidx.media:media 1.7.0

## Imagenes
- io.coil-kt.coil3:coil-compose 3.1.0
- io.coil-kt.coil3:coil 3.1.0

## Utilidades
- sh.calvin.reorderable:reorderable 2.4.3

## Solo debug (no incluidas en release)
- androidx.compose.ui:ui-tooling (debugImplementation)
- androidx.compose.ui:ui-test-manifest (debugImplementation)

## Configuracion
- compileSdk = 35, minSdk = 25, targetSdk = 35
- Java/Kotlin target = 17
- buildConfig = true
- compose = true

## Repositorios
- google(), mavenCentral(), gradlePluginPortal()

## Notas
- Las dependencias debugImplementation NO se incluyen en el APK release.
- Media3 y Coil traen sus propias reglas ProGuard (no se usa minify actualmente).
- Si se activa isMinifyEnabled, revisar keep rules para Compose y Media3.
