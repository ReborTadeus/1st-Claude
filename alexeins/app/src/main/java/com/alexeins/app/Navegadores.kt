package com.alexeins.app

private const val CHROME = "com.android.chrome"
const val SAMSUNG = "com.sec.android.app.sbrowser"

/**
 * Donde pone Samsung Internet la pagina. No ensena lo que hay dentro (comprobado con la version 31 en un Galaxy
 * con Android 12), asi que ahi no se distingue un Short de un video normal y cuenta todo YouTube.
 */
const val HUECO_SAMSUNG = "$SAMSUNG:id/sbrowser_tab_holder"

/**
 * Donde muestra cada navegador la direccion. Una actualizacion puede cambiarlo. Al anadir uno, ponerlo
 * tambien en res/xml/vigilante.xml.
 */
val NAVEGADORES: Map<String, List<String>> = mapOf(
    CHROME to listOf("$CHROME:id/url_bar"),
    "com.opera.browser" to listOf("com.opera.browser:id/url_field"),
    "com.mi.globalbrowser" to listOf("com.mi.globalbrowser:id/url", "com.mi.globalbrowser:id/web_bottom_url"),
    SAMSUNG to listOf("$SAMSUNG:id/location_bar_edit_text"),
)

private val YOUTUBE_WEB = listOf("youtube.com", "youtu.be", "youtube-nocookie.com")
/** Son otros servicios, sin Shorts. */
private val NO_ES_YOUTUBE = listOf("music.youtube.com", "studio.youtube.com")

/** Solo los sitios donde se ven videos: ayuda, anuncios y tiendas van en otros. */
private val TIKTOK_WEB = listOf("tiktok.com", "m.tiktok.com", "vm.tiktok.com", "vt.tiktok.com")

private val ESQUEMA = Regex("^[a-z][a-z0-9+.-]*://")
private val DOMINIO = Regex("[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z][a-z0-9-]+")

/** "https://m.youtube.com/x" -> "m.youtube.com". Null si no es una direccion, sino una busqueda. */
fun dominio(texto: String): String? {
    val limpio = texto.filterNot { it.category == CharCategory.FORMAT }.trim().lowercase()
        .replaceFirst(ESQUEMA, "")
        .substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        .removePrefix("www.").removeSuffix(".")
    return limpio.takeIf { DOMINIO.matches(it) }
}

/** Si lo que dice la barra del navegador es de YouTube, sea o no un Short. */
fun esYouTube(navegador: String, texto: String): Boolean {
    val dominio = dominio(texto)
    if (dominio == null) {
        // Algunos navegadores muestran el titulo de la pagina en lugar de la direccion.
        val titulo = texto.trim()
        return navegador != CHROME && (titulo == "YouTube" || titulo.endsWith(" - YouTube"))
    }
    fun pertenece(sitio: String) = dominio == sitio || dominio.endsWith(".$sitio")
    return YOUTUBE_WEB.any(::pertenece) && NO_ES_YOUTUBE.none(::pertenece)
}

/** Si lo que dice la barra del navegador es de TikTok. */
fun esTikTok(navegador: String, texto: String): Boolean {
    val dominio = dominio(texto)
    if (dominio != null) return dominio in TIKTOK_WEB
    val titulo = texto.trim()
    return navegador != CHROME &&
        (titulo == "TikTok" || titulo.startsWith("TikTok - ") || titulo.endsWith(" | TikTok"))
}
