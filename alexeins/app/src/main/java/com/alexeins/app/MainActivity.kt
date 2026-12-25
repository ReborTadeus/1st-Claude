package com.alexeins.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as ColorAndroid
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

internal val GRIS = Color(0xFF9A9A9A)
private val FONDO_AVISO = Color(0xFF2A2A40)
private val OPCIONES = listOf(BLOQUEADO, 5, 10, 15, 30)
private const val MAX_MINUTOS = 600

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepararPantalla()
        Control.iniciar(this)
        setContent {
            TemaAlexeins {
                PantallaPrincipal(
                    abrirAccesibilidad = { abrir(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    abrirInformacion = {
                        abrir(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Control.actualizarDia()
    }

    private fun abrir(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_abrir, Toast.LENGTH_LONG).show()
        }
    }
}

/** El fondo siempre es oscuro: iconos claros aunque el celular use tema claro. */
fun ComponentActivity.prepararPantalla() = enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.dark(ColorAndroid.TRANSPARENT),
    navigationBarStyle = SystemBarStyle.dark(ColorAndroid.TRANSPARENT),
)

@Composable
fun TemaAlexeins(contenido: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(primary = Color(0xFFB9B8FF), background = Color.Black, surface = Color.Black),
) {
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White, content = contenido)
}

@Composable
fun textoMinutos(ms: Long): String =
    if (ms in 1 until MINUTO) stringResource(R.string.menos_de_un_minuto) else stringResource(R.string.minutos, ms / MINUTO)

@Composable
private fun textoLimite(limite: Int): String = when (limite) {
    SIN_LIMITE -> stringResource(R.string.sin_limite)
    BLOQUEADO -> stringResource(R.string.bloquear)
    else -> stringResource(R.string.minutos, limite.toLong())
}

@Composable
private fun PantallaPrincipal(abrirAccesibilidad: () -> Unit, abrirInformacion: () -> Unit) {
    var elegido by remember { mutableStateOf<Int?>(null) }
    var escribiendo by remember { mutableStateOf(false) }
    var explicando by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column {
            Text(stringResource(R.string.app_name), fontSize = 36.sp, fontWeight = FontWeight.Light)
            Text(stringResource(R.string.lema), color = GRIS)
        }
        if (!VigilanteService.activo) PermisoApagado({ explicando = true }, abrirInformacion)
        Hoy()
        Limite({ elegido = it }) { escribiendo = true }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.donde), color = GRIS, fontSize = 14.sp)
            Text(stringResource(R.string.bateria), color = GRIS, fontSize = 14.sp)
            TextButton(abrirInformacion) { Text(stringResource(R.string.abrir_informacion)) }
        }
    }
    if (explicando) {
        AlertDialog(
            onDismissRequest = { explicando = false },
            title = { Text(stringResource(R.string.permiso_titulo)) },
            text = { Text(stringResource(R.string.permiso_texto), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton({ explicando = false; abrirAccesibilidad() }) { Text(stringResource(R.string.abrir_ajustes)) }
            },
            dismissButton = { TextButton({ explicando = false }) { Text(stringResource(R.string.cancelar)) } },
        )
    }
    if (escribiendo) OtroLimite({ escribiendo = false }) { escribiendo = false; elegido = it }
    elegido?.let { Confirmar(it) { elegido = null } }
}

@Composable
private fun PermisoApagado(explicar: () -> Unit, abrirInformacion: () -> Unit) = Column(
    Modifier.fillMaxWidth().background(FONDO_AVISO, RoundedCornerShape(16.dp)).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    Text(stringResource(R.string.apagada), fontWeight = FontWeight.Medium)
    Text(stringResource(R.string.pasos), fontSize = 14.sp)
    Button(explicar, Modifier.fillMaxWidth()) { Text(stringResource(R.string.activar)) }
    Text(stringResource(R.string.restringido), color = GRIS, fontSize = 14.sp)
    TextButton(abrirInformacion) { Text(stringResource(R.string.abrir_informacion)) }
}

@Composable
private fun Hoy() {
    val limite = Control.regla.vigente(LocalDate.now())
    val usado = Control.dia.usado
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.titulo_hoy), color = GRIS)
        Text(
            when (limite) {
                SIN_LIMITE -> stringResource(R.string.sin_limite)
                BLOQUEADO -> stringResource(R.string.bloqueados)
                else -> stringResource(R.string.usado_de, textoMinutos(usado), textoLimite(limite))
            },
            fontSize = 26.sp,
            lineHeight = 32.sp,
        )
        if (limite != SIN_LIMITE && limite != BLOQUEADO) {
            LinearProgressIndicator({ (usado.toFloat() / (limite * MINUTO)).coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Limite(elegir: (Int) -> Unit, escribir: () -> Unit) {
    val hoy = LocalDate.now()
    val vigente = Control.regla.vigente(hoy)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.limite_diario), color = GRIS)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OPCIONES.forEach { FilterChip(vigente == it, { elegir(it) }, { Text(textoLimite(it)) }) }
            val propio = vigente != SIN_LIMITE && vigente !in OPCIONES
            FilterChip(propio, escribir, { Text(if (propio) textoLimite(vigente) else stringResource(R.string.otro)) })
            FilterChip(vigente == SIN_LIMITE, { elegir(SIN_LIMITE) }, { Text(stringResource(R.string.sin_limite)) })
        }
        Control.regla.pendiente(hoy)?.let {
            Text(stringResource(R.string.desde_manana, textoLimite(it)), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun OtroLimite(cancelar: () -> Unit, aceptar: (Int) -> Unit) {
    var texto by remember { mutableStateOf("") }
    val minutos = texto.toIntOrNull()?.takeIf { it in 1..MAX_MINUTOS }
    AlertDialog(
        onDismissRequest = cancelar,
        title = { Text(stringResource(R.string.limite_diario)) },
        text = {
            OutlinedTextField(
                texto,
                { nuevo -> texto = nuevo.filter(Char::isDigit).take(3) },
                label = { Text(stringResource(R.string.minutos_rango, MAX_MINUTOS)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        },
        confirmButton = { TextButton({ minutos?.let(aceptar) }, enabled = minutos != null) { Text(stringResource(R.string.siguiente)) } },
        dismissButton = { TextButton(cancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Antes de guardar se dice cuando empieza a valer, porque aflojar el limite tarda un dia. */
@Composable
private fun Confirmar(nuevo: Int, cerrar: () -> Unit) {
    val vigente = Control.regla.vigente(LocalDate.now())
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(textoLimite(nuevo)) },
        text = {
            Text(
                stringResource(
                    when {
                        nuevo > vigente -> R.string.vale_manana
                        nuevo == SIN_LIMITE -> R.string.ya_sin_limite
                        else -> R.string.vale_ya
                    },
                ),
            )
        },
        confirmButton = {
            TextButton({
                Control.cambiar(nuevo)
                VigilanteService.mirarPronto()
                cerrar()
            }) { Text(stringResource(R.string.guardar)) }
        },
        dismissButton = { TextButton(cerrar) { Text(stringResource(R.string.cancelar)) } },
    )
}
