package com.expense.app.pdf

/**
 * Splits measured table rows into pages without ever splitting a row. The first page can
 * have less room because it also contains the report summary; when it cannot fit a single
 * row it is skipped and the table starts on a fresh page.
 */
object PdfPagination {
    fun paginate(
        rowHeights: List<Float>,
        firstPageRowSpace: Float,
        otherPageRowSpace: Float,
    ): List<List<Int>> {
        if (rowHeights.isEmpty()) return emptyList()
        val pages = mutableListOf<List<Int>>()
        var index = 0
        var firstPage = true

        while (index < rowHeights.size) {
            val available = if (firstPage) firstPageRowSpace else otherPageRowSpace
            val pageRows = mutableListOf<Int>()
            var used = 0f
            while (index < rowHeights.size && used + rowHeights[index] <= available + 0.01f) {
                pageRows += index
                used += rowHeights[index]
                index++
            }

            if (firstPage && pageRows.isEmpty()) {
                // The summary sections consumed this page; start the table on a new page.
                firstPage = false
                continue
            }

            if (pageRows.isEmpty()) {
                // Defensive: always make progress, even for an unusually tall row.
                pageRows += index
                index++
            }

            pages += pageRows
            firstPage = false
        }
        return pages
    }
}
