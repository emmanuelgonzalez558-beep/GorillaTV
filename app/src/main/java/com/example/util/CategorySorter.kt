package com.example.util

import java.util.Locale

object CategorySorter {
    const val RECENT_CATEGORY = "Recientemente"

    private val adultKeywords = listOf(
        "xxx", "adulto", "adultos", "adult", "+18", "18+", "porn", "porno",
        "erotic", "erotico", "erótico", "nsfw", "onlyfans", "hentai",
        "playboy", "brazzers", "vivid", "sexy", "sex ", " sex", "x-rated",
        "para adultos", "for adults",
    )

    private val recentKeywords = listOf(
        "recientemente", "reciente", "recientes", "recien agregado",
        "recién agregado", "recien agregados", "recién agregados",
        "newly added", "recently added", "latest", "estrenos", "nuevos",
    )

    private val eventTokenRegex = Regex(
        """(?<![\p{L}\p{N}])(eventos?|events?|ppv|pay[- ]per[- ]view|match ?day|partidos en vivo|partidos de hoy|partidos del d[ií]a)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE,
    )

    private val mexicoTokenRegex = Regex(
        """(^|[\s|\[\]():/\-_])(mx|mex|mexico|méxico|cdmx)($|[\s|\[\]():/\-_])""",
        RegexOption.IGNORE_CASE,
    )

    private val otherCountryCodeRegex = Regex(
        """(^|[\s|\[\]():/\-_])(us|usa|uk|es|ar|co|cl|pe|br|fr|de|it|pt|ca|ec|ve|uy|py|bo|gt|hn|sv|ni|cr|pa|cu|do|pr|au|jp|kr|in|ru|nl|be|ch|at|se|no|dk|fi|pl|tr|gr|eu|latam)($|[\s|\[\]():/\-_])""",
        RegexOption.IGNORE_CASE,
    )

    private val otherCountryNames = listOf(
        "estados unidos", "united states", "eeuu", "españa", "espana", "spain",
        "argentina", "colombia", "chile", "perú", "peru", "brasil", "brazil",
        "francia", "france", "alemania", "germany", "italia", "italy",
        "portugal", "canadá", "canada", "reino unido", "united kingdom",
        "ecuador", "venezuela", "uruguay", "paraguay", "bolivia", "guatemala",
        "honduras", "el salvador", "nicaragua", "costa rica", "panamá", "panama",
        "cuba", "república dominicana", "republica dominicana", "dominicana",
        "puerto rico", "latinoamerica", "latinoamérica", "latino", "internacional",
        "international", "europa", "europe", "asia", "africa", "áfrica",
        "australia", "japón", "japon", "japan", "corea", "korea", "india",
        "rusia", "russia", "holanda", "países bajos", "suiza", "suecia",
        "noruega", "dinamarca", "finlandia", "polonia", "turquía", "turquia",
        "grecia", "centroamerica", "centroamérica", "sudamerica", "sudamérica",
    )

    fun isAdultCategory(name: String): Boolean {
        val lower = name.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return false
        return adultKeywords.any { lower.contains(it) }
    }

    fun isRecentCategory(name: String): Boolean {
        val lower = name.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty() || isAdultCategory(lower)) return false
        return recentKeywords.any { lower.contains(it) }
    }

    fun isEventCategory(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || isAdultCategory(trimmed) || isRecentCategory(trimmed)) return false
        return eventTokenRegex.containsMatchIn(trimmed)
    }

    fun isMexicoCategory(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || isAdultCategory(trimmed)) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        return lower.contains("mexico") ||
            lower.contains("méxico") ||
            mexicoTokenRegex.containsMatchIn(trimmed)
    }

    fun isOtherCountryCategory(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || isAdultCategory(trimmed) || isMexicoCategory(trimmed)) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        return otherCountryNames.any { lower.contains(it) } ||
            otherCountryCodeRegex.containsMatchIn(trimmed)
    }

    /**
     * Ordering tiers:
     * 1 -> Recent folders ("Recientemente", "Agregado recientemente", "Recientes", etc.)
     * 2 -> Event folders ("Eventos", "PPV", "Live Events", etc.)
     * 3 -> Named thematic categories (Cine, Deportes, Noticias, etc.)
     * 4 -> Mexico categories
     * 5 -> Other country categories
     * 6 -> Adult / XXX categories (always at the very end)
     */
    fun tierOf(name: String): Int {
        return when {
            isAdultCategory(name) -> 6
            name.equals(RECENT_CATEGORY, ignoreCase = true) || isRecentCategory(name) -> 1
            isEventCategory(name) -> 2
            isMexicoCategory(name) -> 4
            isOtherCountryCategory(name) -> 5
            else -> 3
        }
    }

    private fun sortKey(name: String): String {
        val normalized = java.text.Normalizer.normalize(name.trim(), java.text.Normalizer.Form.NFD)
        return normalized.replace(Regex("""\p{Mn}+"""), "").lowercase(Locale.ROOT)
    }

    fun sortCategories(
        categories: Collection<String>,
        pinnedCategories: Set<String> = emptySet(),
        hiddenCategories: Set<String> = emptySet(),
    ): List<String> {
        val hiddenLower = hiddenCategories.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        val pinnedLower = pinnedCategories.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        return categories
            .distinct()
            .filter { cat ->
                cat.equals(RECENT_CATEGORY, ignoreCase = true) ||
                    cat.trim().lowercase(Locale.ROOT) !in hiddenLower
            }
            .sortedWith(
                compareBy<String>(
                    { if (it.trim().lowercase(Locale.ROOT) in pinnedLower) 0 else tierOf(it) },
                    { !it.equals(RECENT_CATEGORY, ignoreCase = true) },
                    { sortKey(it) },
                )
            )
    }

    fun sortCategoryCounts(
        items: List<Pair<String, Int>>,
        pinnedCategories: Set<String> = emptySet(),
        hiddenCategories: Set<String> = emptySet(),
    ): List<Pair<String, Int>> {
        val hiddenLower = hiddenCategories.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        val pinnedLower = pinnedCategories.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        return items
            .filter { (cat, _) ->
                cat.equals(RECENT_CATEGORY, ignoreCase = true) ||
                    cat.trim().lowercase(Locale.ROOT) !in hiddenLower
            }
            .sortedWith(
                compareBy<Pair<String, Int>>(
                    { if (it.first.trim().lowercase(Locale.ROOT) in pinnedLower) 0 else tierOf(it.first) },
                    { !it.first.equals(RECENT_CATEGORY, ignoreCase = true) },
                    { sortKey(it.first) },
                )
            )
    }
}
