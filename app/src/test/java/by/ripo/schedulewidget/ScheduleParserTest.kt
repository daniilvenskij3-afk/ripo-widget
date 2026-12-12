package by.ripo.schedulewidget

import by.ripo.schedulewidget.data.ScheduleParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleParserTest {

    @Test
    fun parsesGroup491FromCollegePdfText() {
        val sample = """
            РАСПИСАНИЕ НА
            ПЯТНИЦУ 30.10.26г.
            ┌────┬──┬──────────────┬───┬───────────────┐
            │482 │ 8│Осн.экономики │203│Бакун Я.Р.     │
            ├────┼──┼──────────────┼───┼───────────────┤
            │491 │ 1│Охр.окр.среды │402│Николаева И.Н. │
            │    │ 2│Охр.окр.среды │402│Николаева И.Н. │
            │    │ 3│Поверка       │266│Данилкина А.Е. │
            │    │ 4│Поверка       │266│Данилкина А.Е. │
            │    │ 5│Поверка       │266│Данилкина А.Е. │
            │    │ 6│Поверка       │266│Данилкина А.Е. │
            ├────┼──┼──────────────┼───┼───────────────┤
            │345 │ 1│Осн.эк.орг.   │305│Финько С.К.    │
            └────┴──┴──────────────┴───┴───────────────┘
        """.trimIndent()

        val title = ScheduleParser.extractDateTitle(sample)
        assertEquals("ПЯТНИЦУ 30.10.26г.", title)

        val lessons = ScheduleParser.parseForGroup(sample, "491")
        assertEquals(6, lessons.size)
        assertEquals("1", lessons[0].number)
        assertEquals("Охр.окр.среды", lessons[0].subject)
        assertEquals("402", lessons[0].room)
        assertEquals("Николаева И.Н.", lessons[0].teacher)
        assertEquals("6", lessons[5].number)
        assertEquals("Поверка", lessons[5].subject)
    }
}
