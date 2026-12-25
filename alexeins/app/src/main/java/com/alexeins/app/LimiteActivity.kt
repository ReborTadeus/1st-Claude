package com.alexeins.app

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.alexeins.app.shorts.APP_YOUTUBE
import com.alexeins.app.tiktok.APPS_TIKTOK

/** Se muestra encima de YouTube, TikTok o el navegador cuando ya no queda tiempo. */
class LimiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepararPantalla()
        Control.iniciar(this)
        setContent {
            TemaAlexeins {
                BackHandler { dejar() }
                PantallaLimite(que, enTikTok = origen in APPS_TIKTOK, ::dejar) {
                    VigilanteService.irAlInicio()
                    finish()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        visible = true
    }

    override fun onStop() {
        super.onStop()
        visible = false
        if (!isChangingConfigurations) finish()
    }

    /** En YouTube se vuelve atras; en TikTok se va a los mensajes; en un navegador se abre otra pestana. */
    private fun dejar() {
        when (val app = origen) {
            null, APP_YOUTUBE -> VigilanteService.salirDeYouTube()
            in APPS_TIKTOK -> VigilanteService.dejarVideosDeTikTok()
            else -> abrirOtraPestana(app)
        }
        finish()
    }

    private fun abrirOtraPestana(navegador: String) {
        VigilanteService.darGracia()
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, "https://www.google.com".toUri())
                    .setPackage(navegador).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: RuntimeException) {
            Log.w("Alexeins", "No se pudo salir de la pagina", e)
        }
    }

    companion object {
        /** Lo que se estaba viendo, y en que app. */
        var que = Limitado.SHORTS
        var origen: String? = null
        var visible = false
            private set
    }
}

@Composable
private fun PantallaLimite(que: Limitado, enTikTok: Boolean, alDejar: () -> Unit, alSalir: () -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp),
    verticalArrangement = Arrangement.Center,
) {
    Text(stringResource(que.nombre), fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light)
    Text(
        stringResource(if (Control.de(que).limite() == BLOQUEADO) que.textoBloqueado else que.textoAgotado),
        Modifier.padding(top = 8.dp),
        fontSize = 18.sp,
    )
    Text(
        stringResource(R.string.hoy, textoMinutos(Control.de(que).dia.usado)),
        Modifier.padding(top = 4.dp, bottom = 40.dp),
        color = GRIS,
        fontSize = 16.sp,
    )
    Button(alDejar, Modifier.fillMaxWidth()) {
        Text(stringResource(if (enTikTok) R.string.ir_a_mensajes else que.textoDejar))
    }
    if (enTikTok) TextButton(alSalir, Modifier.fillMaxWidth()) { Text(stringResource(que.textoDejar)) }
}
