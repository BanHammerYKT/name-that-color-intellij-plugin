package il.co.galex.namethatcolor.plugin.quickfix

import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.lang.ASTFactory
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.psi.XmlElementFactory
import com.intellij.psi.xml.XmlElementType
import com.intellij.psi.xml.XmlFile
import com.intellij.psi.xml.XmlText
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.xmlOutput

/**
 * Quick fix that wraps a raw hex color text inside <resources> into a named <color> tag
 * (for example: <resources>#8D90A1</resources> becomes <resources><color name="regal_blue">#8D90A1</color></resources>).
 *
 * Used for both palettes: "Name that color" and "Name that material color"
 * (the [find] function decides which palette is used).
 *
 * @param text the fix name shown to the user
 * @param hexColor the raw color text to wrap
 * @param find resolves the color (and its name) from the chosen palette
 */
class WrapXmlColorQuickFix(
        private val text: String,
        private val hexColor: HexColor,
        private val find: (color: HexColor) -> Pair<HexColor, Color>
) : LocalQuickFix {

    override fun getFamilyName(): String = text

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val file = descriptor.psiElement?.containingFile ?: return
        wrap(project, file)
    }

    /**
     * performs the wrapping, exposed separately so it can be tested without a descriptor
     */
    fun wrap(project: Project, file: PsiFile) {
        if (file !is XmlFile) return
        val rootTag = file.rootTag ?: return

        // find the raw text inside <resources> that contains the color
        val rawText = rootTag.children.filterIsInstance<XmlText>()
                .firstOrNull { it.text.contains(hexColor.input) } ?: return

        val name = find(hexColor).second.name.toXmlName(hexColor.percentAlpha)
        val colorTag = xmlOutput(name, hexColor.toString())

        WriteCommandAction.writeCommandAction(project, file).run<Exception> {
            val tag = XmlElementFactory.getInstance(project).createTagFromText(colorTag)
            val replaced = rawText.replace(tag)
            // keep what was before and after the entered color
            val split = rawText.text.split(hexColor.input)
            if (split.isNotEmpty()) rootTag.addBefore(textElement(project, split[0]), replaced)
            if (split.size > 1) rootTag.addAfter(textElement(project, split[1]), replaced)
        }
    }

    private fun textElement(project: Project, text: String): XmlText {
        val tagFromText = XmlElementFactory.getInstance(project).createTagFromText("<a>$text</a>")
        val textElements = tagFromText.value.textElements
        return if (textElements.isEmpty()) ASTFactory.composite(XmlElementType.XML_TEXT) as XmlText else textElements[0]
    }
}