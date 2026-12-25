package com.alexeins.app

import java.time.LocalDate

const val SIN_LIMITE = Int.MAX_VALUE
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
        return if (nuevo <= vigente) Regla(nuevo) else Regla(vigente, nuevo, hoy.plusDays(1))
    }
}

/** Tiempo de Shorts en un dia. */
data class Dia(val fecha: LocalDate, val usado: Long = 0) {
    /** A medianoche vuelve a cero. */
    fun en(hoy: LocalDate): Dia = if (fecha == hoy) this else Dia(hoy)

    fun sumar(ms: Long): Dia = copy(usado = usado + ms.coerceAtLeast(0))

    fun restante(limite: Int): Long = when (limite) {
        SIN_LIMITE -> Long.MAX_VALUE
        else -> (limite * MINUTO - usado).coerceAtLeast(0)
    }
}
