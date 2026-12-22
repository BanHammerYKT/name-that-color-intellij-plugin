package il.co.galex.namethatcolor.plugin.intention

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toKotlinName
import il.co.galex.namethatcolor.plugin.util.findRenameTarget
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry

/**
 * Renames the variable, constant or parameter containing the Kotlin color
 * to the found color name (for example: val color = "#8D90A1" becomes val regalBlue = "#8D90A1")
 *
 * @param literal the exact color literal to rename, when known (passed by the annotator)
 */
@Suppress("DialogTitleCapitalization")
class NameKotlinColorIntention(private val text: String, private val hexColor: HexColor, private val find: (color: HexColor) -> Pair<HexColor, Color>, private val literal: PsiElement? = null) : IntentionAction {

    override fun getFamilyName(): String = "Name That Color"
    override fun getText(): String = text
    override fun startInWriteAction(): Boolean = true
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean = true

    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (file == null) return

        // use the exact literal from the annotator when it is still valid, otherwise search the file
        val target = literal?.takeIf { it.isValid && it.containingFile == file } ?: findLiteral(file) ?: return
        val declaration = findRenameTarget(target) ?: return

        val name = find(hexColor).second.name.toKotlinName(hexColor.percentAlpha)
        // the declaration is already named after this color, nothing to do
        if (declaration.name == name) return

        WriteCommandAction.writeCommandAction(project, file).run<Exception> {
            declaration.setName(name)
        }
    }

    /**
     * finds the color literal in the file (string "#FF5733" or integer 0xFF5733),
     * matching the whole literal text exactly so that similar colors are not confused
     */
    private fun findLiteral(file: PsiFile): PsiElement? {
        val stringEntries = PsiTreeUtil.findChildrenOfType(file, KtLiteralStringTemplateEntry::class.java)
        val intEntries = PsiTreeUtil.findChildrenOfType(file, KtConstantExpression::class.java)
                .filter { it.text.startsWith("0x", ignoreCase = true) }
        return (stringEntries + intEntries).firstOrNull { it.text.stripHexPrefix().equals(hexColor.input, ignoreCase = true) }
    }

    private fun String.stripHexPrefix(): String =
            if (startsWith("0x", ignoreCase = true)) substring(2) else this
}