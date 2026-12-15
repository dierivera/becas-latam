package com.clubstudio.becaslatam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val ALL_COUNTRIES = "*"
private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es"))
private const val SOON_DAYS = 7L

/** Everything for one destination country (or all of them). */
private data class CountryGroup(val key: String, val name: String, val count: Int)

private fun groupByCountry(becas: List<Beca>): List<CountryGroup> =
    becas.groupBy { it.countryKey }
        .map { (key, items) ->
            CountryGroup(key, items.map { it.country }.firstOrNull { it.isNotBlank() } ?: "Internacional", items.size)
        }
        .sortedWith(compareByDescending<CountryGroup> { it.count }.thenBy { it.name })

@Composable
fun BecasApp(viewModel: BecasViewModel) {
    val state by viewModel.state.collectAsState()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = selected != null) { selected = null }

    when (val current = state) {
        BecasState.Loading -> Centered { CircularProgressIndicator() }
        is BecasState.Error -> Centered {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("No se pudieron cargar las becas.", style = MaterialTheme.typography.titleMedium)
                Text(current.message, style = MaterialTheme.typography.bodySmall)
                Button(onClick = viewModel::refresh, modifier = Modifier.padding(top = 16.dp)) { Text("Reintentar") }
            }
        }
        is BecasState.Ready -> {
            val key = selected
            if (key == null) {
                CountryPicker(current.becas) { selected = it }
            } else {
                BecaList(current.becas, key) { selected = null }
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryPicker(becas: List<Beca>, onPick: (String) -> Unit) {
    val groups = groupByCountry(becas)
    Scaffold(
        topBar = { TopAppBar(title = { Text("Becas LATAM") }) },
        bottomBar = { AdBanner() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text("¿A qué país quieres estudiar?", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Elige un país para ver las becas abiertas.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
            item { CountryRow("🌎", "Todos los países", becas.size) { onPick(ALL_COUNTRIES) } }
            items(groups, key = { it.key }) { group ->
                CountryRow(flagFor(group.name), group.name, group.count) { onPick(group.key) }
            }
        }
    }
}

@Composable
private fun CountryRow(flag: String, name: String, count: Int, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(flag, style = MaterialTheme.typography.headlineMedium)
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp).weight(1f),
            )
            Text(if (count == 1) "1 beca" else "$count becas", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BecaList(all: List<Beca>, countryKey: String, onBack: () -> Unit) {
    val inCountry = if (countryKey == ALL_COUNTRIES) all else all.filter { it.countryKey == countryKey }
    val title = if (countryKey == ALL_COUNTRIES) "Todos los países" else inCountry.firstOrNull()?.country.orEmpty()
    val categories = inCountry.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = inCountry
        .filter { category == null || it.category == category }
        .sortedWith(compareBy({ it.deadline ?: LocalDate.MAX }, { it.title }))
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Países") } },
            )
        },
        bottomBar = { AdBanner() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (categories.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(category == null, { category = null }, { Text("Todas") }) }
                        items(categories) { name ->
                            FilterChip(category == name, { category = if (category == name) null else name }, { Text(name) })
                        }
                    }
                }
            }
            items(shown, key = { it.id }) { beca -> BecaCard(beca) { uriHandler.openUri(beca.url) } }
            item {
                Text(
                    "Información de fuentes oficiales. Verifica siempre los requisitos en el sitio de cada convocatoria.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BecaCard(beca: Beca, onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (beca.category.isNotBlank()) {
                Text(beca.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(beca.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (beca.criterion.isNotBlank()) Text(beca.criterion, style = MaterialTheme.typography.bodyMedium)
            DeadlineText(beca.deadline)
            Text(
                "Fuente: ${beca.source}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Ver convocatoria ›", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DeadlineText(deadline: LocalDate?) {
    if (deadline == null) {
        Text("Fecha límite: consultar convocatoria", style = MaterialTheme.typography.bodyMedium)
        return
    }
    val days = ChronoUnit.DAYS.between(LocalDate.now(), deadline)
    val relative = when {
        days == 0L -> "hoy"
        days == 1L -> "mañana"
        else -> "en $days días"
    }
    val urgent = days <= SOON_DAYS
    Text(
        "Cierra el ${deadline.format(DATE_FORMAT)} · $relative",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (urgent) FontWeight.Bold else FontWeight.Normal,
        color = if (urgent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
    )
}
