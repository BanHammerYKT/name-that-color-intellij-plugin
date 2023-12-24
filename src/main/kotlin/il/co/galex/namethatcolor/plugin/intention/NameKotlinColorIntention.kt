package il.co.galex.namethatcolor.plugin.intention

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry

/**
 * Adds the found color name as a comment at the end of the line
 * containing the Kotlin color string
 */
@Suppress("DialogTitleCapitalization")
class NameKotlinColorIntention(private val text: String, private val hexColor: HexColor, private val find: (color: HexColor) -> Pair<HexColor, Color>) : IntentionAction {

    override fun getFamilyName(): String = "Name That Color"
    override fun getText(): String = text
    override fun startInWriteAction(): Boolean = true
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean = true

    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (file == null || editor == null) return

        val entries = PsiTreeUtil.findChildrenOfType(file, KtLiteralStringTemplateEntry::class.java)
        val entry = entries.firstOrNull { it.text.contains(hexColor.input) } ?: return

        val document = editor.document
        val lineNumber = document.getLineNumber(entry.textOffset)
        // skip if the line is already commented with a name
        val lineText = document.getText(TextRange(document.getLineStartOffset(lineNumber), document.getLineEndOffset(lineNumber)))
        if (lineText.contains("//")) return

        val name = find(hexColor).second.name

        WriteCommandAction.writeCommandAction(project, file).run<Exception> {
            document.insertString(document.getLineEndOffset(lineNumber), " // $name")
        }
    }
}