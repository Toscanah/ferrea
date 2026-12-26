package com.ferrea

import com.ferrea.core.datetime.AppDateFormatter
import com.ferrea.core.datetime.dateOrderOf
import com.ferrea.data.local.datastore.DateFormatOption
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.englishName
import com.ferrea.domain.text.Count
import com.ferrea.domain.text.Phrase
import com.ferrea.domain.text.Words
import com.ferrea.domain.units.UnitSystem
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageTest {
    private val english = XmlPhrases("values")
    private val italian = XmlPhrases("values-it")

    @After
    fun backToEnglish() = useEnglishText()

    @Test
    fun `both languages have the same strings`() {
        // The app name is the same everywhere, so it is only in the default file.
        assertEquals(english.strings.keys - "app_name", italian.strings.keys)
        assertEquals(english.plurals.keys, italian.plurals.keys)
    }

    @Test
    fun `a translation takes the same values as the English`() {
        val placeholder = Regex("""%(\d+\$)?\d*[sd]""")
        fun valuesIn(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()
        italian.strings.forEach { (name, text) ->
            assertEquals(name, valuesIn(english.strings.getValue(name)), valuesIn(text))
        }
    }

    @Test
    fun `every plural form takes the same values as the English`() {
        // A form that asks for a value the code does not pass crashes the screen that shows it.
        val placeholder = Regex("""%(\d+\$)?\d*[sd]""")
        fun valuesIn(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()
        listOf(english, italian).forEach { source ->
            source.plurals.forEach { (name, forms) ->
                val expected = valuesIn(english.plurals.getValue(name).getValue("other"))
                forms.forEach { (quantity, text) ->
                    val actual = valuesIn(text)
                    // "The one lift..." may leave the number out, but never ask for another value.
                    val matches = if (quantity == "one") expected.containsAll(actual) else actual == expected
                    assertEquals("$name/$quantity takes $actual, not $expected", true, matches)
                }
            }
        }
    }

    @Test
    fun `every sentence the code builds exists in both languages`() {
        listOf(english, italian).forEach { source ->
            Phrase.entries.forEach { source.strings.getValue(it.name.lowercase()) }
            Count.entries.forEach { source.plurals.getValue(it.name.lowercase()) }
        }
    }

    @Test
    fun `a sentence ending in reps does not get a second full stop`() {
        // Italian reps are written "rip.", so no sentence may put its own period right after them.
        val reps = italian.plurals.getValue("reps").getValue("other").format(2)
        listOf("card_to_go", "card_last_best", "card_spoken_cleared").forEach { name ->
            val sentence = italian.strings.getValue(name).format(reps, reps)
            assertEquals(sentence, false, ".." in sentence)
        }
    }

    @Test
    fun `sets and counts read in Italian`() {
        Words.source = italian
        assertEquals("1 serie", FerreaGrammarFormatter.formatCount(1, Count.SETS))
        assertEquals("3 sessioni", FerreaGrammarFormatter.formatCount(3, Count.SESSIONS))
        assertEquals(
            "Serie 2, riscaldamento, 8 ripetizioni",
            FerreaGrammarFormatter.describeSet(0f, 8, UnitSystem.METRIC, index = 2, isWarmup = true)
        )
    }

    @Test
    fun `exercise names keep English equipment words whatever the language`() {
        Words.source = italian
        assertEquals("Barbell", Equipment.BARBELL.englishName())
    }

    @Test
    fun `date order is read from the phone's pattern`() {
        assertEquals(DateFormatOption.DMY, dateOrderOf("dd/MM/y"))
        assertEquals(DateFormatOption.MDY, dateOrderOf("M/d/y"))
        assertEquals(DateFormatOption.YMD, dateOrderOf("y/M/d"))
    }

    @Test
    fun `an English app on an Italian phone keeps the day first and uses English months`() {
        val rome = ZoneId.of("Europe/Rome")
        val formatter = AppDateFormatter(
            zoneId = rome,
            locale = Locale.ENGLISH,
            regionLocale = Locale.ITALY,
            patternProvider = { skeleton, locale ->
                if (skeleton == "yMd" && locale == Locale.ITALY) "dd/MM/yyyy" else error("unexpected $skeleton $locale")
            }
        )
        val millis = ZonedDateTime.of(2026, 12, 7, 12, 0, 0, 0, rome).toInstant().toEpochMilli()

        assertEquals("07/12/2026", formatter.date(millis))
        assertEquals("7 Dec 2026", formatter.dateLong(millis))
    }
}
