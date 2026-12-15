package com.clubstudio.becaslatam

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** One scholarship, as mirrored into Firestore by the weekly scraper. */
data class Beca(
    val id: String,
    val source: String,
    val country: String,
    val countryKey: String,
    val category: String,
    val title: String,
    val callNumber: String,
    val criterion: String,
    val deadline: LocalDate?,
    val url: String,
)

private fun parseDate(text: String?): LocalDate? =
    try {
        text?.let(LocalDate::parse)
    } catch (_: DateTimeParseException) {
        null
    }

private fun DocumentSnapshot.toBeca(): Beca? {
    val title = getString("title") ?: return null
    val url = getString("url") ?: return null
    return Beca(
        id = id,
        source = getString("source").orEmpty(),
        country = getString("country").orEmpty(),
        countryKey = getString("country_key") ?: "otros",
        category = getString("category").orEmpty(),
        title = title,
        callNumber = getString("call_number").orEmpty(),
        criterion = getString("criterion").orEmpty(),
        deadline = parseDate(getString("deadline")),
        url = url,
    )
}

/**
 * Parses the scraper's `data/becas.json`. Only used by debug builds that bundle that file
 * (see `seedJson` below); release builds always read Firestore.
 */
fun parseSeed(json: String): List<Beca> {
    val items = JSONObject(json).getJSONArray("becas")
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        val country = o.optString("country")
        Beca(
            id = o.getString("id"),
            source = o.optString("source"),
            country = country,
            countryKey = o.optString("country_key").ifEmpty { country.lowercase().replace(' ', '-') },
            category = o.optString("category"),
            title = o.getString("title"),
            callNumber = o.optString("call_number"),
            criterion = o.optString("criterion"),
            deadline = parseDate(o.optString("deadline").ifEmpty { null }),
            url = o.getString("url"),
        )
    }
}

class BecasRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val seedJson: String? = null,
) {
    /** Everything in the public `becas` collection (the scraper keeps it small). */
    suspend fun loadAll(): List<Beca> =
        seedJson?.let(::parseSeed)
            ?: db.collection("becas").get().await().documents.mapNotNull { it.toBeca() }
}
