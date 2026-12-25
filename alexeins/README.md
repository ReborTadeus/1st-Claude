# Alexeins

App de Android que pone un límite diario a los Shorts de YouTube, en la app de YouTube y en Chrome,
Opera, Mi Browser y Samsung Internet (este último, sin probar todavía). Los vídeos normales no se bloquean.

- Bajar el límite vale al momento; subirlo o quitarlo, desde el día siguiente.
- Usa un servicio de Accesibilidad para saber si hay un Short abierto. No guarda lo que lee y no tiene
  permiso de internet.
- Android 10 o superior. Textos en español e inglés.

## Dónde está cada cosa
- `app/src/main/java/com/alexeins/app/shorts/`: cómo se reconoce un Short.
- `Navegadores.kt`: navegadores compatibles. Al añadir uno, ponerlo también en `res/xml/vigilante.xml`.
- `VigilanteService.kt`: cuenta el tiempo y muestra la pantalla de límite.
- `Reglas.kt` y `Control.kt`: el límite, el día y lo que se guarda.

## Compilar
    gradlew assembleRelease

Hace falta `firma/alexeins.p12` y `firma/firma.properties`, que no están en el repositorio a propósito.
Para publicar una actualización, subir `versionCode` y `versionName` en `app/build.gradle.kts` y firmar
siempre con la misma firma.
