package com.alexeins.app.shorts

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.view.accessibility.AccessibilityNodeInfo

/** Parte de Shorts que necesita un servicio de accesibilidad con permiso para leer la pantalla. */
object ShortsEnPantalla {
    private const val INTENTOS = 5
    private const val ESPERA_MS = 600L
    /** Un Short tiene unas 60 piezas; en paginas mas grandes no hace falta seguir. */
    private const val MAX_PIEZAS = 250

    /** [raiz] es la ventana de la app de YouTube. */
    fun abiertos(raiz: AccessibilityNodeInfo): Boolean = VISOR_SHORTS.any { id ->
        raiz.findAccessibilityNodeInfosByViewId(id).orEmpty().any { it.isVisibleToUser }
    }

    /**
     * Lo mismo en la pagina de un navegador. Solo mira donde estan los botones, no los textos. Llamar solo
     * si se sabe que la pagina es de YouTube. [densidad]: pixeles por dp.
     */
    fun abiertosEnPagina(raiz: AccessibilityNodeInfo, densidad: Float): Boolean {
        val marco = Rect()
        raiz.getBoundsInScreen(marco)
        val izquierda = marco.left
        val ancho = marco.width() / densidad
        val botones = mutableListOf<Boton>()
        val pendientes = ArrayDeque(listOf(raiz))
        var vistas = 0
        while (pendientes.isNotEmpty() && vistas++ < MAX_PIEZAS) {
            val pieza = pendientes.removeFirst()
            if (pieza.isClickable && pieza.isVisibleToUser) {
                pieza.getBoundsInScreen(marco)
                botones += Boton(
                    (marco.exactCenterX() - izquierda) / densidad, marco.exactCenterY() / densidad,
                    marco.width() / densidad, marco.height() / densidad,
                )
            }
            for (i in 0 until pieza.childCount) pieza.getChild(i)?.let(pendientes::addLast)
        }
        return esColumnaDeShorts(botones, ancho)
    }

    /** Sale de Shorts sin cerrar YouTube: pulsa Atras hasta que deja de verse el visor. */
    fun salir(servicio: AccessibilityService, principal: Handler, intento: Int = 1) {
        if (intento > INTENTOS) return
        principal.postDelayed({
            val raiz = servicio.rootInActiveWindow
            val enYouTube = raiz?.packageName?.toString() == APP_YOUTUBE
            if (raiz != null && enYouTube && !abiertos(raiz)) return@postDelayed
            if (enYouTube) servicio.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            salir(servicio, principal, intento + 1)
        }, ESPERA_MS)
    }
}
