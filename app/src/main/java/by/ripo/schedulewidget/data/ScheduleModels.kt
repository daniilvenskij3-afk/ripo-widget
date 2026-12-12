package by.ripo.schedulewidget.data

data class LessonItem(
    val number: String,
    val subject: String,
    val room: String,
    val teacher: String
)

data class GroupSchedule(
    val group: String,
    val dateTitle: String,
    val pdfUrl: String,
    val updatedAt: String,
    val lessons: List<LessonItem>,
    val error: String? = null
)
