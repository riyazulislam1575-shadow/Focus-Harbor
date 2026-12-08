package com.focusharbor.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Guards D-123: neither em dash (U+2014) nor en dash (U+2013) may appear
 * in any `<string name="...">` resource body in English or Bengali.
 */
class NoDashInStringsTest {

    @Test
    fun noEmOrEnDashInEnglishOrBengaliStringResources() {
        val resourcePaths = listOf(
            "src/main/res/values/strings.xml",
            "src/main/res/values-bn/strings.xml",
        )

        val violations = mutableListOf<String>()
        for (relativePath in resourcePaths) {
            val file = resolveModuleFile(relativePath)
            assertTrue("Expected string resource file at ${file.absolutePath}", file.isFile)
            val entries = extractStringResources(file.readText(Charsets.UTF_8))
            assertTrue("Expected at least one <string> entry in $relativePath", entries.isNotEmpty())
            violations += findDashViolations(fileLabel = relativePath, entries = entries)
        }

        assertEquals(
            "Found forbidden em/en dash(es) in string resources: ${violations.joinToString(", ")}",
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun detectorFlagsSyntheticEmAndEnDashWithKeyNames() {
        val sampleXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <!-- comment with — em dash and – en dash is ignored -->
                <string name="clean_key">Plain text, clean punctuation.</string>
                <string name="bad_em_key">Before — after</string>
                <string name="bad_en_key">Range 1–10</string>
            </resources>
        """.trimIndent()

        val entries = extractStringResources(sampleXml)
        val violations = findDashViolations("sample/strings.xml", entries)
        assertEquals(
            listOf(
                "sample/strings.xml:bad_em_key (U+2014)",
                "sample/strings.xml:bad_en_key (U+2013)",
            ),
            violations,
        )
    }

    private fun resolveModuleFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.isFile) return direct
        return File("android/app", relativePath)
    }

    private fun extractStringResources(xmlContent: String): List<Pair<String, String>> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isIgnoringComments = true
            isCoalescing = true
        }
        val document = factory.newDocumentBuilder().parse(xmlContent.byteInputStream(Charsets.UTF_8))
        val nodes = document.getElementsByTagName("string")
        val result = ArrayList<Pair<String, String>>(nodes.length)
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as? Element ?: continue
            val name = element.getAttribute("name").trim()
            if (name.isNotEmpty()) {
                result += name to element.textContent.orEmpty()
            }
        }
        return result
    }

    private fun findDashViolations(
        fileLabel: String,
        entries: List<Pair<String, String>>,
    ): List<String> {
        val violations = mutableListOf<String>()
        for ((key, value) in entries) {
            val codes = buildList {
                if (value.contains('\u2014')) add("U+2014")
                if (value.contains('\u2013')) add("U+2013")
            }
            if (codes.isNotEmpty()) {
                violations += "$fileLabel:$key (${codes.joinToString("+")})"
            }
        }
        return violations
    }
}
