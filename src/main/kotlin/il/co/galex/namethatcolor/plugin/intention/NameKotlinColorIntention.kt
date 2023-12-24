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
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty

/**
 * Renames the variable, constant or parameter containing the Kotlin color
 * to the found color name (for example: val color = "#8D90A1" becomes val regalBlue = "#8D90A1")
 */
@Suppress("DialogTitleCapitalization")
class NameKotlinColorIntention(private val text: String, private val hexColor: HexColor, private val find: (color: HexColor) -> Pair<HexColor, Color>) : IntentionAction {

    override fun getFamilyName(): String = "Name That Color"
    override fun getText(): String = text
    override fun startInWriteAction(): Boolean = true
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean = true

    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (file == null) return

        val literal = findLiteral(file) ?: return
        val declaration = findRenameTarget(literal) ?: return
        if (declaration.name.isNullOrEmpty()) return

        val name = find(hexColor).second.name.toKotlinName(hexColor.percentAlpha)

        WriteCommandAction.writeCommandAction(project, file).run<Exception> {
            declaration.setName(name)
        }
    }

    /**
     * finds the color literal in the file (string "#FF5733" or integer 0xFF5733)
     */
    private fun findLiteral(file: PsiFile): PsiElement? {
        val stringEntries = PsiTreeUtil.findChildrenOfType(file, KtLiteralStringTemplateEntry::class.java)
        val intEntries = PsiTreeUtil.findChildrenOfType(file, KtConstantExpression::class.java)
                .filter { it.text.startsWith("0x", ignoreCase = true) }
        return (stringEntries + intEntries).firstOrNull { it.text.contains(hexColor.input) }
    }

    /**
     * finds the nearest val/var property or parameter that can be renamed
     */
    private fun findRenameTarget(literal: PsiElement): KtNamedDeclaration? =
            PsiTreeUtil.getParentOfType(literal, KtProperty::class.java, KtParameter::class.java)
}