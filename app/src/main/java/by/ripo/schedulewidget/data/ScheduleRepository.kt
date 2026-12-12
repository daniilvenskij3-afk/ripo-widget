package by.ripo.schedulewidget.data

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class ScheduleRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun fetchAndParse(group: String): GroupSchedule {
        val nowStr = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
        return try {
            val pageRequest = Request.Builder()
                .url(SCHEDULE_PAGE_URL)
                .header("User-Agent", "Mozilla/5.0 (Android; RipoScheduleWidget)")
                .build()

            val html = client.newCall(pageRequest).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return GroupSchedule(group, "", "", nowStr, emptyList(), "Ошибка сайта: HTTP ${resp.code}")
                }
                resp.body?.string() ?: ""
            }

            val pdfUrl = findSchedulePdfUrl(html)
                ?: return GroupSchedule(group, "", "", nowStr, emptyList(), "PDF-файл расписания не найден на странице")

            val pdfBytes = client.newCall(
                Request.Builder()
                    .url(pdfUrl)
                    .header("User-Agent", "Mozilla/5.0 (Android; RipoScheduleWidget)")
                    .build()
            ).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return GroupSchedule(group, "", pdfUrl, nowStr, emptyList(), "Ошибка загрузки PDF: HTTP ${resp.code}")
                }
                resp.body?.bytes() ?: ByteArray(0)
            }

            val text = extractPdfText(pdfBytes)
            val dateTitle = ScheduleParser.extractDateTitle(text)
            val lessons = ScheduleParser.parseForGroup(text, group)

            GroupSchedule(
                group = group,
                dateTitle = dateTitle,
                pdfUrl = pdfUrl,
                updatedAt = nowStr,
                lessons = lessons,
                error = null
            )
        } catch (e: Exception) {
            GroupSchedule(
                group = group,
                dateTitle = "",
                pdfUrl = "",
                updatedAt = nowStr,
                lessons = emptyList(),
                error = e.localizedMessage ?: "Ошибка сети"
            )
        }
    }

    private fun findSchedulePdfUrl(html: String): String? {
        val doc = Jsoup.parse(html, SCHEDULE_PAGE_URL)
        val links = doc.select("a[href]")

        // Ищем ссылки на PDF в контенте страницы (приоритет: deti / дети / Скачать)
        val pdfLinks = links.mapNotNull { el ->
            val href = el.absUrl("href")
            if (href.endsWith(".pdf", ignoreCase = true) || href.contains(".pdf?", ignoreCase = true)) {
                Pair(el.text().trim(), href)
            } else null
        }

        return pdfLinks.firstOrNull { (text, href) ->
            href.contains("deti", ignoreCase = true) ||
                text.contains("дети", ignoreCase = true) ||
                text.contains("Скачать", ignoreCase = true)
        }?.second ?: pdfLinks.firstOrNull()?.second
    }

    private fun extractPdfText(bytes: ByteArray): String {
        ByteArrayInputStream(bytes).use { input ->
            PDDocument.load(input).use { doc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                return stripper.getText(doc)
            }
        }
    }

    companion object {
        const val SCHEDULE_PAGE_URL = "https://college-ripo.by/uchashhimsya/zameny-v-raspisanii/"
    }
}
