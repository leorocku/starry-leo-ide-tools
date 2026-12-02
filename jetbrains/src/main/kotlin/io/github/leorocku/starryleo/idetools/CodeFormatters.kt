package io.github.leorocku.starryleo.idetools

data class CodeSelection(
    val path: String,
    val startLine: Int,
    val endLine: Int,
    val code: String,
    val languageId: String,
)

object CodeFormatters {
    private val extensionToLanguage = mapOf(
        "kt" to "kotlin",
        "kts" to "kotlin",
        "java" to "java",
        "js" to "javascript",
        "mjs" to "javascript",
        "cjs" to "javascript",
        "jsx" to "jsx",
        "ts" to "typescript",
        "mts" to "typescript",
        "cts" to "typescript",
        "tsx" to "tsx",
        "py" to "python",
        "cs" to "csharp",
        "cpp" to "cpp",
        "cc" to "cpp",
        "cxx" to "cpp",
        "hpp" to "cpp",
        "hh" to "cpp",
        "hxx" to "cpp",
        "c" to "c",
        "h" to "c",
        "rs" to "rust",
        "go" to "go",
        "rb" to "ruby",
        "php" to "php",
        "swift" to "swift",
        "dart" to "dart",
        "scala" to "scala",
        "groovy" to "groovy",
        "gradle" to "groovy",
        "sh" to "bash",
        "bash" to "bash",
        "zsh" to "bash",
        "ps1" to "powershell",
        "bat" to "bat",
        "cmd" to "bat",
        "sql" to "sql",
        "html" to "html",
        "htm" to "html",
        "css" to "css",
        "scss" to "scss",
        "less" to "less",
        "xml" to "xml",
        "xsd" to "xml",
        "xsl" to "xml",
        "csproj" to "xml",
        "fsproj" to "xml",
        "props" to "xml",
        "targets" to "xml",
        "json" to "json",
        "jsonc" to "json",
        "yml" to "yaml",
        "yaml" to "yaml",
        "toml" to "toml",
        "md" to "markdown",
        "markdown" to "markdown",
        "lua" to "lua",
        "gd" to "gdscript",
        "hlsl" to "hlsl",
        "fx" to "hlsl",
        "glsl" to "glsl",
        "vert" to "glsl",
        "frag" to "glsl",
        "proto" to "protobuf",
        "graphql" to "graphql",
        "gql" to "graphql",
        "vue" to "vue",
        "svelte" to "svelte",
        "ini" to "ini",
        "cfg" to "ini",
    )

    private val exactFileNameToLanguage = mapOf(
        "dockerfile" to "dockerfile",
        "makefile" to "makefile",
        "cmakelists.txt" to "cmake",
    )

    private val ignoredFileTypes = setOf("plain_text", "text", "unknown")

    fun normalizePath(filePath: String?, projectBasePath: String?, fallbackFileName: String): String {
        if (filePath.isNullOrBlank()) {
            return fallbackFileName
        }

        val normalizedFile = filePath.replace('\\', '/')
        if (projectBasePath.isNullOrBlank()) {
            return normalizedFile
        }

        val normalizedBase = projectBasePath.replace('\\', '/').trimEnd('/')
        val prefix = "$normalizedBase/"
        // Windows 路径盘符或目录名可能存在大小写差异，统一忽略大小写判断前缀
        if (normalizedFile.startsWith(prefix, ignoreCase = true)) {
            return normalizedFile.substring(prefix.length)
        }
        return normalizedFile
    }

    fun computeLineRange(
        startLineZeroBased: Int,
        endLineZeroBased: Int,
        endColumnZeroBased: Int,
        hasSelection: Boolean,
    ): Pair<Int, Int> {
        if (!hasSelection) {
            val line = startLineZeroBased + 1
            return line to line
        }
        val startLine = startLineZeroBased + 1
        // 整行拖选时选区末尾常落在下一行第 0 列，不将该空行计入结束行号
        val endLine = if (endLineZeroBased > startLineZeroBased && endColumnZeroBased == 0) {
            endLineZeroBased
        } else {
            endLineZeroBased + 1
        }
        return startLine to endLine
    }

    fun stripTrailingNewlineIfNeeded(code: String, trimmedTrailingEmptyLine: Boolean): String {
        if (!trimmedTrailingEmptyLine) return code
        return when {
            code.endsWith("\r\n") -> code.dropLast(2)
            code.endsWith("\n") -> code.dropLast(1)
            else -> code
        }
    }

    fun formatPathWithLineRange(path: String, startLine: Int, endLine: Int): String {
        return if (startLine == endLine) {
            "$path:$startLine"
        } else {
            "$path:$startLine-$endLine"
        }
    }

    fun formatMarkdownCodeBlock(code: String, languageId: String): String {
        val maxBackticks = Regex("`+").findAll(code).maxOfOrNull { it.value.length } ?: 0
        val fence = "`".repeat(maxOf(3, maxBackticks + 1))
        val lang = languageId.trim()
        return "$fence$lang\n$code\n$fence"
    }

    fun formatMarkdownStatusMessage(startLine: Int, endLine: Int, languageId: String): String {
        val linePart = if (startLine == endLine) "line $startLine" else "lines $startLine-$endLine"
        val lang = languageId.trim()
        val detail = if (lang.isEmpty()) linePart else "$lang, $linePart"
        return "Copied Markdown block ($detail)"
    }

    fun resolveMarkdownLanguage(extension: String?, fileName: String?, fileTypeName: String?): String {
        val normalizedName = fileName?.trim()?.lowercase()
        if (!normalizedName.isNullOrEmpty()) {
            exactFileNameToLanguage[normalizedName]?.let { return it }
        }

        val normalizedExt = extension?.trim()?.lowercase()
        if (!normalizedExt.isNullOrEmpty()) {
            extensionToLanguage[normalizedExt]?.let { return it }
        }

        val normalizedType = fileTypeName?.trim()?.lowercase()
        if (!normalizedType.isNullOrEmpty() && normalizedType !in ignoredFileTypes) {
            val sanitized = normalizedType.filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '+' || it == '-' }
            if (sanitized.isNotEmpty()) {
                return sanitized
            }
        }
        return ""
    }
}
