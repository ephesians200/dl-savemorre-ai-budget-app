package com.datalink.savemorre.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Base64
import androidx.core.content.FileProvider
import com.datalink.savemorre.data.models.*
import com.datalink.savemorre.data.repository.SaveMorreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Snapshot of everything a report needs, fetched once and reused across CSV/HTML/DOCX. */
data class ReportData(
    val profile: UserProfile?,
    val categories: List<BudgetCategory>,
    val expenses: List<Expense>,
    val goals: List<SavingsGoal>,
    val generatedAt: String = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy"))
)

/**
 * Builds and shares SaveMorre's exportable financial report in three formats:
 * a raw CSV of the expense ledger, a polished self-contained HTML report, and
 * a real Word (.docx) document — the latter two include a category pie chart
 * and a 6-month trend bar chart, rendered natively with android.graphics so
 * no extra charting/document libraries are required.
 */
object ReportExporter {

    private const val CHART_W = 640
    private const val BAR_CHART_H = 400

    // ── Public entry points ─────────────────────────────────────────────────

    suspend fun exportCsv(context: Context): Result<Unit> = runCatching {
        val data  = loadReportData()
        val bytes = buildCsv(data).toByteArray(Charsets.UTF_8)
        saveAndShare(context, "SaveMorre_Expenses_${LocalDate.now()}.csv", "text/csv", bytes)
    }

    suspend fun exportHtml(context: Context): Result<Unit> = runCatching {
        val data   = loadReportData()
        val pieBmp = withContext(Dispatchers.Default) { renderPieChart(data) }
        val barBmp = withContext(Dispatchers.Default) { renderBarChart(data) }
        val html   = buildHtmlString(data, bitmapToBase64(pieBmp), bitmapToBase64(barBmp))
        saveAndShare(context, "SaveMorre_Report_${LocalDate.now()}.html", "text/html", html.toByteArray(Charsets.UTF_8))
    }

    suspend fun exportDocx(context: Context): Result<Unit> = runCatching {
        val data   = loadReportData()
        val pieBmp = withContext(Dispatchers.Default) { renderPieChart(data) }
        val barBmp = withContext(Dispatchers.Default) { renderBarChart(data) }
        val bytes  = withContext(Dispatchers.Default) {
            buildDocxBytes(
                data,
                bitmapToPngBytes(pieBmp), pieBmp.width to pieBmp.height,
                bitmapToPngBytes(barBmp), barBmp.width to barBmp.height
            )
        }
        saveAndShare(
            context, "SaveMorre_Report_${LocalDate.now()}.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", bytes
        )
    }

    // ── Data loading ─────────────────────────────────────────────────────────

    private suspend fun loadReportData(): ReportData = withContext(Dispatchers.IO) {
        ReportData(
            profile    = SaveMorreRepository.getProfile(),
            categories = SaveMorreRepository.getCategories(),
            expenses   = SaveMorreRepository.getAllExpenses(),
            goals      = SaveMorreRepository.getSavingsGoals()
        )
    }

    // ── CSV ──────────────────────────────────────────────────────────────────

    private fun buildCsv(data: ReportData): String {
        val currency = data.profile?.currency ?: "GHS"
        val catLookup = data.categories.associateBy { it.id }
        val sb = StringBuilder("Date,Description,Category,Amount,Currency\n")
        data.expenses.sortedByDescending { it.date }.forEach { exp ->
            val catName = catLookup[exp.categoryId]?.name ?: "Uncategorised"
            sb.append(csvEscape(exp.date)).append(',')
              .append(csvEscape(exp.description)).append(',')
              .append(csvEscape(catName)).append(',')
              .append("%.2f".format(exp.amount)).append(',')
              .append(currency).append('\n')
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String =
        if (value.contains(",") || value.contains("\"") || value.contains("\n"))
            "\"${value.replace("\"", "\"\"")}\""
        else value

    // ── Chart rendering (android.graphics — no extra dependency needed) ───────

