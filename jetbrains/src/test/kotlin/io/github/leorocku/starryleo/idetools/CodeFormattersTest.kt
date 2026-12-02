package io.github.leorocku.starryleo.idetools

import kotlin.test.Test
import kotlin.test.assertEquals

class CodeFormattersTest {
    @Test
    fun `normalizePath returns slash-separated relative path on Windows`() {
        val result = CodeFormatters.normalizePath(
            filePath = """D:\Projects\Demo\src\main\App.kt""",
            projectBasePath = """d:\projects\demo\""",
            fallbackFileName = "App.kt",
        )
        assertEquals("src/main/App.kt", result)
    }

    @Test
    fun `normalizePath falls back to absolute path when outside project`() {
        val result = CodeFormatters.normalizePath(
            filePath = """C:\external\Lib.java""",
            projectBasePath = """D:\projects\demo""",
            fallbackFileName = "Lib.java",
        )
        assertEquals("C:/external/Lib.java", result)
    }

    @Test
    fun `normalizePath falls back to file name when file has no disk path`() {
        val result = CodeFormatters.normalizePath(
            filePath = null,
            projectBasePath = """D:\projects\demo""",
            fallbackFileName = "scratch.kt",
        )
        assertEquals("scratch.kt", result)
    }

    @Test
    fun `computeLineRange trims trailing empty line on full-line selection`() {
        val (start, end) = CodeFormatters.computeLineRange(
            startLineZeroBased = 12,
            endLineZeroBased = 47,
            endColumnZeroBased = 0,
            hasSelection = true,
        )
        assertEquals(13, start)
        assertEquals(47, end)
    }

    @Test
    fun `computeLineRange returns single line when nothing selected`() {
        val (start, end) = CodeFormatters.computeLineRange(
            startLineZeroBased = 9,
            endLineZeroBased = 9,
            endColumnZeroBased = 0,
            hasSelection = false,
        )
        assertEquals(10, start)
        assertEquals(10, end)
    }

    @Test
    fun `formatPathWithLineRange omits end line for single line`() {
        assertEquals("src/App.kt:13", CodeFormatters.formatPathWithLineRange("src/App.kt", 13, 13))
        assertEquals("src/App.kt:13-47", CodeFormatters.formatPathWithLineRange("src/App.kt", 13, 47))
    }

    @Test
    fun `formatMarkdownCodeBlock upgrades fence length when code contains triple backticks`() {
        val code = "```kotlin\nprintln(1)\n```"
        val formatted = CodeFormatters.formatMarkdownCodeBlock(code, "markdown")
        assertEquals("````markdown\n```kotlin\nprintln(1)\n```\n````", formatted)
    }

    @Test
    fun `resolveMarkdownLanguage maps common extensions and leaves plain text blank`() {
        assertEquals("kotlin", CodeFormatters.resolveMarkdownLanguage("kt", "App.kt", "Kotlin"))
        assertEquals("csharp", CodeFormatters.resolveMarkdownLanguage("cs", "Player.cs", "C#"))
        assertEquals("dockerfile", CodeFormatters.resolveMarkdownLanguage(null, "Dockerfile", "Dockerfile"))
        assertEquals("", CodeFormatters.resolveMarkdownLanguage("txt", "notes.txt", "PLAIN_TEXT"))
    }

    @Test
    fun `formatMarkdownStatusMessage handles language and line count`() {
        assertEquals(
            "Copied Markdown block (kotlin, lines 13-47)",
            CodeFormatters.formatMarkdownStatusMessage(13, 47, "kotlin"),
        )
        assertEquals(
            "Copied Markdown block (line 13)",
            CodeFormatters.formatMarkdownStatusMessage(13, 13, ""),
        )
    }
}
