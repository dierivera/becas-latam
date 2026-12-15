package com.clubstudio.becaslatam

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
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

class BecasRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    /** Everything in the public `becas` collection (the scraper keeps it small). */
    suspend fun loadAll(): List<Beca> =
        db.collection("becas").get().await().documents.mapNotNull { it.toBeca() }
}
