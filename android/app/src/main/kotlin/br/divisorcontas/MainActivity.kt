package br.divisorcontas

import android.os.Bundle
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
        // Mesmo arquivo do app do PC (data/state.json), dentro da área privada do app
        val divisor = Divisor(JsonStore(File(filesDir, "state.json")))
        setContent { Tema { App(divisor) } }
    }
}
