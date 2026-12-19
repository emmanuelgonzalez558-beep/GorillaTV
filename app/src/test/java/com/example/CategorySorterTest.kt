package com.example

import com.example.util.CategorySorter
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorySorterTest {

    @Test
    fun sortCategoriesFollowsExactHierarchy() {
        val input = listOf(
            "XXX +18",
            "USA | Deportes",
            "México TV",
            "Noticias",
            "Adultos",
            "Argentina",
            "Cine y Acción",
            "MX | Entretenimiento",
            CategorySorter.RECENT_CATEGORY,
            "Estrenos recientes",
            "España",
            "MX | XXX Adultos",
            "Eventos en Vivo",
            "USA | PPV",
            "MX | Eventos",
            "Eventos Adultos XXX",
            "Live Events",
        )

        val sorted = CategorySorter.sortCategories(input)

        val expected = listOf(
            // 1. Recent folders ("Recientemente" first)
            CategorySorter.RECENT_CATEGORY,
            "Estrenos recientes",
            // 2. Event folders
            "Eventos en Vivo",
            "Live Events",
            "MX | Eventos",
            "USA | PPV",
            // 3. Named categories
            "Cine y Acción",
            "Noticias",
            // 4. Mexico categories
            "México TV",
            "MX | Entretenimiento",
            // 5. Other country categories
            "Argentina",
            "España",
            "USA | Deportes",
            // 6. Adult / XXX categories at the very end
            "Adultos",
            "Eventos Adultos XXX",
            "MX | XXX Adultos",
            "XXX +18",
        )

        assertEquals(expected, sorted)
    }

    @Test
    fun sortCategoriesRespectsPinnedAndHiddenFolders() {
        val input = listOf(
            CategorySorter.RECENT_CATEGORY,
            "Eventos en Vivo",
            "Cine",
            "México TV",
            "España",
            "XXX +18",
        )
        val result = CategorySorter.sortCategories(
            categories = input,
            pinnedCategories = setOf("México TV"),
            hiddenCategories = setOf("España", "XXX +18"),
        )
        assertEquals(
            listOf("México TV", CategorySorter.RECENT_CATEGORY, "Eventos en Vivo", "Cine"),
            result,
        )
    }
}