    private fun renderPieChart(data: ReportData): Bitmap {
        val catLookup = data.categories.associateBy { it.id }
        val totals = data.expenses.groupBy { it.categoryId }
            .mapValues { (_, exps) -> exps.sumOf { it.amount } }
            .filterValues { it > 0 }
            .entries.sortedByDescending { it.value }

        val height = (110 + totals.size.coerceAtLeast(1) * 26).coerceAtLeast(320)
        val bmp = Bitmap.createBitmap(CHART_W, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 26f; isFakeBoldText = true
        }
        canvas.drawText("Spending by Category (All-Time)", 24f, 40f, titlePaint)

        if (totals.isEmpty()) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 18f }
            canvas.drawText("No expense data yet", 24f, 90f, p)
            return bmp
        }

        val total = totals.sumOf { it.value }
        val cx = 190f; val cy = 200f; val radius = 130f
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        var startAngle = -90f
        val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 17f; color = Color.parseColor("#111827") }

        totals.forEachIndexed { i, (catId, amt) ->
            val name  = catLookup[catId]?.name ?: "Uncategorised"
            val color = runCatching { Color.parseColor(catLookup[catId]?.color ?: "#94a3b8") }.getOrDefault(Color.GRAY)
            val sweep = (amt / total * 360.0).toFloat()
            slicePaint.color = color
            canvas.drawArc(rect, startAngle, sweep.coerceAtLeast(0.5f), true, slicePaint)
            startAngle += sweep

            val legendY = 72f + i * 26f
            val swatch = Paint().apply { this.color = color }
            canvas.drawRect(400f, legendY - 14f, 416f, legendY + 2f, swatch)
            val pct = amt / total * 100.0
            canvas.drawText("$name — %.0f%%".format(pct), 424f, legendY, legendPaint)
        }
        return bmp
    }

    private fun renderBarChart(data: ReportData): Bitmap {
        val bmp = Bitmap.createBitmap(CHART_W, BAR_CHART_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val today = LocalDate.now()
        val fmtYm    = DateTimeFormatter.ofPattern("yyyy-MM")
        val fmtLabel = DateTimeFormatter.ofPattern("MMM yy")
        val months = (5 downTo 0).map { today.minusMonths(it.toLong()).format(fmtYm) }
        val labels = (5 downTo 0).map { today.minusMonths(it.toLong()).format(fmtLabel) }
        val totalsByMonth = months.map { ym -> data.expenses.filter { it.date.startsWith(ym) }.sumOf { it.amount } }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 26f; isFakeBoldText = true
        }
        canvas.drawText("Monthly Spending Trend (Last 6 Months)", 24f, 40f, titlePaint)

        val maxVal = (totalsByMonth.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
        val left = 60f; val right = CHART_W - 40f; val bottom = BAR_CHART_H - 60f; val top = 80f
        val slotWidth = (right - left) / totalsByMonth.size
        val barWidth  = slotWidth * 0.5f

        val axisPaint = Paint().apply { color = Color.parseColor("#cbd5e1"); strokeWidth = 2f }
        canvas.drawLine(left, top, left, bottom, axisPaint)
        canvas.drawLine(left, bottom, right, bottom, axisPaint)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22c55e") }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#374151"); textSize = 16f; textAlign = Paint.Align.CENTER
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827"); textSize = 13f; textAlign = Paint.Align.CENTER
        }

        totalsByMonth.forEachIndexed { i, amt ->
            val barHeight = ((amt / maxVal) * (bottom - top)).toFloat()
            val barLeft = left + i * slotWidth + (slotWidth - barWidth) / 2
            val barTop  = bottom - barHeight
            canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, bottom), 6f, 6f, barPaint)
            canvas.drawText(labels[i], barLeft + barWidth / 2, bottom + 24f, labelPaint)
            if (amt > 0) canvas.drawText("%.0f".format(amt), barLeft + barWidth / 2, barTop - 8f, valuePaint)
        }
        return bmp
    }

    private fun bitmapToPngBytes(bmp: Bitmap): ByteArray =
        ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    private fun bitmapToBase64(bmp: Bitmap): String =
        Base64.encodeToString(bitmapToPngBytes(bmp), Base64.NO_WRAP)

    // ── HTML report ──────────────────────────────────────────────────────────

    private fun buildHtmlString(data: ReportData, pieB64: String, barB64: String): String {
        val sym = currencySymbol(data.profile?.currency ?: "GHS")
        val thisMonthStr    = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val totalBudget     = data.categories.sumOf { it.monthlyLimit }
        val thisMonthSpent  = data.expenses.filter { it.date.startsWith(thisMonthStr) }.sumOf { it.amount }
        val totalSpentAllTime = data.expenses.sumOf { it.amount }
        val totalSaved  = data.goals.sumOf { it.savedAmount }
        val totalTarget = data.goals.sumOf { it.targetAmount }
        val catLookup   = data.categories.associateBy { it.id }

        val categoryRows = data.categories.joinToString("") { cat ->
            val spent = data.expenses.filter { it.categoryId == cat.id && it.date.startsWith(thisMonthStr) }.sumOf { it.amount }
            val remaining = cat.monthlyLimit - spent
            "<tr><td>${cat.icon} ${htmlEscape(cat.name)}</td><td>$sym${"%,.2f".format(cat.monthlyLimit)}</td>" +
            "<td>$sym${"%,.2f".format(spent)}</td><td class=\"${if (remaining < 0) "neg" else ""}\">$sym${"%,.2f".format(remaining)}</td></tr>"
        }

        val goalRows = data.goals.joinToString("") { g ->
            val pct = if (g.targetAmount > 0) (g.savedAmount / g.targetAmount * 100) else 0.0
            "<tr><td>${g.icon} ${htmlEscape(g.name)}</td><td>$sym${"%,.2f".format(g.targetAmount)}</td>" +
            "<td>$sym${"%,.2f".format(g.savedAmount)}</td><td>${pct.toInt()}%</td><td>${g.deadline ?: "—"}</td></tr>"
        }

        val expenseRows = data.expenses.sortedByDescending { it.date }.joinToString("") { exp ->
            val catName = catLookup[exp.categoryId]?.name ?: "Uncategorised"
            "<tr><td>${exp.date}</td><td>${htmlEscape(exp.description)}</td><td>${htmlEscape(catName)}</td><td>$sym${"%,.2f".format(exp.amount)}</td></tr>"
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>SaveMorre Financial Report</title>
<style>
  body { font-family: -apple-system, Segoe UI, Roboto, Arial, sans-serif; background:#f8fafc; color:#111827; margin:0; padding:0; }
  .wrap { max-width: 960px; margin: 0 auto; padding: 32px 24px 64px; }
  header { display:flex; align-items:center; gap:12px; margin-bottom: 4px; }
  header .logo { width:40px; height:40px; border-radius:10px; background:linear-gradient(135deg,#22c55e,#16a34a); display:flex; align-items:center; justify-content:center; font-size:20px; }
  h1 { font-size: 26px; margin:0; }
  .meta { color:#6b7280; font-size:13px; margin-top:4px; margin-bottom: 28px; }
  .kpis { display:grid; grid-template-columns: repeat(auto-fit, minmax(160px,1fr)); gap:14px; margin-bottom: 32px; }
  .kpi { background:#fff; border:1px solid #e5e7eb; border-radius:14px; padding:16px; }
  .kpi .label { font-size:12px; color:#6b7280; }
  .kpi .value { font-size:20px; font-weight:800; margin-top:4px; color:#16a34a; }
  section { background:#fff; border:1px solid #e5e7eb; border-radius:16px; padding:20px; margin-bottom:24px; }
  section h2 { font-size:16px; margin:0 0 14px; }
  img.chart { max-width:100%; border-radius:8px; }
  table { width:100%; border-collapse: collapse; font-size:13px; }
  th, td { text-align:left; padding:8px 10px; border-bottom:1px solid #f1f5f9; }
  th { background:#f0fdf4; color:#166534; font-weight:700; }
  td.neg { color:#ef4444; font-weight:600; }
  footer { text-align:center; color:#9ca3af; font-size:11px; margin-top: 24px; }
  @media print { body { background:#fff; } section { box-shadow:none; } }
</style>
</head>
<body>
<div class="wrap">
  <header>
    <div class="logo">💰</div>
    <div><h1>SaveMorre Financial Report</h1></div>
  </header>
  <div class="meta">Generated on ${data.generatedAt} for ${htmlEscape(data.profile?.fullName ?: "SaveMorre User")}</div>

  <div class="kpis">
    <div class="kpi"><div class="label">Monthly Budget</div><div class="value">$sym${"%,.0f".format(totalBudget)}</div></div>
    <div class="kpi"><div class="label">Spent This Month</div><div class="value">$sym${"%,.0f".format(thisMonthSpent)}</div></div>
    <div class="kpi"><div class="label">Total Spent (All-Time)</div><div class="value">$sym${"%,.0f".format(totalSpentAllTime)}</div></div>
    <div class="kpi"><div class="label">Expenses Logged</div><div class="value">${data.expenses.size}</div></div>
    <div class="kpi"><div class="label">Savings Progress</div><div class="value">$sym${"%,.0f".format(totalSaved)} / $sym${"%,.0f".format(totalTarget)}</div></div>
  </div>

  <section>
    <h2>Spending by Category (All-Time)</h2>
    <img class="chart" src="data:image/png;base64,$pieB64" alt="Spending by category chart">
  </section>

  <section>
    <h2>Monthly Spending Trend</h2>
    <img class="chart" src="data:image/png;base64,$barB64" alt="Monthly spending trend chart">
  </section>

  <section>
    <h2>Budget Categories</h2>
    ${if (data.categories.isEmpty()) "<p style=\"color:#9ca3af\">No budget categories set up yet.</p>"
      else "<table><thead><tr><th>Category</th><th>Monthly Limit</th><th>Spent This Month</th><th>Remaining</th></tr></thead><tbody>$categoryRows</tbody></table>"}
  </section>

  <section>
    <h2>Savings Goals</h2>
    ${if (data.goals.isEmpty()) "<p style=\"color:#9ca3af\">No savings goals set up yet.</p>"
      else "<table><thead><tr><th>Goal</th><th>Target</th><th>Saved</th><th>Progress</th><th>Deadline</th></tr></thead><tbody>$goalRows</tbody></table>"}
  </section>

  <section>
    <h2>Full Expense History (${data.expenses.size} transactions)</h2>
    ${if (data.expenses.isEmpty()) "<p style=\"color:#9ca3af\">No expenses logged yet.</p>"
      else "<table><thead><tr><th>Date</th><th>Description</th><th>Category</th><th>Amount</th></tr></thead><tbody>$expenseRows</tbody></table>"}
  </section>

  <footer>Generated automatically by the SaveMorre app · For personal record-keeping only</footer>
</div>
</body>
</html>
""".trimIndent()
    }

    private fun htmlEscape(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    // ── DOCX report (hand-built OOXML — no external library needed) ───────────

    private fun xmlEscape(s: String): String = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun wHeading(text: String, level: Int): String {
        val sz = when (level) { 1 -> 36; 2 -> 28; else -> 24 }
        return "<w:p><w:pPr><w:spacing w:before=\"240\" w:after=\"120\"/></w:pPr><w:r>" +
            "<w:rPr><w:b/><w:sz w:val=\"$sz\"/><w:color w:val=\"166534\"/></w:rPr>" +
            "<w:t xml:space=\"preserve\">${xmlEscape(text)}</w:t></w:r></w:p>"
    }

    private fun wParagraph(text: String, colorHex: String? = null): String {
        val rPr = buildString {
            append("<w:rPr><w:sz w:val=\"20\"/>")
            if (colorHex != null) append("<w:color w:val=\"$colorHex\"/>")
            append("</w:rPr>")
        }
        return "<w:p><w:r>$rPr<w:t xml:space=\"preserve\">${xmlEscape(text)}</w:t></w:r></w:p>"
    }

    private fun wTable(headers: List<String>, rows: List<List<String>>): String {
        val tblPr = "<w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblBorders>" +
            "<w:top w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:left w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
            "<w:bottom w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:right w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
            "<w:insideH w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/><w:insideV w:val=\"single\" w:sz=\"4\" w:color=\"CBD5E1\"/>" +
            "</w:tblBorders></w:tblPr>"
        val headerRow = "<w:tr>" + headers.joinToString("") { h ->
            "<w:tc><w:tcPr><w:shd w:val=\"clear\" w:fill=\"DCFCE7\"/></w:tcPr><w:p><w:r>" +
            "<w:rPr><w:b/><w:sz w:val=\"18\"/></w:rPr><w:t xml:space=\"preserve\">${xmlEscape(h)}</w:t></w:r></w:p></w:tc>"
        } + "</w:tr>"
        val bodyRows = rows.joinToString("") { row ->
            "<w:tr>" + row.joinToString("") { cell ->
                "<w:tc><w:p><w:r><w:rPr><w:sz w:val=\"18\"/></w:rPr>" +
                "<w:t xml:space=\"preserve\">${xmlEscape(cell)}</w:t></w:r></w:p></w:tc>"
            } + "</w:tr>"
        }
        return "<w:tbl>$tblPr$headerRow$bodyRows</w:tbl><w:p/>"
    }

    private fun wImage(relId: String, widthPx: Int, heightPx: Int, docPrId: Int, name: String): String {
        val emuPerPx = 9525
        val cx = widthPx * emuPerPx
        val cy = heightPx * emuPerPx
        return "<w:p><w:r><w:drawing>" +
            "<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">" +
            "<wp:extent cx=\"$cx\" cy=\"$cy\"/><wp:docPr id=\"$docPrId\" name=\"$name\"/>" +
            "<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\">" +
            "<a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<pic:nvPicPr><pic:cNvPr id=\"$docPrId\" name=\"$name\"/><pic:cNvPicPr/></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"$relId\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"/>" +
            "<a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm>" +
            "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>" +
            "</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"
    }

    private fun documentXml(bodyContentXml: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
    xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
    xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"
    xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<w:body>
$bodyContentXml
<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr>
</w:body>
</w:document>"""

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Default Extension="png" ContentType="image/png"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private fun documentRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rIdImg1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image1.png"/>
<Relationship Id="rIdImg2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image2.png"/>
</Relationships>"""

    private fun buildDocxBytes(
        data: ReportData,
        pieBytes: ByteArray, pieDim: Pair<Int, Int>,
        barBytes: ByteArray, barDim: Pair<Int, Int>
    ): ByteArray {
        val sym = currencySymbol(data.profile?.currency ?: "GHS")
        val thisMonthStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"))
        val totalBudget = data.categories.sumOf { it.monthlyLimit }
        val thisMonthSpent = data.expenses.filter { it.date.startsWith(thisMonthStr) }.sumOf { it.amount }
        val totalSpentAllTime = data.expenses.sumOf { it.amount }
        val totalSaved = data.goals.sumOf { it.savedAmount }
        val totalTarget = data.goals.sumOf { it.targetAmount }
        val catLookup = data.categories.associateBy { it.id }

        val body = StringBuilder()
        body.append(wHeading("SaveMorre Financial Report", 1))
        body.append(wParagraph("Generated on ${data.generatedAt} for ${data.profile?.fullName ?: "SaveMorre User"}", "6B7280"))
        body.append(wParagraph(" "))

        body.append(wHeading("Executive Summary", 2))
        body.append(wTable(
            listOf("Metric", "Value"),
            listOf(
                listOf("Monthly Budget", "$sym${"%,.2f".format(totalBudget)}"),
                listOf("Spent This Month", "$sym${"%,.2f".format(thisMonthSpent)}"),
                listOf("Total Spent (All-Time)", "$sym${"%,.2f".format(totalSpentAllTime)}"),
                listOf("Expenses Logged", "${data.expenses.size}"),
                listOf("Budget Categories", "${data.categories.size}"),
                listOf("Savings Goals", "${data.goals.size}"),
                listOf("Total Saved Toward Goals", "$sym${"%,.2f".format(totalSaved)} of $sym${"%,.2f".format(totalTarget)}")
            )
        ))

        body.append(wHeading("Spending by Category (All-Time)", 2))
        body.append(wImage("rIdImg1", pieDim.first, pieDim.second, 1, "PieChart"))

        body.append(wHeading("Monthly Spending Trend", 2))
        body.append(wImage("rIdImg2", barDim.first, barDim.second, 2, "BarChart"))

        body.append(wHeading("Budget Categories", 2))
        body.append(
            if (data.categories.isEmpty()) wParagraph("No budget categories set up yet.")
            else wTable(
                listOf("Category", "Monthly Limit", "Spent This Month", "Remaining"),
                data.categories.map { cat ->
                    val spent = data.expenses.filter { it.categoryId == cat.id && it.date.startsWith(thisMonthStr) }.sumOf { it.amount }
                    listOf(cat.name, "$sym${"%,.2f".format(cat.monthlyLimit)}", "$sym${"%,.2f".format(spent)}", "$sym${"%,.2f".format(cat.monthlyLimit - spent)}")
                }
            )
        )

        body.append(wHeading("Savings Goals", 2))
        body.append(
            if (data.goals.isEmpty()) wParagraph("No savings goals set up yet.")
            else wTable(
                listOf("Goal", "Target", "Saved", "Progress", "Deadline"),
                data.goals.map { g ->
                    val pct = if (g.targetAmount > 0) (g.savedAmount / g.targetAmount * 100) else 0.0
                    listOf(g.name, "$sym${"%,.2f".format(g.targetAmount)}", "$sym${"%,.2f".format(g.savedAmount)}", "${pct.toInt()}%", g.deadline ?: "—")
                }
            )
        )

        body.append(wHeading("Full Expense History", 2))
        body.append(
            if (data.expenses.isEmpty()) wParagraph("No expenses logged yet.")
            else wTable(
                listOf("Date", "Description", "Category", "Amount"),
                data.expenses.sortedByDescending { it.date }.map { exp ->
                    listOf(exp.date, exp.description, catLookup[exp.categoryId]?.name ?: "Uncategorised", "$sym${"%,.2f".format(exp.amount)}")
                }
            )
        )

        body.append(wParagraph(" "))
        body.append(wParagraph("Generated automatically by the SaveMorre app. This report is for personal record-keeping only.", "9CA3AF"))

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun entry(name: String, content: ByteArray) {
                zip.putNextEntry(ZipEntry(name)); zip.write(content); zip.closeEntry()
            }
            entry("[Content_Types].xml", contentTypesXml().toByteArray(Charsets.UTF_8))
            entry("_rels/.rels", rootRelsXml().toByteArray(Charsets.UTF_8))
            entry("word/document.xml", documentXml(body.toString()).toByteArray(Charsets.UTF_8))
            entry("word/_rels/document.xml.rels", documentRelsXml().toByteArray(Charsets.UTF_8))
            entry("word/media/image1.png", pieBytes)
            entry("word/media/image2.png", barBytes)
        }
        return baos.toByteArray()
    }

    // ── Save to cache + hand off to the system share sheet ─────────────────────

    private suspend fun saveAndShare(context: Context, fileName: String, mimeType: String, bytes: ByteArray) {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { it.write(bytes) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share SaveMorre report"))
        }
    }
}
