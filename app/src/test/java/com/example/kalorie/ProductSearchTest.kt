package com.example.kalorie

import org.junit.Assert.*
import org.junit.Test

class ProductSearchTest {
    private val saved = SavedProduct("local", "1", "Ryż biały", Nutrition(350.0), 123)
    private val milk = saved.copy(code = "2", name = "Mleko")
    private val brown = FoodProduct("3", "Ryż brązowy", Nutrition(340.0))
    private val products = listOf(saved, milk)

    @Test fun offlineHidesRemoteResultsAndFiltersByName() {
        assertEquals(listOf(saved.toProduct()), productResults(products, "ryż", false, listOf(brown)))
        assertTrue(productResults(products, "brązowy", false, listOf(brown)).isEmpty())
    }

    @Test fun onlineMergesResultsAndKeepsSavedVersion() {
        val remote = listOf(saved.toProduct().copy(name = "Ryż"), brown)
        assertEquals(listOf(saved.toProduct(), brown), productResults(products, "RYŻ", true, remote))
    }

    @Test fun emptySearchShowsOnlySavedProducts() {
        assertEquals(products.map { it.toProduct() }, productResults(products, " ", true, listOf(brown)))
    }

    @Test fun pagesPreserveOrderAndStopAtLastResult() {
        val first = SearchState().append(ProductPage(listOf(brown), true))
        assertEquals(2, first.nextPage)
        val last = first.append(ProductPage(listOf(brown, milk.toProduct()), false))
        assertEquals(listOf(brown, milk.toProduct()), last.products)
        assertNull(last.nextPage)
        assertTrue(hasNextPage(1, 10, 11))
        assertFalse(hasNextPage(2, 1, 11))
        assertFalse(hasNextPage(1, 10, 10))
        assertFalse(hasNextPage(2, 0, -1))
    }
}
