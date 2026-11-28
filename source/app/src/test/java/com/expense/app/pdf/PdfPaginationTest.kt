package com.expense.app.pdf

import org.junit.Assert.assertEquals
import org.junit.Test

class PdfPaginationTest {
    @Test
    fun paginateMovesRowsToNextPage() {
        val pages = PdfPagination.paginate(
            rowHeights = listOf(20f, 20f, 20f),
            firstPageRowSpace = 30f,
            otherPageRowSpace = 50f,
        )
        assertEquals(listOf(listOf(0), listOf(1, 2)), pages)
    }

    @Test
    fun paginateSkipsCrowdedFirstPage() {
        val pages = PdfPagination.paginate(
            rowHeights = listOf(30f, 30f),
            firstPageRowSpace = 10f,
            otherPageRowSpace = 40f,
        )
        assertEquals(listOf(listOf(0), listOf(1)), pages)
    }
}
