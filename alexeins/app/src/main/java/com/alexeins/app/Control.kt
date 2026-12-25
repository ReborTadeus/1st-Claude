package com.alexeins.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.time.LocalDate

/** Lo que se puede limitar. Cada cosa tiene su limite y sus minutos. */
enum class Limitado { SHORTS, TIKTOK }

/** Los limites y el tiempo de hoy. Se guardan solo en el celular. Todo en el hilo principal. */
object Control {
    /** Los Shorts conservan los nombres de la version 1.0, para no perder su limite al actualizar. */
    private val cuentas = mapOf(Limitado.SHORTS to Cuenta(""), Limitado.TIKTOK to Cuenta("tiktok_"))
    private var iniciado = false

    fun iniciar(contexto: Context) {
        if (iniciado) return
        val ajustes = contexto.applicationContext.getSharedPreferences("alexeins", Context.MODE_PRIVATE)
        cuentas.values.forEach { it.iniciar(ajustes) }
        iniciado = true
    }

    fun de(que: Limitado): Cuenta = cuentas.getValue(que)

    fun actualizarDia() = cuentas.values.forEach { it.actualizarDia() }

    fun guardar() = cuentas.values.forEach { it.guardar() }
}

/** Limite y tiempo de una sola cosa. [clave] va delante de los nombres con los que se guarda. */
class Cuenta(private val clave: String) {
    var regla by mutableStateOf(Regla(LIMITE_MAXIMO))
        private set
    var dia by mutableStateOf(Dia(LocalDate.now()))
        private set

    private lateinit var ajustes: SharedPreferences

    fun iniciar(guardados: SharedPreferences) {
        ajustes = guardados
        val siguiente = ajustes.getInt("${clave}siguiente", -1)
        regla = Regla(
            ajustes.getInt("${clave}limite", LIMITE_MAXIMO),
            siguiente.takeIf { it >= 0 },
            ajustes.getString("${clave}desde", null)?.let(LocalDate::parse),
        ).conMaximo()
        dia = Dia(
            ajustes.getString("${clave}fecha", null)?.let(LocalDate::parse) ?: LocalDate.now(),
            ajustes.getLong("${clave}usado", 0),
        )
        actualizarDia()
    }

    fun limite(): Int = regla.vigente(LocalDate.now())

    fun restante(): Long {
        actualizarDia()
        return dia.restante(limite())
    }

    fun cambiar(limite: Int) {
        regla = regla.cambiar(limite, LocalDate.now())
        ajustes.edit {
            putInt("${clave}limite", regla.actual)
            putInt("${clave}siguiente", regla.siguiente ?: -1)
            putString("${clave}desde", regla.desde?.toString())
        }
    }

    fun sumar(ms: Long) {
        actualizarDia()
        dia = dia.sumar(ms)
    }

    fun actualizarDia() {
        dia = dia.en(LocalDate.now())
    }

    fun guardar() = ajustes.edit {
        putString("${clave}fecha", dia.fecha.toString())
        putLong("${clave}usado", dia.usado)
    }
}
