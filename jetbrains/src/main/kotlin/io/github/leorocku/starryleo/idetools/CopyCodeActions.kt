package io.github.leorocku.starryleo.idetools

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.util.TextRange
import java.awt.datatransfer.StringSelection

abstract class BaseCopyCodeAction : DumbAwareAction() {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val hasEditor = e.getData(CommonDataKeys.EDITOR) != null
        e.presentation.isEnabledAndVisible = hasEditor
    }

    override fun actionPerformed(e: AnActionEvent) {
        val selection = extractSelection(e) ?: return
        val formatted = format(selection)
        CopyPasteManager.getInstance().setContents(StringSelection(formatted))
    }

    protected abstract fun format(selection: CodeSelection): String

    private fun extractSelection(e: AnActionEvent): CodeSelection? {
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return null
        val document = editor.document
        val selectionModel = editor.selectionModel
        val hasSelection = selectionModel.hasSelection()

        val startLineZero: Int
        val endLineZero: Int
        val endColumnZero: Int
        val rawCode: String

        if (hasSelection) {
            val startOffset = selectionModel.selectionStart
            val endOffset = selectionModel.selectionEnd
            startLineZero = document.getLineNumber(startOffset)
            endLineZero = document.getLineNumber(endOffset)
            endColumnZero = endOffset - document.getLineStartOffset(endLineZero)
            rawCode = document.getText(TextRange(startOffset, endOffset))
        } else {
            val caretLine = document.getLineNumber(editor.caretModel.primaryCaret.offset)
            startLineZero = caretLine
            endLineZero = caretLine
            endColumnZero = 0
            val lineStart = document.getLineStartOffset(caretLine)
            val lineEnd = document.getLineEndOffset(caretLine)
            rawCode = document.getText(TextRange(lineStart, lineEnd))
        }

        val trimmedTrailingEmptyLine = hasSelection && endLineZero > startLineZero && endColumnZero == 0
        val (startLine, endLine) = CodeFormatters.computeLineRange(
            startLineZeroBased = startLineZero,
            endLineZeroBased = endLineZero,
            endColumnZeroBased = endColumnZero,
            hasSelection = hasSelection,
        )
        val code = CodeFormatters.stripTrailingNewlineIfNeeded(rawCode, trimmedTrailingEmptyLine)

        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE)
            ?: FileDocumentManager.getInstance().getFile(document)
        val filePath = if (virtualFile != null && virtualFile.isInLocalFileSystem) {
            virtualFile.path
        } else {
            null
        }
        val path = CodeFormatters.normalizePath(
            filePath = filePath,
            projectBasePath = e.project?.basePath,
            fallbackFileName = virtualFile?.name ?: "untitled",
        )
        val languageId = CodeFormatters.resolveMarkdownLanguage(
            extension = virtualFile?.extension,
            fileName = virtualFile?.name,
            fileTypeName = virtualFile?.fileType?.name,
        )

        return CodeSelection(
            path = path,
            startLine = startLine,
            endLine = endLine,
            code = code,
            languageId = languageId,
        )
    }
}

class CopyPathAndLineRangeAction : BaseCopyCodeAction() {
    override fun format(selection: CodeSelection): String {
        return CodeFormatters.formatPathWithLineRange(selection.path, selection.startLine, selection.endLine)
    }
}

class CopyMarkdownCodeBlockAction : BaseCopyCodeAction() {
    override fun format(selection: CodeSelection): String {
        return CodeFormatters.formatMarkdownCodeBlock(selection.code, selection.languageId)
    }
}
