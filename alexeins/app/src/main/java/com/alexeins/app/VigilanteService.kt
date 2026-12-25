package com.alexeins.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alexeins.app.shorts.APP_YOUTUBE
import com.alexeins.app.shorts.ShortsEnPantalla
import com.alexeins.app.shorts.esDireccionDeShorts

/**
 * Cuenta el tiempo de Shorts y, al agotarse, muestra la pantalla de limite. Android le permite leer la
 * pantalla, asi que hace lo minimo: solo recibe avisos de YouTube y de [NAVEGADORES], solo si hay un
 * limite, y solo busca el visor de Shorts, la barra de direcciones y donde estan los botones de la
 * pagina. No guarda ni registra nada de lo que lee.
 */
class VigilanteService : AccessibilityService() {
    /** Lo que se vio: la app donde hay un Short abierto, si la hay. */
    private class Lectura(val conShorts: String?)

    private val principal = Handler(Looper.getMainLooper())
    private val mirar = Runnable { mirarAhora() }
    private var pendiente = false
    private var conShorts: String? = null
    private var contadoHasta = 0L
    private var guardadoEn = 0L
    private var graciaHasta = 0L
    /** Navegador cuya ultima direccion vista era de YouTube. */
    private var conYouTube: String? = null

    override fun onServiceConnected() {
        Control.iniciar(this)
        servicio = this
        activo = true
        programar(0)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (pendiente || Control.limite() == SIN_LIMITE) return
        val paquete = event.packageName?.toString()
        // Un video en marcha avisa sin parar: con mirar una vez por segundo basta.
        programar(if (paquete in NAVEGADORES && paquete != conYouTube) ESPERA_CORTA_MS else ESPERA_MS)
    }

    private fun programar(espera: Long) {
        pendiente = true
        principal.removeCallbacks(mirar)
        principal.postDelayed(mirar, espera)
    }

    private fun mirarAhora() {
        pendiente = false
        if (Control.limite() == SIN_LIMITE) {
            conShorts = null
            return
        }
        val lectura = leer()
        val ahora = SystemClock.elapsedRealtime()
        val antes = conShorts
        if (antes != null) Control.sumar((ahora - contadoHasta).coerceAtMost(MAX_RATO_MS))
        contadoHasta = ahora
        if (lectura != null) conShorts = lectura.conShorts
        val actual = conShorts
        if (actual == null) {
            if (antes != null) Control.guardar()
            return
        }
        val restante = Control.restante()
        if (restante <= 0 && lectura != null && ahora >= graciaHasta) {
            Control.guardar()
            conShorts = null
            bloquear(actual)
            return
        }
        if (ahora - guardadoEn > GUARDAR_CADA_MS) {
            guardadoEn = ahora
            Control.guardar()
        }
        // Mientras se ve un Short se sigue mirando, para saber cuando se deja.
        programar(restante.coerceIn(200, ESPERA_MS))
    }

    /** Null si no se sabe: se supone que todo sigue igual. */
    private fun leer(): Lectura? {
        if (!getSystemService(PowerManager::class.java).isInteractive) return Lectura(null)
        val raiz = rootInActiveWindow ?: return null
        val paquete = raiz.packageName?.toString() ?: return null
        val hayShorts = when (paquete) {
            APP_YOUTUBE -> ShortsEnPantalla.abiertos(raiz)
            in NAVEGADORES -> hayShortsEnNavegador(paquete, raiz)
            else -> false
        }
        return Lectura(paquete.takeIf { hayShorts })
    }

    private fun hayShortsEnNavegador(paquete: String, raiz: AccessibilityNodeInfo): Boolean {
        val barra = NAVEGADORES.getValue(paquete).firstNotNullOfOrNull { id ->
            raiz.findAccessibilityNodeInfosByViewId(id)?.firstOrNull { it.isVisibleToUser }
        }
        // Mientras se escribe, la barra todavia no dice donde se esta.
        if (barra?.isFocused == true) return false
        val direccion = barra?.text?.toString()
        if (direccion != null) {
            conYouTube = paquete.takeIf { esYouTube(paquete, direccion) }
            if (esDireccionDeShorts(direccion)) return true
        }
        // Algunos navegadores esconden la barra o no muestran la direccion completa.
        return conYouTube == paquete && ShortsEnPantalla.abiertosEnPagina(raiz, resources.displayMetrics.density)
    }

    private fun bloquear(paquete: String) {
        LimiteActivity.origen = paquete
        // Sin NO_USER_ACTION, un video podria seguir en una ventana flotante.
        val pantalla = Intent(this, LimiteActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        try {
            startActivity(pantalla)
        } catch (e: RuntimeException) {
            Log.w("Alexeins", "No se pudo mostrar el limite", e)
        }
        // Algunas marcas no dejan abrir pantallas encima de otra app: al menos se sale del Short.
        principal.postDelayed({
            if (LimiteActivity.visible) return@postDelayed
            Log.w("Alexeins", "Pantalla de limite no visible")
            Toast.makeText(this, R.string.agotado, Toast.LENGTH_LONG).show()
            if (paquete == APP_YOUTUBE) salirDeYouTube() else performGlobalAction(GLOBAL_ACTION_HOME)
        }, 1_200)
    }

    private fun salirDeYouTube() {
        graciaHasta = SystemClock.elapsedRealtime() + GRACIA_MS
        ShortsEnPantalla.salir(this, principal)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        desconectar()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        desconectar()
        super.onDestroy()
    }

    private fun desconectar() {
        if (servicio !== this) return
        servicio = null
        activo = false
        principal.removeCallbacksAndMessages(null)
        Control.guardar()
    }

    companion object {
        private const val ESPERA_CORTA_MS = 400L
        private const val ESPERA_MS = 1_000L
        private const val MAX_RATO_MS = 5_000L
        private const val GUARDAR_CADA_MS = 10_000L
        /** Tras "Leave Shorts", tiempo para que cambie la pantalla antes de volver a bloquear. */
        private const val GRACIA_MS = 4_000L

        private var servicio: VigilanteService? = null

        /** Si el permiso de Accesibilidad esta activado y funcionando. */
        var activo by mutableStateOf(false)
            private set

        fun mirarPronto() {
            servicio?.programar(ESPERA_CORTA_MS)
        }

        fun darGracia() {
            servicio?.graciaHasta = SystemClock.elapsedRealtime() + GRACIA_MS
        }

        /** Sale de los Shorts sin cerrar YouTube. */
        fun salirDeYouTube() {
            servicio?.salirDeYouTube()
        }
    }
}
