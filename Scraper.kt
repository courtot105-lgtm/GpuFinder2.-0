package com.example.gpufinder

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.URLEncoder

/**
 * Scraper générique : pas de sélecteurs propres à chaque site.
 * Il repère les liens dont le texte ressemble à une carte graphique,
 * remonte dans le DOM jusqu'à trouver un prix en €, et en fait une offre.
 */
object Scraper {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private val gpuRe = Regex("rtx|gtx|\\brx\\b|radeon|geforce|\\barc\\b|carte graphique", RegexOption.IGNORE_CASE)
    private val badRe = Regex(
        "\\b(pc|ordinateur|portable|laptop|tour|support|câble|cable|riser|waterblock|backplate|adaptateur)\\b",
        RegexOption.IGNORE_CASE
    )
    private val priceRe = Regex("""(\d{1,3}(?:[\s\u00A0\u202F]\d{3})*|\d+)(?:[,.](\d{2}))?\s*€(\d{2})?""")

    fun search(store: Store, query: String): List<Offer> {
        val q = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
        val url = store.urlTemplate.replace("{q}", q)
        val doc = Jsoup.connect(url)
            .userAgent(UA)
            .header("Accept-Language", "fr-FR,fr;q=0.9")
            .timeout(15000)
            .followRedirects(true)
            .get()

        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val result = LinkedHashMap<String, Offer>()

        for (a in doc.select("a[href]")) {
            var title = a.text().trim()
            if (title.length < 12) title = a.attr("title").trim()
            if (title.length < 12 || !gpuRe.containsMatchIn(title) || badRe.containsMatchIn(title)) continue
            val low = title.lowercase()
            if (!tokens.all { low.contains(it) }) continue
            val href = a.absUrl("href")
            if (href.isBlank() || result.containsKey(href)) continue

            val price = findPrice(a) ?: continue
            result[href] = Offer(store, title.take(120), price, href)
        }
        return result.values.toList()
    }

    private fun findPrice(start: Element): Double? {
        var el: Element? = start
        var depth = 0
        while (el != null && depth < 6) {
            val text = el.text()
            if (text.length > 700) return null
            val prices = priceRe.findAll(text).mapNotNull { m ->
                val euros = m.groupValues[1].filter { it.isDigit() }.toDoubleOrNull() ?: return@mapNotNull null
                val cents = (m.groupValues[2].ifEmpty { m.groupValues[3] }).ifEmpty { "0" }.toDouble() / 100.0
                (euros + cents).takeIf { it >= 50.0 }
            }.toList()
            if (prices.isNotEmpty()) return prices.min()
            el = el.parent()
            depth++
        }
        return null
    }
}
