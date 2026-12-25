package com.alexeins.app.shorts

import kotlin.math.abs

/*
 * Como reconocer YouTube Shorts, en la app y en un navegador.
 *
 * Esta carpeta no usa nada del launcher: se puede copiar tal cual a otra app. Este archivo tampoco
 * usa nada de Android, para poder probarlo en la computadora.
 */

const val APP_YOUTUBE = "com.google.android.youtube"

/** Nombres internos del visor de Shorts. Una actualizacion de YouTube puede cambiarlos. */
val VISOR_SHORTS = listOf(
    "reel_recycler", "reel_player_page_container", "reel_watch_fragment_root", "reel_watch_player",
).map { "$APP_YOUTUBE:id/$it" }

private val DIRECCION_SHORTS =
    Regex("^(https?://)?([a-z0-9-]+\\.)*youtube(-nocookie)?\\.com/shorts([/?#].*)?$", RegexOption.IGNORE_CASE)

/** Si la direccion que muestra el navegador es de Shorts, por ejemplo "m.youtube.com/shorts/abc". */
fun esDireccionDeShorts(texto: String): Boolean =
    DIRECCION_SHORTS.matches(texto.filterNot { it.category == CharCategory.FORMAT }.trim())

/** Un boton de la pagina: su centro y su tamano, en dp. */
data class Boton(val x: Float, val y: Float, val ancho: Float, val alto: Float)

/**
 * Si los botones son los de un Short en la web movil: "me gusta", comentarios y compartir, en columna a
 * la derecha y a unos 60 dp uno de otro. En las listas de YouTube el boton de cada video es mayor o esta a
 * mas de 100 dp del siguiente. Sirve cuando el navegador esconde la direccion o solo muestra el dominio,
 * y no depende del idioma. Un cambio de diseno de YouTube puede romperlo.
 */
fun esColumnaDeShorts(botones: List<Boton>, anchoPagina: Float): Boolean {
    val columna = botones
        .filter { it.x > anchoPagina * 0.8f && it.ancho in 26f..44f && abs(it.ancho - it.alto) <= 6 }
        .sortedBy { it.y }
    return columna.any { primero ->
        var ultimo = primero
        var seguidos = 1
        for (boton in columna) {
            if (boton.y - ultimo.y in 45f..85f && abs(boton.x - ultimo.x) <= 4 && abs(boton.ancho - ultimo.ancho) <= 10) {
                ultimo = boton
                seguidos++
            }
        }
        seguidos >= 3
    }
}
