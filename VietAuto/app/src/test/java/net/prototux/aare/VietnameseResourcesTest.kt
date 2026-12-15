package net.prototux.aare

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class VietnameseResourcesTest {
    private fun entries(file: File): Map<String, Element> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        return (0 until root.childNodes.length).mapNotNull { root.childNodes.item(it) as? Element }
            .associateBy { it.getAttribute("name") }
    }

    @Test fun vietnameseCatalogCoversEveryDefaultResourceAndKeepsFormatting() {
        val res = File("src/main/res")
        val tokens = Regex("%(?:[0-9]+\\$)?[-#+ 0,(]*[0-9]*(?:\\.[0-9]+)?[a-zA-Z%]|\\\\[nrt]")
        for (file in File(res, "values").listFiles()!!.filter { it.name.startsWith("strings") && it.extension == "xml" }) {
            val defaults = entries(file)
            val vietnamese = entries(File(res, "values-vi/${file.name}"))
            assertEquals(file.name, defaults.keys, vietnamese.keys)
            for ((name, entry) in defaults) {
                val translated = vietnamese.getValue(name).textContent
                assertEquals(name, tokens.findAll(entry.textContent).map { it.value }.sorted().toList(),
                    tokens.findAll(translated).map { it.value }.sorted().toList())
                assertFalse(name, translated.contains("XPLACEHOLDER") || translated.contains("__VASTR"))
                assertFalse(name, translated.contains("AARE"))
            }
        }
    }
}
