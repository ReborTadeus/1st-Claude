package com.alexeins.app

import java.time.LocalDate

/** Siempre hay limite: este es el mas alto, y el que vale mientras no se elija otro. */
const val LIMITE_MAXIMO = 60
const val BLOQUEADO = 0
const val MINUTO = 60_000L

/** Limite en minutos al dia. Uno mas estricto vale ya; uno mas flexible, desde manana. */
data class Regla(val actual: Int, val siguiente: Int? = null, val desde: LocalDate? = null) {
    fun vigente(hoy: LocalDate): Int =
        if (siguiente != null && desde != null && hoy >= desde) siguiente else actual

    /** El que empezara manana, si hay un cambio pendiente. */
    fun pendiente(hoy: LocalDate): Int? = siguiente.takeIf { desde != null && hoy < desde }

    fun cambiar(nuevo: Int, hoy: LocalDate): Regla {
        val vigente = vigente(hoy)
        val permitido = nuevo.coerceIn(BLOQUEADO, LIMITE_MAXIMO)
        return if (permitido <= vigente) Regla(permitido) else Regla(vigente, permitido, hoy.plusDays(1))
    }

    /** Las versiones 1.0 y 1.1 dejaban quitar el limite o poner mas minutos: eso pasa a ser el maximo. */
    fun conMaximo(): Regla {
        val ahora = actual.coerceIn(BLOQUEADO, LIMITE_MAXIMO)
        val despues = siguiente?.coerceIn(BLOQUEADO, LIMITE_MAXIMO)
        return if (despues == null || despues == ahora) Regla(ahora) else Regla(ahora, despues, desde)
    }
}

/** Tiempo gastado en un dia. */
data class Dia(val fecha: LocalDate, val usado: Long = 0) {
    /** A medianoche vuelve a cero. */
    fun en(hoy: LocalDate): Dia = if (fecha == hoy) this else Dia(hoy)

    fun sumar(ms: Long): Dia = copy(usado = usado + ms.coerceAtLeast(0))

    fun restante(limite: Int): Long = (limite * MINUTO - usado).coerceAtLeast(0)
}
