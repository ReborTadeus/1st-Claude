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
import com.alexeins.app.tiktok.APPS_TIKTOK
import com.alexeins.app.tiktok.TikTokEnPantalla

/**
 * Cuenta el tiempo de Shorts y de TikTok y, al agotarse, muestra la pantalla de limite. Android le permite
 * leer la pantalla, asi que hace lo minimo: solo recibe avisos de YouTube, TikTok y [NAVEGADORES], y solo
 * busca el reproductor, la barra de direcciones y donde estan los botones. No guarda ni registra nada de lo
 * que lee.
 */
class VigilanteService : AccessibilityService() {
    /** Algo con limite, y la app donde se ve. */
    private data class Visto(val que: Limitado, val paquete: String)

    private class Lectura(val visto: Visto?)

    private val principal = Handler(Looper.getMainLooper())
    private val mirar = Runnable { mirarAhora() }
    private var pendiente = false
    private var viendo: Visto? = null
    private var contadoHasta = 0L
    private var guardadoEn = 0L
    private var graciaHasta = 0L
    /** Navegador cuya ultima direccion vista era de YouTube o de TikTok. */
    private var sitio: Visto? = null

    override fun onServiceConnected() {
        Control.iniciar(this)
        servicio = this
        activo = true
        programar(0)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (pendiente) return
        val paquete = event.packageName?.toString()
        // Un video en marcha avisa sin parar: con mirar una vez por segundo basta.
        programar(if (paquete in NAVEGADORES && paquete != sitio?.paquete) ESPERA_CORTA_MS else ESPERA_MS)
    }

    private fun programar(espera: Long) {
        pendiente = true
        principal.removeCallbacks(mirar)
        principal.postDelayed(mirar, espera)
    }

    private fun mirarAhora() {
        pendiente = false
        val lectura = leer()
        val ahora = SystemClock.elapsedRealtime()
        val antes = viendo
        if (antes != null) Control.de(antes.que).sumar((ahora - contadoHasta).coerceAtMost(MAX_RATO_MS))
        contadoHasta = ahora
        if (lectura != null) viendo = lectura.visto
        val actual = viendo
        if (actual == null) {
            if (antes != null) Control.guardar()
            return
        }
        val restante = Control.de(actual.que).restante()
        if (restante <= 0 && lectura != null && ahora >= graciaHasta) {
            Control.guardar()
            viendo = null
            bloquear(actual)
            return
        }
        if (ahora - guardadoEn > GUARDAR_CADA_MS) {
            guardadoEn = ahora
            Control.guardar()
        }
        // Mientras se ve un video se sigue mirando, para saber cuando se deja.
        programar(restante.coerceIn(200, ESPERA_MS))
    }

    /** Null si no se sabe: se supone que todo sigue igual. */
    private fun leer(): Lectura? {
        if (!getSystemService(PowerManager::class.java).isInteractive) return Lectura(null)
        val raiz = rootInActiveWindow ?: return null
        val paquete = raiz.packageName?.toString() ?: return null
        val que = when (paquete) {
            APP_YOUTUBE -> Limitado.SHORTS.takeIf { ShortsEnPantalla.abiertos(raiz) }
            in APPS_TIKTOK -> Limitado.TIKTOK.takeIf { TikTokEnPantalla.videoAbierto(raiz) }
            in NAVEGADORES -> enNavegador(paquete, raiz)
            else -> null
        }
        return Lectura(que?.let { Visto(it, paquete) })
    }

    private fun enNavegador(paquete: String, raiz: AccessibilityNodeInfo): Limitado? {
        val barra = NAVEGADORES.getValue(paquete).firstNotNullOfOrNull { id ->
            raiz.findAccessibilityNodeInfosByViewId(id)?.firstOrNull { it.isVisibleToUser }
        }
        // Mientras se escribe, la barra todavia no dice donde se esta.
        if (barra?.isFocused == true) return null
        val direccion = barra?.text?.toString()
        if (direccion != null) {
            sitio = when {
                esYouTube(paquete, direccion) -> Visto(Limitado.SHORTS, paquete)
                esTikTok(paquete, direccion) -> Visto(Limitado.TIKTOK, paquete)
                else -> null
            }
            if (esDireccionDeShorts(direccion)) return Limitado.SHORTS
        }
        // Algunos navegadores esconden la barra o no muestran la direccion completa.
        val que = sitio?.takeIf { it.paquete == paquete }?.que ?: return null
        val ensenaPagina by lazy { TikTokEnPantalla.paginaVisible(raiz) }
        val enElSitio by lazy { direccion != null || ensenaPagina || enHuecoDeSamsung(paquete, raiz) }
        val abierto = when (que) {
            Limitado.SHORTS ->
                if (paquete == SAMSUNG && !ensenaPagina) enElSitio
                else ShortsEnPantalla.abiertosEnPagina(raiz, resources.displayMetrics.density)
            // De TikTok cuenta toda la web: algunos navegadores solo dicen "tiktok.com".
            Limitado.TIKTOK -> enElSitio
        }
        return que.takeIf { abierto }
    }

    /** Si Samsung Internet muestra una pagina con la barra de direcciones escondida. */
    private fun enHuecoDeSamsung(paquete: String, raiz: AccessibilityNodeInfo): Boolean =
        paquete == SAMSUNG && raiz.findAccessibilityNodeInfosByViewId(HUECO_SAMSUNG).orEmpty().any { it.isVisibleToUser }

    private fun bloquear(visto: Visto) {
        LimiteActivity.que = visto.que
        LimiteActivity.origen = visto.paquete
        // Sin NO_USER_ACTION, un video podria seguir en una ventana flotante.
        val pantalla = Intent(this, LimiteActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
        try {
            startActivity(pantalla)
        } catch (e: RuntimeException) {
            Log.w("Alexeins", "No se pudo mostrar el limite", e)
        }
        // Algunas marcas no dejan abrir pantallas encima de otra app: al menos se sale del video.
        principal.postDelayed({
            if (LimiteActivity.visible) return@postDelayed
            Log.w("Alexeins", "Pantalla de limite no visible")
            Toast.makeText(this, visto.que.textoAgotado, Toast.LENGTH_LONG).show()
            when (visto.paquete) {
                APP_YOUTUBE -> salirDeYouTube()
                in APPS_TIKTOK -> dejarVideosDeTikTok()
                else -> performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }, 1_200)
    }

    private fun salirDeYouTube() {
        graciaHasta = SystemClock.elapsedRealtime() + GRACIA_MS
        ShortsEnPantalla.salir(this, principal)
    }

    private fun dejarVideosDeTikTok() {
        graciaHasta = SystemClock.elapsedRealtime() + GRACIA_MS
        TikTokEnPantalla.dejarVideos(this, principal)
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
        /** Tras "Leave Shorts" o "Go to messages", tiempo para que cambie la pantalla antes de volver a bloquear. */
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

        /** Pasa a los mensajes de TikTok, o vuelve atras si el video no estaba en el inicio. */
        fun dejarVideosDeTikTok() {
            servicio?.dejarVideosDeTikTok()
        }

        fun irAlInicio() {
            servicio?.performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }
}
