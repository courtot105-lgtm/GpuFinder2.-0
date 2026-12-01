package com.example.gpufinder

enum class Brand { NVIDIA, AMD, INTEL }

data class Store(val name: String, val urlTemplate: String, val color: String)

data class Offer(val store: Store, val title: String, val price: Double, val url: String) {
    val brand: Brand?
        get() {
            val t = title.lowercase()
            return when {
                Regex("rtx|gtx|geforce|nvidia").containsMatchIn(t) -> Brand.NVIDIA
                Regex("\\brx\\b|radeon|amd").containsMatchIn(t) -> Brand.AMD
                Regex("\\barc\\b|intel").containsMatchIn(t) -> Brand.INTEL
                else -> null
            }
        }
}

/** Ajoute / modifie ici les boutiques. {q} = la recherche. */
object Stores {
    val all = listOf(
        Store("LDLC", "https://www.ldlc.com/recherche/{q}/", "#2B6CB0"),
        Store("Materiel.net", "https://www.materiel.net/recherche/{q}/", "#E8590C"),
        Store("TopAchat", "https://www.topachat.com/pages/recherche.php?cat=micro&mots={q}", "#0CA678"),
        Store("Grosbill", "https://www.grosbill.com/catalog.php?search={q}", "#AE3EC9"),
        Store("Rue du Commerce", "https://www.rueducommerce.fr/r/{q}.html", "#E03131"),
        Store("Amazon.fr", "https://www.amazon.fr/s?k={q}", "#F08C00"),
        Store("Cdiscount", "https://www.cdiscount.com/search/10/{q}.html", "#228BE6")
    )
}
