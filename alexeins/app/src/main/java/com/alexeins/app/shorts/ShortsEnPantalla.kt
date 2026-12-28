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
     *
     * Los botones del propio navegador no cuentan: al ver todas las pestanas, los de cerrar cada una tambien
     * forman una columna a la derecha.
     */
    fun abiertosEnPagina(raiz: AccessibilityNodeInfo, densidad: Float): Boolean {
        val marco = Rect()
        raiz.getBoundsInScreen(marco)
        val pantalla = marco.width()
        val pagina = pagina(raiz) ?: return false
        pagina.getBoundsInScreen(marco)
        // Encogida, es una miniatura y no la pagina abierta.
        if (marco.width() < pantalla * 0.95f) return false
        val izquierda = marco.left
        val ancho = marco.width() / densidad
        val botones = mutableListOf<Boton>()
        val pendientes = ArrayDeque(listOf(pagina))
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

    /** La pagina web a la vista. Todos los navegadores basados en Chromium la llaman asi. */
    private fun pagina(raiz: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val pendientes = ArrayDeque(listOf(raiz))
        var vistas = 0
        while (pendientes.isNotEmpty() && vistas++ < MAX_PIEZAS) {
            val pieza = pendientes.removeFirst()
            if (!pieza.isVisibleToUser) continue
            if (pieza.className?.toString() == "android.webkit.WebView") return pieza
            for (i in 0 until pieza.childCount) pieza.getChild(i)?.let(pendientes::addLast)
        }
        return null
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
