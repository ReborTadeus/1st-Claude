package com.alexeins.app.tiktok

import kotlin.math.abs

/*
 * Como reconocer los videos de TikTok en su app. Este archivo no usa nada de Android, para poder probarlo
 * en la computadora.
 */

/** TikTok, su version de algunos paises y TikTok Lite. Las dos ultimas no se han probado en un celular. */
val APPS_TIKTOK = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")

/**
 * Nombres internos del reproductor: videos y fotos, directos, y TikTok Lite. TikTok cambia casi todos sus
 * nombres en cada version; estos son de los pocos legibles, pero una actualizacion puede romperlos.
 */
private val REPRODUCTORES = listOf("player_view", "video_view_container", "simplayer_api_player_view")

/** Nombres completos para [paquete]. Una version puede conservar los de otra. */
fun reproductores(paquete: String): List<String> =
    (listOf(paquete) + APPS_TIKTOK).distinct().flatMap { app -> REPRODUCTORES.map { "$app:id/$it" } }

/** Sitio de una pieza en la pantalla, en pixeles. */
data class Pieza(val izquierda: Int, val arriba: Int, val ancho: Int, val alto: Int)

/** Si el reproductor ocupa la pantalla. Las miniaturas de una lista no cuentan. */
fun esVideoAbierto(reproductor: Pieza, ventana: Pieza): Boolean =
    reproductor.ancho >= ventana.ancho * 0.8f && reproductor.alto >= ventana.alto * 0.25f

private const val PESTANAS = 5

/**
 * Cual de las piezas que se pueden tocar es la pestana de mensajes: la cuarta de las cinco iguales de la
 * barra de abajo. Se busca por el sitio porque su nombre interno cambia y su texto depende del idioma.
 */
fun pestanaDeMensajes(piezas: List<Pieza>, ventana: Pieza, derechaAIzquierda: Boolean = false): Int? {
    val ancho = ventana.ancho / PESTANAS
    val abajo = ventana.arriba + ventana.alto * 0.8f
    val candidatas = piezas.withIndex().filter { (_, it) -> it.arriba >= abajo && abs(it.ancho - ancho) <= ancho / 10 }
    return candidatas.map { it.value.arriba }.distinct().firstNotNullOfOrNull { arriba ->
        val fila = candidatas.filter { it.value.arriba == arriba }.distinctBy { it.value.izquierda }.sortedBy { it.value.izquierda }
        fila.takeIf { it.size == PESTANAS }?.get(if (derechaAIzquierda) 1 else 3)?.index
    }
}
