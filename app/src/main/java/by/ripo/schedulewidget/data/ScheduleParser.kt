package by.ripo.schedulewidget.data

object ScheduleParser {

    private val GROUP_REGEX = Regex("^\\d{3}[А-Яа-яA-Za-z]?$")
    private val DATE_LINE_REGEX = Regex("РАСПИСАНИЕ\\s+НА\\s+(.+)", RegexOption.IGNORE_CASE)

    fun extractDateTitle(fullText: String): String {
        val lines = fullText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for (i in lines.indices) {
            val line = lines[i]
            val m = DATE_LINE_REGEX.find(line)
            if (m != null) {
                val tail = m.groupValues[1].trim()
                if (tail.isNotEmpty()) return tail
                if (i + 1 < lines.size) return lines[i + 1].trim()
            }
        }
        return "Актуальное расписание"
    }

    fun parseForGroup(fullText: String, targetGroup: String): List<LessonItem> {
        val normalizedTarget = targetGroup.trim()
        val lines = fullText.lines()
        val result = mutableListOf<LessonItem>()

        var inGroup = false
        var lastLessonNumber = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            // Пропускаем рамки таблицы и заголовки страниц
            if (line.startsWith("┌") || line.startsWith("└") || line.startsWith("├")) {
                continue
            }
            if (line.startsWith("Page ", ignoreCase = true) ||
                line.contains("РАСПИСАНИЕ НА", ignoreCase = true) ||
                line.contains("Предмет") && line.contains("Преподаватель")
            ) {
                continue
            }

            if (line.contains("│") || line.contains("|")) {
                val sep = if (line.contains("│")) '│' else '|'
                val parts = line.split(sep).map { it.trim() }
                // Формат: ["", "491", "1", "Охр.окр.среды", "402", "Николаева И.Н.", ""]
                val cells = if (parts.size >= 2 && parts.first().isEmpty() && parts.last().isEmpty()) {
                    parts.subList(1, parts.size - 1)
                } else {
                    parts.filterIndexed { idx, s -> !(idx == 0 && s.isEmpty()) }
                }

                if (cells.size >= 4) {
                    val grpCell = cells[0].trim()
                    if (grpCell.isNotEmpty()) {
                        if (grpCell.equals(normalizedTarget, ignoreCase = true)) {
                            inGroup = true
                        } else if (GROUP_REGEX.matches(grpCell)) {
                            if (inGroup) break
                            inGroup = false
                        }
                    }

                    if (!inGroup) continue

                    val lessonNumRaw = cells.getOrNull(1)?.trim() ?: ""
                    val subject = cells.getOrNull(2)?.trim() ?: ""
                    val room = cells.getOrNull(3)?.trim() ?: ""
                    val teacher = cells.getOrNull(4)?.trim() ?: ""

                    if (subject.isEmpty() || subject == "√") continue

                    val lessonNum = if (lessonNumRaw.isNotEmpty()) {
                        lastLessonNumber = lessonNumRaw
                        lessonNumRaw
                    } else {
                        lastLessonNumber
                    }

                    result.add(
                        LessonItem(
                            number = lessonNum,
                            subject = subject,
                            room = room,
                            teacher = teacher
                        )
                    )
                }
            } else {
                // Запасной парсер без псевдографики │
                val tokens = line.split(Regex("\\s{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
                if (tokens.isEmpty()) continue
                val first = tokens[0]
                if (GROUP_REGEX.matches(first)) {
                    if (first.equals(normalizedTarget, ignoreCase = true)) {
                        inGroup = true
                    } else {
                        if (inGroup) break
                        inGroup = false
                    }
                }
                if (!inGroup) continue

                val rest = if (GROUP_REGEX.matches(first)) tokens.drop(1) else tokens
                if (rest.size >= 2) {
                    val maybeNum = rest[0]
                    val hasNum = maybeNum.all { it.isDigit() } && maybeNum.length <= 2
                    val lessonNum = if (hasNum) {
                        lastLessonNumber = maybeNum
                        maybeNum
                    } else {
                        lastLessonNumber
                    }
                    val offset = if (hasNum) 1 else 0
                    val subject = rest.getOrNull(offset) ?: ""
                    val room = if (rest.size - offset >= 3) rest[offset + 1] else ""
                    val teacher = if (rest.size - offset >= 3) rest[offset + 2] else rest.getOrNull(offset + 1) ?: ""
                    if (subject.isNotEmpty() && subject != "√") {
                        result.add(LessonItem(lessonNum, subject, room, teacher))
                    }
                }
            }
        }

        return result
    }
}
