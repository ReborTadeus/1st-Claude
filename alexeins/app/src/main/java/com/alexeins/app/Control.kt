package com.alexeins.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.time.LocalDate

/** El limite y el tiempo de hoy. Se guardan solo en el celular. Todo en el hilo principal. */
object Control {
    var regla by mutableStateOf(Regla(SIN_LIMITE))
        private set
    var dia by mutableStateOf(Dia(LocalDate.now()))
        private set

    private lateinit var ajustes: SharedPreferences

    fun iniciar(contexto: Context) {
        if (::ajustes.isInitialized) return
        ajustes = contexto.applicationContext.getSharedPreferences("alexeins", Context.MODE_PRIVATE)
        val siguiente = ajustes.getInt("siguiente", -1)
        regla = Regla(
            ajustes.getInt("limite", SIN_LIMITE),
            siguiente.takeIf { it >= 0 },
            ajustes.getString("desde", null)?.let(LocalDate::parse),
        )
        dia = Dia(
            ajustes.getString("fecha", null)?.let(LocalDate::parse) ?: LocalDate.now(),
            ajustes.getLong("usado", 0),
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
            putInt("limite", regla.actual)
            putInt("siguiente", regla.siguiente ?: -1)
            putString("desde", regla.desde?.toString())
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
        putString("fecha", dia.fecha.toString())
        putLong("usado", dia.usado)
    }
}
