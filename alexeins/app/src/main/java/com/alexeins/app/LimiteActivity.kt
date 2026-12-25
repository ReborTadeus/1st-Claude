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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.alexeins.app.shorts.APP_YOUTUBE

/** Se muestra encima de YouTube o del navegador cuando ya no queda tiempo de Shorts. */
class LimiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepararPantalla()
        Control.iniciar(this)
        setContent {
            TemaAlexeins {
                BackHandler { dejar() }
                PantallaLimite(::dejar)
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

    /** En YouTube se vuelve atras; en un navegador se abre otra pestana, sin cerrar nada. */
    private fun dejar() {
        val navegador = origen?.takeIf { it != APP_YOUTUBE }
        if (navegador == null) {
            VigilanteService.salirDeYouTube()
        } else {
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
        finish()
    }

    companion object {
        /** App en la que se estaba viendo el Short. */
        var origen: String? = null
        var visible = false
            private set
    }
}

@Composable
private fun PantallaLimite(alDejar: () -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp),
    verticalArrangement = Arrangement.Center,
) {
    Text(stringResource(R.string.shorts), fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light)
    Text(
        stringResource(if (Control.limite() == BLOQUEADO) R.string.bloqueados else R.string.agotado),
        Modifier.padding(top = 8.dp),
        fontSize = 18.sp,
    )
    Text(
        stringResource(R.string.hoy, textoMinutos(Control.dia.usado)),
        Modifier.padding(top = 4.dp, bottom = 40.dp),
        color = GRIS,
        fontSize = 16.sp,
    )
    Button(alDejar, Modifier.fillMaxWidth()) { Text(stringResource(R.string.dejar)) }
}
