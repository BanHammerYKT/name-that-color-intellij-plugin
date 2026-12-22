package il.co.galex.namethatcolor.plugin.quickfix

import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.xml.XmlTag
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.NAME_ATTRIBUTE

/**
 * Quick fix that renames the name attribute of the XML color tag that contains the hex color
 * (for example: <color name="color1">#8D90A1</color> becomes <color name="regal_blue">#8D90A1</color>).
 *
 * Used for both palettes: "Name that color" and "Name that material color"
 * (the [find] function decides which palette is used).
 *
 * @param text the fix name shown to the user
 * @param hexColor the color inside the tag
 * @param find resolves the color (and its name) from the chosen palette
 * @param tag the exact color tag to rename, when known (passed by the inspection)
 */
class NameXmlColorQuickFix(
        private val text: String,
        private val hexColor: HexColor,
        private val find: (color: HexColor) -> Pair<HexColor, Color>,
        private val tag: XmlTag? = null
) : LocalQuickFix {

    override fun getFamilyName(): String = text

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val file = descriptor.psiElement?.containingFile ?: return
        rename(project, file)
    }

    /**
     * performs the rename, exposed separately so it can be tested without a descriptor
     */
    fun rename(project: Project, file: PsiFile) {
        // use the exact tag from the inspection when it is still valid, otherwise search the file
        val target = tag?.takeIf { it.isValid && it.containingFile == file } ?: findTag(file) ?: return

        val name = find(hexColor).second.name.toXmlName(hexColor.percentAlpha)
        // the tag is already named after the color, nothing to do
        if (target.getAttributeValue(NAME_ATTRIBUTE) == name) return

        WriteCommandAction.writeCommandAction(project, file).run<Exception> {
            target.setAttribute(NAME_ATTRIBUTE, name)
        }
    }

    /**
     * finds the color tag whose whole text is exactly the given color,
     * so a 6-digit color doesn't match an 8-digit one and vice versa
     */
    private fun findTag(file: PsiFile): XmlTag? =
            PsiTreeUtil.findChildrenOfType(file, XmlTag::class.java).firstOrNull {
                it.getAttributeValue(NAME_ATTRIBUTE) != null && it.text.trim() == hexColor.input
            }
}