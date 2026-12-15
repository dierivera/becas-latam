package com.clubstudio.becaslatam

import java.text.Normalizer

private val ISO_BY_COUNTRY = mapOf(
    "alemania" to "DE", "argentina" to "AR", "australia" to "AU", "bolivia" to "BO", "brasil" to "BR",
    "canada" to "CA", "chile" to "CL", "china" to "CN", "colombia" to "CO", "corea del sur" to "KR",
    "costa rica" to "CR", "cuba" to "CU", "ecuador" to "EC", "el salvador" to "SV",
    "emiratos arabes unidos" to "AE", "espana" to "ES", "estados unidos de america" to "US",
    "francia" to "FR", "guatemala" to "GT", "honduras" to "HN", "india" to "IN", "israel" to "IL",
    "italia" to "IT", "japon" to "JP", "malta" to "MT", "mexico" to "MX", "nicaragua" to "NI", "panama" to "PA",
    "paraguay" to "PY", "peru" to "PE", "reino unido" to "GB", "republica dominicana" to "DO",
    "singapur" to "SG", "tailandia" to "TH", "union europea" to "EU", "uruguay" to "UY", "venezuela" to "VE",
)

private fun plain(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

/** Flag emoji for a Spanish country name, or a globe when we don't know it. */
fun flagFor(countryName: String): String {
    val iso = ISO_BY_COUNTRY[plain(countryName)] ?: return "🌎"
    return iso.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}
