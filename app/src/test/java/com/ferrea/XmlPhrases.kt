package com.ferrea

import com.ferrea.domain.text.Count
import com.ferrea.domain.text.Phrase
import com.ferrea.domain.text.PhraseSource
import com.ferrea.domain.text.Words
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * The app's real string files, read without Android, so tests check the wording that ships.
 * Unit tests run with the module folder as their working directory.
 */
class XmlPhrases(folder: String) : PhraseSource {
    val strings: Map<String, String>
    val plurals: Map<String, Map<String, String>>

    init {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$folder/strings.xml"))

        fun elements(parent: Element, tag: String): List<Element> {
            val nodes = parent.getElementsByTagName(tag)
            return (0 until nodes.length).map { nodes.item(it) as Element }
        }

        val root = document.documentElement
        strings = elements(root, "string").associate { it.getAttribute("name") to unescape(it.textContent) }
        plurals = elements(root, "plurals").associate { plural ->
            plural.getAttribute("name") to
                elements(plural, "item").associate { it.getAttribute("quantity") to unescape(it.textContent) }
        }
    }

    override fun text(phrase: Phrase, args: Array<out Any>): String {
        val value = strings.getValue(phrase.name.lowercase())
        return if (args.isEmpty()) value else value.format(*args)
    }

    // English and Italian both use "one" for exactly 1.
    override fun quantity(count: Count, quantity: Int): String =
        plurals.getValue(count.name.lowercase()).getValue(if (quantity == 1) "one" else "other").format(quantity)

    private fun unescape(raw: String): String {
        val unquoted = if (raw.length > 1 && raw.startsWith('"') && raw.endsWith('"')) raw.drop(1).dropLast(1) else raw
        return Regex("""\\(.)""").replace(unquoted) { if (it.groupValues[1] == "n") "\n" else it.groupValues[1] }
    }
}

/** Call from a test class whose code builds sentences. */
fun useEnglishText() {
    Words.source = XmlPhrases("values")
}
