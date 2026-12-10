package com.focusharbor.security

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class PinUiStringResourceTest {

    @Test
    fun pinScreenFilesUseStringResourcesAndNoHardcodedTextLiterals() {
        val filesToCheck = listOf(
            "src/main/java/com/focusharbor/ui/security/PinModal.kt",
            "src/main/java/com/focusharbor/ui/security/SetNewPinScreen.kt",
            "src/main/java/com/focusharbor/ui/settings/SettingsScreen.kt",
        )

        for (relativePath in filesToCheck) {
            val file = resolveModuleFile(relativePath)
            assertTrue("Expected file at ${file.absolutePath}", file.isFile)
            val content = file.readText(Charsets.UTF_8)

            // Ensure no Text("...") hardcoded user-facing literals (should use stringResource)
            // We check for Text(text = "..." or Text("...") where content is not empty/whitespace/punctuation
            val textLiteralRegex = Regex("""Text\(\s*(?:text\s*=\s*)?["']([^"'%]+)["']""")
            val matches = textLiteralRegex.findAll(content)
            val violations = mutableListOf<String>()
            for (match in matches) {
                val literal = match.groupValues[1]
                // Allow empty or simple symbols like digits, punctuation, single characters if any
                if (literal.length > 1 && !literal.all { it.isDigit() || it in ".,/\\?!-_ " }) {
                    violations += literal
                }
            }

            assertTrue(
                "Found hardcoded string literal(s) in $relativePath: ${violations.joinToString(", ")}. Use stringResource instead.",
                violations.isEmpty(),
            )
        }
    }

    private fun resolveModuleFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.isFile) return direct
        return File("android/app", relativePath)
    }
}
