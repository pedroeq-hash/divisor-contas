package br.divisorcontas

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Mesmas cores do public/style.css (tokens do :root e do tema escuro).
// "deve" (laranja) vai no tertiary.
private val Claro = lightColorScheme(
    primary = Color(0xFF1F6F5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2EFEA),
    onPrimaryContainer = Color(0xFF17574A),
    secondaryContainer = Color(0xFFE2EFEA),
    onSecondaryContainer = Color(0xFF17574A),
    tertiary = Color(0xFFA8480F),
    tertiaryContainer = Color(0xFFFBEBDD),
    onTertiaryContainer = Color(0xFFA8480F),
    background = Color(0xFFF4F3EF),
    onBackground = Color(0xFF1C1C1A),
    surface = Color(0xFFF4F3EF),
    onSurface = Color(0xFF1C1C1A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFECEAE4),
    surfaceContainerHighest = Color(0xFFECEAE4),
    surfaceVariant = Color(0xFFECEAE4),
    onSurfaceVariant = Color(0xFF5F5E59),
    outline = Color(0xFFDEDCD5),
    outlineVariant = Color(0xFFDEDCD5),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE4E1),
    onErrorContainer = Color(0xFFB3261E),
)

private val Escuro = darkColorScheme(
    primary = Color(0xFF5CC3A6),
    onPrimary = Color(0xFF0B1F19),
    primaryContainer = Color(0xFF17302A),
    onPrimaryContainer = Color(0xFF86D9C1),
    secondaryContainer = Color(0xFF17302A),
    onSecondaryContainer = Color(0xFF86D9C1),
    tertiary = Color(0xFFF2A766),
    tertiaryContainer = Color(0xFF3A2716),
    onTertiaryContainer = Color(0xFFF2A766),
    background = Color(0xFF121211),
    onBackground = Color(0xFFECEBE6),
    surface = Color(0xFF121211),
    onSurface = Color(0xFFECEBE6),
    surfaceContainerLowest = Color(0xFF1C1C1A),
    surfaceContainerLow = Color(0xFF1C1C1A),
    surfaceContainer = Color(0xFF1C1C1A),
    surfaceContainerHigh = Color(0xFF272724),
    surfaceContainerHighest = Color(0xFF272724),
    surfaceVariant = Color(0xFF272724),
    onSurfaceVariant = Color(0xFFA3A29C),
    outline = Color(0xFF353430),
    outlineVariant = Color(0xFF353430),
    error = Color(0xFFF08A80),
    onError = Color(0xFF2A0D0A),
    errorContainer = Color(0xFF3B1D1A),
    onErrorContainer = Color(0xFFF08A80),
)

enum class EscolhaTema(val nome: String) { SISTEMA("Seguir o sistema"), CLARO("Claro"), ESCURO("Escuro") }

// A escolha fica salva no aparelho, como o botão da lua do app web (que usa localStorage)
fun lerTema(context: Context): EscolhaTema {
    val salvo = context.getSharedPreferences("preferencias", Context.MODE_PRIVATE).getString("tema", null)
    return EscolhaTema.entries.find { it.name == salvo } ?: EscolhaTema.SISTEMA
}

fun salvarTema(context: Context, escolha: EscolhaTema) {
    context.getSharedPreferences("preferencias", Context.MODE_PRIVATE).edit().putString("tema", escolha.name).apply()
}

@Composable
fun Tema(escolha: EscolhaTema, conteudo: @Composable () -> Unit) {
    val escuro = when (escolha) {
        EscolhaTema.SISTEMA -> isSystemInDarkTheme()
        EscolhaTema.CLARO -> false
        EscolhaTema.ESCURO -> true
    }
    MaterialTheme(colorScheme = if (escuro) Escuro else Claro, content = conteudo)
}
