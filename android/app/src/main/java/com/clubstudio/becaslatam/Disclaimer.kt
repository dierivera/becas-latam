package com.clubstudio.becaslatam

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** An official page the scholarship data comes from. Keep in sync with scraper/sources. */
private data class OfficialSource(val name: String, val url: String)

private val OFFICIAL_SOURCES = listOf(
    OfficialSource("Ministerio de Relaciones Exteriores de Costa Rica", "https://www.rree.go.cr/?sec=servicios&cat=becas"),
    OfficialSource("PRONABEC, Gobierno del Perú", "https://www.gob.pe/pronabec"),
    OfficialSource("AMEXCID, Gobierno de México", "https://www.gob.mx/amexcid"),
    OfficialSource("Fundación Carolina (España)", "https://www.fundacioncarolina.es"),
    OfficialSource("Chevening, Gobierno del Reino Unido", "https://www.chevening.org/scholarships/"),
    OfficialSource("MEXT, Gobierno de Japón", "https://www.mext.go.jp/en/"),
    OfficialSource("Study in Japan, Gobierno de Japón", "https://www.studyinjapan.go.jp/en/planning/scholarships/"),
)

/** Always-visible notice: this app is not a government service. */
@Composable
fun NotGovernmentNotice(modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Text(
            "Becas LATAM no es una app del gobierno ni representa a ninguna entidad gubernamental. " +
                "Reúne enlaces a convocatorias publicadas por fuentes oficiales y no gestiona postulaciones.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
        )
    }
}

/** Tappable links to the official sources of every scholarship shown. */
@Composable
fun OfficialSources(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Fuentes oficiales", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Verifica siempre los requisitos y las fechas en el sitio oficial antes de postularte.",
            style = MaterialTheme.typography.bodySmall,
        )
        OFFICIAL_SOURCES.forEach { source ->
            TextButton(onClick = { uriHandler.openUri(source.url) }) {
                Text(source.name, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
