package com.expense.app.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.expense.app.domain.model.CategoryTotal
import com.expense.app.domain.model.Currency
import com.expense.app.domain.model.Expense
import com.expense.app.domain.model.Money
import com.expense.app.domain.model.MonthSummary
import com.expense.app.domain.model.PaymentMethodTotal
import com.expense.app.domain.util.Dates
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

data class PdfReportData(
    val month: YearMonth,
    val summary: MonthSummary,
    val categoryTotals: List<CategoryTotal>,
    val paymentTotals: List<PaymentMethodTotal>,
    val expenses: List<Expense>,
    val currency: Currency,
    val generatedAt: LocalDateTime = LocalDateTime.now(),
)

class PdfReportGenerator {

    fun generate(data: PdfReportData): ByteArray {
        val document = PdfDocument()
        val output = ByteArrayOutputStream()
        try {
            ReportWriter(document, data).write()
            document.writeTo(output)
        } finally {
            document.close()
        }
        return output.toByteArray()
    }
}

private class ReportWriter(
    private val document: PdfDocument,
    private val data: PdfReportData,
) {
    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val LEFT = 40f
        const val RIGHT = 555f
        const val CONTENT_WIDTH = RIGHT - LEFT
        const val CONTENT_TOP_COMPACT = 72f
        const val CONTENT_BOTTOM = 788f
        const val SECTION_TITLE_HEIGHT = 26f
        const val TABLE_HEADER_HEIGHT = 20f
        const val FOOTER_LINE_Y = 800f
        const val FOOTER_TEXT_Y = 816f

        val DARK = Color.rgb(31, 36, 48)
        val SECONDARY = Color.rgb(102, 102, 102)
        val BLUE = Color.rgb(50, 105, 178)
        val BLUE_LIGHT = Color.rgb(237, 243, 250)
        val BORDER = Color.rgb(216, 222, 231)
        val ROW_ALT = Color.rgb(250, 250, 247)
        val PANEL = Color.rgb(246, 249, 253)
    }

    private val normal = Typeface.create("sans-serif", Typeface.NORMAL)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DARK
        textSize = 8.5f
        typeface = normal
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SECONDARY
        textSize = 7.6f
        typeface = normal
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SECONDARY
        textSize = 7.2f
        typeface = medium
    }
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = BLUE
        textSize = 8f
        typeface = bold
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DARK
        textSize = 11.5f
        typeface = bold
    }
    private val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = DARK
        textSize = 8.5f
        typeface = medium
        textAlign = Paint.Align.RIGHT
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = BORDER
        style = Paint.Style.STROKE
        strokeWidth = 0.55f
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = SECONDARY
        textSize = 7.4f
        typeface = normal
    }

    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var pageNumber = 0
    private var y = 0f

    fun write() {
        startPage(first = true)
        drawSummary()
        drawCategorySection()
        drawPaymentSection()
        drawTransactionSection()
        finishPage()
    }

    private fun startPage(first: Boolean) {
        finishPage()
        pageNumber++
        page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
        )
        canvas = page!!.canvas
        canvas!!.drawColor(Color.WHITE)
        if (first) {
            drawFirstPageHeader()
            y = 100f
        } else {
            drawCompactHeader()
            y = CONTENT_TOP_COMPACT
        }
    }

    private fun finishPage() {
        val currentPage = page ?: return
        val currentCanvas = canvas ?: return
        currentCanvas.drawLine(LEFT, FOOTER_LINE_Y, RIGHT, FOOTER_LINE_Y, borderPaint)
        footerPaint.textAlign = Paint.Align.LEFT
        currentCanvas.drawText(
            "Expense · Your money, clearly recorded.",
            LEFT,
            FOOTER_TEXT_Y,
            footerPaint,
        )
        footerPaint.textAlign = Paint.Align.RIGHT
        currentCanvas.drawText("Page $pageNumber", RIGHT, FOOTER_TEXT_Y, footerPaint)
        footerPaint.textAlign = Paint.Align.LEFT
        document.finishPage(currentPage)
        page = null
        canvas = null
    }

    private fun drawFirstPageHeader() {
        val c = canvas ?: return
        fillPaint.color = BLUE
        c.drawRoundRect(RectF(LEFT, 34f, LEFT + 34f, 68f), 8f, 8f, fillPaint)
        textPaint.apply {
            color = Color.WHITE
            textSize = 17f
            typeface = bold
            textAlign = Paint.Align.CENTER
        }
        c.drawText("₹", LEFT + 17f, 57f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT

        textPaint.apply {
            color = DARK
            textSize = 19f
            typeface = bold
        }
        c.drawText("Expense", LEFT + 44f, 52f, textPaint)
        smallPaint.apply {
            color = SECONDARY
            textSize = 8f
            typeface = normal
        }
        c.drawText("Your money, clearly recorded.", LEFT + 44f, 65f, smallPaint)

        headerPaint.textAlign = Paint.Align.RIGHT
        headerPaint.textSize = 7.5f
        c.drawText("MONTHLY EXPENSE REPORT", RIGHT, 44f, headerPaint)
        textPaint.apply {
            color = BLUE
            textSize = 16f
            typeface = bold
            textAlign = Paint.Align.RIGHT
        }
        c.drawText(Dates.reportMonth(data.month), RIGHT, 62f, textPaint)
        smallPaint.apply {
            color = SECONDARY
            textSize = 7.5f
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("Generated ${formatGeneratedAt()}", RIGHT, 76f, smallPaint)
        textPaint.textAlign = Paint.Align.LEFT
        smallPaint.textAlign = Paint.Align.LEFT
        headerPaint.textAlign = Paint.Align.LEFT

        borderPaint.color = BORDER
        c.drawLine(LEFT, 86f, RIGHT, 86f, borderPaint)
    }

    private fun drawCompactHeader() {
        val c = canvas ?: return
        textPaint.apply {
            color = DARK
            textSize = 10f
            typeface = bold
            textAlign = Paint.Align.LEFT
        }
        c.drawText("Expense", LEFT, 40f, textPaint)
        smallPaint.apply {
            color = SECONDARY
            textSize = 7.6f
            textAlign = Paint.Align.RIGHT
        }
        c.drawText(
            "${Dates.reportMonth(data.month)} · Monthly Expense Report",
            RIGHT,
            40f,
            smallPaint,
        )
        smallPaint.textAlign = Paint.Align.LEFT
        borderPaint.color = BORDER
        c.drawLine(LEFT, 52f, RIGHT, 52f, borderPaint)
    }

    private fun drawSummary() {
        val c = canvas ?: return
        val top = 100f
        val height = 68f
        val gap = 10f
        val width = (CONTENT_WIDTH - gap * 2) / 3f

        drawSummaryBox(
            left = LEFT,
            top = top,
            width = width,
            height = height,
            label = "TOTAL EXPENSES",
            value = Money.format(data.summary.totalPaise, data.currency),
            sub = Dates.reportMonth(data.month),
            valueSize = 17f,
            valueColor = BLUE,
        )
        drawSummaryBox(
            left = LEFT + width + gap,
            top = top,
            width = width,
            height = height,
            label = "TRANSACTIONS",
            value = data.summary.transactionCount.toString(),
            sub = if (data.summary.transactionCount == 1) "expense recorded" else "expenses recorded",
            valueSize = 17f,
            valueColor = DARK,
        )
        drawSummaryBox(
            left = LEFT + (width + gap) * 2,
            top = top,
            width = width,
            height = height,
            label = "AVERAGE / DAY",
            value = Money.format(data.summary.averagePerDayPaise, data.currency),
            sub = "over ${data.summary.averageDays} days",
            valueSize = 14.5f,
            valueColor = DARK,
        )
        y = top + height + 24f
    }

    private fun drawSummaryBox(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        sub: String,
        valueSize: Float,
        valueColor: Int,
    ) {
        val c = canvas ?: return
        fillPaint.color = PANEL
        c.drawRoundRect(RectF(left, top, left + width, top + height), 8f, 8f, fillPaint)
        borderPaint.color = BORDER
        c.drawRoundRect(RectF(left, top, left + width, top + height), 8f, 8f, borderPaint)

        labelPaint.color = SECONDARY
        labelPaint.textSize = 7.2f
        c.drawText(label, left + 12f, top + 17f, labelPaint)

        textPaint.apply {
            color = valueColor
            textSize = valueSize
            typeface = bold
            textAlign = Paint.Align.LEFT
        }
        drawFittedText(
            canvas = c,
            text = value,
            x = left + 12f,
            baseline = top + 42f,
            maxWidth = width - 24f,
            paint = textPaint,
            minSize = 9f,
        )
        smallPaint.apply {
            color = SECONDARY
            textSize = 7.3f
            typeface = normal
            textAlign = Paint.Align.LEFT
        }
        c.drawText(sub, left + 12f, top + 56f, smallPaint)
    }

    private fun drawCategorySection() {
        val rows = data.categoryTotals.map {
            TotalsRow(
                name = it.name,
                count = it.transactionCount,
                amountPaise = it.totalPaise,
            )
        }
        drawTotalsSection(
            title = "Spending by category",
            firstColumnTitle = "Category",
            rows = rows,
            totalCount = data.summary.transactionCount,
            totalAmount = data.summary.totalPaise,
        )
    }

    private fun drawPaymentSection() {
        val rows = data.paymentTotals.map {
            TotalsRow(
                name = it.paymentMethod,
                count = it.transactionCount,
                amountPaise = it.totalPaise,
            )
        }
        drawTotalsSection(
            title = "Spending by payment method",
            firstColumnTitle = "Payment method",
            rows = rows,
            totalCount = data.summary.transactionCount,
            totalAmount = data.summary.totalPaise,
        )
    }

    private fun drawTotalsSection(
        title: String,
        firstColumnTitle: String,
        rows: List<TotalsRow>,
        totalCount: Int,
        totalAmount: Long,
    ) {
        val rowHeight = 19f
        if (y + SECTION_TITLE_HEIGHT + TABLE_HEADER_HEIGHT + rowHeight > CONTENT_BOTTOM) {
            startPage(first = false)
        }
        drawSectionTitle(title)
        drawTotalsHeader(firstColumnTitle)

        if (rows.isEmpty()) {
            if (y + rowHeight > CONTENT_BOTTOM) {
                startPage(first = false)
                drawSectionTitle("$title (continued)")
                drawTotalsHeader(firstColumnTitle)
            }
            drawEmptyTableRow("No spending recorded.", rowHeight)
        } else {
            rows.forEach { row ->
                if (y + rowHeight > CONTENT_BOTTOM) {
                    startPage(first = false)
                    drawSectionTitle("$title (continued)")
                    drawTotalsHeader(firstColumnTitle)
                }
                drawTotalsRow(row, rowHeight)
            }
        }

        if (y + 23f > CONTENT_BOTTOM) {
            startPage(first = false)
            drawSectionTitle("$title (continued)")
            drawTotalsHeader(firstColumnTitle)
        }
        drawTotalsTotalRow(totalCount, totalAmount)
        y += 16f
    }

    private fun drawSectionTitle(title: String, subtitle: String? = null) {
        val c = canvas ?: return
        titlePaint.color = DARK
        titlePaint.textSize = 11.5f
        c.drawText(title, LEFT, y + 13f, titlePaint)
        if (subtitle != null) {
            smallPaint.apply {
                color = SECONDARY
                textSize = 7.6f
                textAlign = Paint.Align.RIGHT
            }
            c.drawText(subtitle, RIGHT, y + 13f, smallPaint)
            smallPaint.textAlign = Paint.Align.LEFT
        }
        y += SECTION_TITLE_HEIGHT
    }

    private fun drawTotalsHeader(firstColumnTitle: String) {
        val c = canvas ?: return
        fillPaint.color = BLUE_LIGHT
        c.drawRect(LEFT, y, RIGHT, y + TABLE_HEADER_HEIGHT, fillPaint)
        headerPaint.color = BLUE
        headerPaint.textSize = 8f
        headerPaint.textAlign = Paint.Align.LEFT
        c.drawText(firstColumnTitle, LEFT + 7f, y + 13.5f, headerPaint)
        headerPaint.textAlign = Paint.Align.RIGHT
        c.drawText("Transactions", LEFT + 350f - 7f, y + 13.5f, headerPaint)
        c.drawText("Amount", RIGHT - 7f, y + 13.5f, headerPaint)
        headerPaint.textAlign = Paint.Align.LEFT

        borderPaint.color = BORDER
        c.drawLine(LEFT, y, RIGHT, y, borderPaint)
        c.drawLine(LEFT, y + TABLE_HEADER_HEIGHT, RIGHT, y + TABLE_HEADER_HEIGHT, borderPaint)
        c.drawLine(LEFT + 350f, y, LEFT + 350f, y + TABLE_HEADER_HEIGHT, borderPaint)
        y += TABLE_HEADER_HEIGHT
    }

    private fun drawTotalsRow(row: TotalsRow, height: Float) {
        val c = canvas ?: return
        textPaint.apply {
            color = DARK
            textSize = 8.4f
            typeface = normal
            textAlign = Paint.Align.LEFT
        }
        c.drawText(
            ellipsize(row.name, textPaint, 350f - 14f),
            LEFT + 7f,
            y + 13.2f,
            textPaint,
        )
        textPaint.textAlign = Paint.Align.RIGHT
        c.drawText(row.count.toString(), LEFT + 350f - 7f, y + 13.2f, textPaint)
        amountPaint.color = DARK
        amountPaint.textSize = 8.4f
        c.drawText(
            Money.format(row.amountPaise, data.currency),
            RIGHT - 7f,
            y + 13.2f,
            amountPaint,
        )
        borderPaint.color = BORDER
        c.drawLine(LEFT, y + height, RIGHT, y + height, borderPaint)
        c.drawLine(LEFT + 350f, y, LEFT + 350f, y + height, borderPaint)
        y += height
    }

    private fun drawTotalsTotalRow(count: Int, amount: Long) {
        val c = canvas ?: return
        val height = 23f
        fillPaint.color = BLUE_LIGHT
        c.drawRect(LEFT, y, RIGHT, y + height, fillPaint)
        textPaint.apply {
            color = BLUE
            textSize = 8.7f
            typeface = bold
            textAlign = Paint.Align.LEFT
        }
        c.drawText("Total", LEFT + 7f, y + 15f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        c.drawText(count.toString(), LEFT + 350f - 7f, y + 15f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        amountPaint.color = BLUE
        amountPaint.textSize = 9f
        amountPaint.typeface = bold
        c.drawText(Money.format(amount, data.currency), RIGHT - 7f, y + 15f, amountPaint)
        amountPaint.typeface = medium
        borderPaint.color = BORDER
        c.drawLine(LEFT, y, RIGHT, y, borderPaint)
        c.drawLine(LEFT, y + height, RIGHT, y + height, borderPaint)
        c.drawLine(LEFT + 350f, y, LEFT + 350f, y + height, borderPaint)
        y += height
    }

    private fun drawTransactionSection() {
        val rows = data.expenses
        val layouts = rows.map { buildTransactionLayouts(it) }
        val heights = layouts.map { it.height }

        val minRow = heights.minOrNull() ?: 22f
        val firstSpace = CONTENT_BOTTOM - y
        val firstRowSpace = if (
            firstSpace >= SECTION_TITLE_HEIGHT + TABLE_HEADER_HEIGHT + minRow
        ) {
            firstSpace - SECTION_TITLE_HEIGHT - TABLE_HEADER_HEIGHT
        } else {
            0f
        }
        val otherRowSpace = CONTENT_BOTTOM - CONTENT_TOP_COMPACT -
            SECTION_TITLE_HEIGHT - TABLE_HEADER_HEIGHT
        val pages = PdfPagination.paginate(heights, firstRowSpace, otherRowSpace)

        if (pages.isEmpty()) {
            if (y + SECTION_TITLE_HEIGHT + TABLE_HEADER_HEIGHT + 24f > CONTENT_BOTTOM) {
                startPage(first = false)
            }
            drawSectionTitle("Transactions", "${rows.size} records")
            drawTransactionHeader()
            drawEmptyTableRow("No expenses recorded in this month.", 24f)
        } else {
            if (firstRowSpace <= 0f) {
                startPage(first = false)
            }
            pages.forEachIndexed { pageIndex, indices ->
                if (pageIndex > 0) startPage(first = false)
                drawSectionTitle(
                    if (pageIndex == 0) "Transactions" else "Transactions (continued)",
                    "${rows.size} records",
                )
                drawTransactionHeader()
                indices.forEach { rowIndex ->
                    drawTransactionRow(rows[rowIndex], layouts[rowIndex], rowIndex)
                }
            }
        }

        if (y + 50f > CONTENT_BOTTOM) {
            startPage(first = false)
        }
        drawGrandTotal()
    }

    private fun drawTransactionHeader() {
        val c = canvas ?: return
        val widths = transactionColumns()
        fillPaint.color = BLUE_LIGHT
        c.drawRect(LEFT, y, RIGHT, y + TABLE_HEADER_HEIGHT, fillPaint)
        headerPaint.color = BLUE
        headerPaint.textSize = 7.8f
        headerPaint.textAlign = Paint.Align.LEFT
        var x = LEFT
        widths.forEach { column ->
            if (column.align == Paint.Align.RIGHT) {
                headerPaint.textAlign = Paint.Align.RIGHT
                c.drawText(
                    column.title,
                    x + column.width - 4f,
                    y + 13.2f,
                    headerPaint,
                )
            } else {
                headerPaint.textAlign = Paint.Align.LEFT
                c.drawText(column.title, x + 4f, y + 13.2f, headerPaint)
            }
            x += column.width
        }
        headerPaint.textAlign = Paint.Align.LEFT

        borderPaint.color = BORDER
        c.drawLine(LEFT, y, RIGHT, y, borderPaint)
        c.drawLine(LEFT, y + TABLE_HEADER_HEIGHT, RIGHT, y + TABLE_HEADER_HEIGHT, borderPaint)
        x = LEFT
        widths.dropLast(1).forEach { column ->
            x += column.width
            c.drawLine(x, y, x, y + TABLE_HEADER_HEIGHT, borderPaint)
        }
        y += TABLE_HEADER_HEIGHT
    }

    private fun drawTransactionRow(
        expense: Expense,
        layout: TransactionLayout,
        rowIndex: Int,
    ) {
        val c = canvas ?: return
        val widths = transactionColumns()
        val height = layout.height

        if (rowIndex % 2 == 1) {
            fillPaint.color = ROW_ALT
            c.drawRect(LEFT, y, RIGHT, y + height, fillPaint)
        }

        textPaint.apply {
            color = DARK
            textSize = 8.1f
            typeface = normal
            textAlign = Paint.Align.LEFT
        }
        c.drawText(Dates.reportDate(expense.date), LEFT + 4f, y + 13.2f, textPaint)

        var x = LEFT + widths[0].width
        drawLayout(c, layout.description, x + 4f, y + 4f)
        x += widths[1].width
        drawLayout(c, layout.category, x + 4f, y + 4f)
        x += widths[2].width
        drawLayout(c, layout.payment, x + 4f, y + 4f)
        x += widths[3].width

        amountPaint.color = DARK
        amountPaint.textSize = 8.4f
        amountPaint.typeface = medium
        c.drawText(
            Money.format(expense.amountPaise, data.currency),
            x + widths[4].width - 4f,
            y + 13.2f,
            amountPaint,
        )

        borderPaint.color = BORDER
        c.drawLine(LEFT, y + height, RIGHT, y + height, borderPaint)
        var lineX = LEFT
        widths.dropLast(1).forEach { column ->
            lineX += column.width
            c.drawLine(lineX, y, lineX, y + height, borderPaint)
        }
        y += height
    }

    private fun drawGrandTotal() {
        val c = canvas ?: return
        val top = y
        val height = 42f
        fillPaint.color = BLUE_LIGHT
        c.drawRoundRect(RectF(LEFT, top, RIGHT, top + height), 7f, 7f, fillPaint)
        fillPaint.color = BLUE
        c.drawRoundRect(RectF(LEFT, top, LEFT + 3.5f, top + height), 2f, 2f, fillPaint)

        textPaint.apply {
            color = DARK
            textSize = 10f
            typeface = bold
            textAlign = Paint.Align.LEFT
        }
        c.drawText("Grand total", LEFT + 14f, top + 20f, textPaint)
        smallPaint.apply {
            color = SECONDARY
            textSize = 7.5f
            typeface = normal
            textAlign = Paint.Align.LEFT
        }
        c.drawText(
            "${data.summary.transactionCount} transactions · ${Dates.reportMonth(data.month)}",
            LEFT + 14f,
            top + 32f,
            smallPaint,
        )
        amountPaint.color = BLUE
        amountPaint.textSize = 13f
        amountPaint.typeface = bold
        drawFittedText(
            canvas = c,
            text = Money.format(data.summary.totalPaise, data.currency),
            x = RIGHT - 12f,
            baseline = top + 27f,
            maxWidth = 250f,
            paint = amountPaint,
            minSize = 9f,
        )
        amountPaint.typeface = medium
        y += height + 8f
    }

    private fun drawEmptyTableRow(message: String, height: Float) {
        val c = canvas ?: return
        textPaint.apply {
            color = SECONDARY
            textSize = 8.4f
            typeface = Typeface.create("sans-serif", Typeface.ITALIC)
            textAlign = Paint.Align.LEFT
        }
        c.drawText(message, LEFT + 7f, y + 15f, textPaint)
        borderPaint.color = BORDER
        c.drawLine(LEFT, y + height, RIGHT, y + height, borderPaint)
        y += height
    }

    private fun buildTransactionLayouts(expense: Expense): TransactionLayout {
        val widths = transactionColumns()
        val descriptionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK
            textSize = 8.3f
            typeface = normal
        }
        val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK
            textSize = 7.9f
            typeface = normal
        }
        val description = buildLayout(
            expense.description,
            descriptionPaint,
            widths[1].width - 8f,
            maxLines = 3,
        )
        val category = buildLayout(
            expense.categoryName,
            detailPaint,
            widths[2].width - 8f,
            maxLines = 2,
        )
        val payment = buildLayout(
            expense.paymentMethod,
            detailPaint,
            widths[3].width - 8f,
            maxLines = 2,
        )
        val lineHeight = 12f
        val height = max(
            max(description.layout.height.toFloat(), category.layout.height.toFloat()),
            max(payment.layout.height.toFloat(), lineHeight),
        ) + 8f
        return TransactionLayout(
            description = description,
            category = category,
            payment = payment,
            height = height.coerceAtLeast(21f),
        )
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Float,
        maxLines: Int,
    ): MeasuredLayout {
        val layout = StaticLayout.Builder.obtain(
            text,
            0,
            text.length,
            paint,
            width.toInt().coerceAtLeast(1),
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        return MeasuredLayout(layout)
    }

    private fun drawLayout(c: Canvas, measured: MeasuredLayout, x: Float, top: Float) {
        c.save()
        c.translate(x, top)
        measured.layout.draw(c)
        c.restore()
    }

    private fun transactionColumns(): List<TableColumn> = listOf(
        TableColumn("Date", 62f, Paint.Align.LEFT),
        TableColumn("Description", 176f, Paint.Align.LEFT),
        TableColumn("Category", 108f, Paint.Align.LEFT),
        TableColumn("Payment", 82f, Paint.Align.LEFT),
        TableColumn("Amount", 87f, Paint.Align.RIGHT),
    )

    private fun ellipsize(text: String, paint: Paint, width: Float): String {
        if (paint.measureText(text) <= width) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > width) {
            end--
        }
        return if (end <= 0) ellipsis else text.substring(0, end).trimEnd() + ellipsis
    }

    private fun drawFittedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        maxWidth: Float,
        paint: Paint,
        minSize: Float,
    ) {
        val originalSize = paint.textSize
        val originalAlign = paint.textAlign
        while (paint.measureText(text) > maxWidth && paint.textSize > minSize) {
            paint.textSize -= 0.4f
        }
        canvas.drawText(text, x, baseline, paint)
        paint.textSize = originalSize
        paint.textAlign = originalAlign
    }

    private fun formatGeneratedAt(): String =
        data.generatedAt.format(
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH),
        )

    private data class TableColumn(
        val title: String,
        val width: Float,
        val align: Paint.Align,
    )

    private data class TotalsRow(
        val name: String,
        val count: Int,
        val amountPaise: Long,
    )

    private data class MeasuredLayout(
        val layout: StaticLayout,
    ) {
        val height: Float get() = layout.height.toFloat()
    }

    private data class TransactionLayout(
        val description: MeasuredLayout,
        val category: MeasuredLayout,
        val payment: MeasuredLayout,
        val height: Float,
    )
}
