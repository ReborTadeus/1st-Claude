package com.alexeins.app.tiktok

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo

/** Parte de TikTok que necesita un servicio de accesibilidad con permiso para leer la pantalla. */
object TikTokEnPantalla {
    private const val INTENTOS = 6
    private const val ESPERA_MS = 600L
    private const val MAX_PIEZAS = 700
    private const val MAX_PIEZAS_NAVEGADOR = 250
    private const val PAGINA_WEB = "android.webkit.WebView"

    /** [raiz] es la ventana de la app de TikTok. */
    fun videoAbierto(raiz: AccessibilityNodeInfo): Boolean {
        val ventana = raiz.sitio()
        return reproductores(raiz.packageName?.toString().orEmpty()).any { id ->
            raiz.findAccessibilityNodeInfosByViewId(id).orEmpty()
                .any { it.isVisibleToUser && esVideoAbierto(it.sitio(), ventana) }
        }
    }

    /**
     * Si el navegador muestra una pagina, y no su inicio o la lista de pestanas. Solo mira el tipo y el
     * tamano de las piezas. Sirve cuando la barra de direcciones esta escondida.
     */
    fun paginaVisible(raiz: AccessibilityNodeInfo): Boolean {
        val ventana = raiz.sitio()
        return raiz.recorrer(MAX_PIEZAS_NAVEGADOR).any {
            it.className?.toString() == PAGINA_WEB && it.sitio().alto >= ventana.alto / 2
        }
    }

    /**
     * Deja los videos sin cerrar TikTok: desde el inicio pasa a los mensajes; desde un video abierto en un
     * perfil, una busqueda o un chat, vuelve atras. Si no lo consigue, va al inicio del celular.
     */
    fun dejarVideos(servicio: AccessibilityService, principal: Handler, intento: Int = 1) {
        principal.postDelayed({
            val raiz = servicio.rootInActiveWindow
            if (raiz != null && raiz.packageName?.toString() in APPS_TIKTOK) {
                if (!videoAbierto(raiz)) return@postDelayed
                if (intento > INTENTOS) {
                    servicio.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                    return@postDelayed
                }
                if (!abrirMensajes(servicio, raiz)) servicio.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            }
            if (intento <= INTENTOS) dejarVideos(servicio, principal, intento + 1)
        }, ESPERA_MS)
    }

    private fun abrirMensajes(servicio: AccessibilityService, raiz: AccessibilityNodeInfo): Boolean {
        val tocables = raiz.recorrer(MAX_PIEZAS).filter { it.isClickable }.toList()
        val alReves = servicio.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val cual = pestanaDeMensajes(tocables.map { it.sitio() }, raiz.sitio(), alReves) ?: return false
        return tocables[cual].performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    /** Las piezas visibles, de fuera hacia dentro. */
    private fun AccessibilityNodeInfo.recorrer(maximo: Int): Sequence<AccessibilityNodeInfo> = sequence {
        val pendientes = ArrayDeque(listOf(this@recorrer))
        var vistas = 0
        while (pendientes.isNotEmpty() && vistas++ < maximo) {
            val pieza = pendientes.removeFirst()
            if (!pieza.isVisibleToUser) continue
            yield(pieza)
            for (i in 0 until pieza.childCount) pieza.getChild(i)?.let(pendientes::addLast)
        }
    }

    private fun AccessibilityNodeInfo.sitio(): Pieza {
        val marco = Rect()
        getBoundsInScreen(marco)
        return Pieza(marco.left, marco.top, marco.width(), marco.height())
    }
}
