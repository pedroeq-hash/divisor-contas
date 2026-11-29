package br.divisorcontas

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.divisorcontas.core.Divisor
import br.divisorcontas.core.JsonStore
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Log.i(LOG, "onCreate (recriada=${savedInstanceState != null})")
        // Mesmo arquivo do app do PC (data/state.json), dentro da área privada do app
        val divisor = Divisor(JsonStore(File(filesDir, "state.json")))
        setContent { App(divisor) }
    }
}
