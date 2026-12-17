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
        )

        val sorted = CategorySorter.sortCategories(input)

        val expected = listOf(
            // 1. Recent folders ("Recientemente" first)
            CategorySorter.RECENT_CATEGORY,
            "Estrenos recientes",
            // 2. Named categories
            "Cine y Acción",
            "Noticias",
            // 3. Mexico categories
            "México TV",
            "MX | Entretenimiento",
            // 4. Other country categories
            "Argentina",
            "España",
            "USA | Deportes",
            // 5. Adult / XXX categories at the very end
            "Adultos",
            "MX | XXX Adultos",
            "XXX +18",
        )

        assertEquals(expected, sorted)
    }
}
