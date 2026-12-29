# Alexeins

App de Android que pone un límite diario a los Shorts de YouTube y a los vídeos de TikTok, en sus apps y en
Chrome, Opera, Mi Browser y Samsung Internet (TikTok Lite, sin probar todavía). Los vídeos normales de
YouTube no se bloquean; en la app de TikTok, tampoco los mensajes, los perfiles ni publicar.

Samsung Internet no enseña la página a los servicios de Accesibilidad, así que ahí todo YouTube cuenta como
Shorts, también los vídeos normales.

- Shorts y TikTok tienen cada uno su límite, de 60 minutos como máximo. No se puede quitar.
- Bajar el límite vale al momento; subirlo, desde el día siguiente.
- Usa un servicio de Accesibilidad para saber si hay uno de esos vídeos abierto. No guarda lo que lee y no
  tiene permiso de internet.
- Android 10 o superior. Textos en español e inglés.

## Dónde está cada cosa
- `app/src/main/java/com/alexeins/app/shorts/`: cómo se reconoce un Short.
- `app/src/main/java/com/alexeins/app/tiktok/`: cómo se reconoce un vídeo de TikTok.
- `Navegadores.kt`: navegadores compatibles. Al añadir uno, ponerlo también en `res/xml/vigilante.xml`.
- `VigilanteService.kt`: cuenta el tiempo y muestra la pantalla de límite.
- `Reglas.kt` y `Control.kt`: los límites, el día y lo que se guarda.

## Compilar
    gradlew assembleRelease

Hace falta `firma/alexeins.p12` y `firma/firma.properties`, que no están en el repositorio a propósito.
Para publicar una actualización, subir `versionCode` y `versionName` en `app/build.gradle.kts` y firmar
siempre con la misma firma.
