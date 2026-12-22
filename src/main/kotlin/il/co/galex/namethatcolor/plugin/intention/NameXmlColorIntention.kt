package il.co.galex.namethatcolor.plugin.intention

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.xml.XmlTag
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.NAME_ATTRIBUTE

/**
 * Renames the name attribute of the XML color tag that contains the hex color
 * (for example: <color name="color1">#8D90A1</color> becomes <color name="regal_blue">#8D90A1</color>)
 */
@Suppress("DialogTitleCapitalization")
class NameXmlColorIntention(private val text: String, private val hexColor: HexColor, private val find: (color: HexColor) -> Pair<HexColor, Color>, private val tag: XmlTag? = null) : IntentionAction {

    override fun getFamilyName(): String = "Name That Color"
    override fun getText(): String = text
    override fun startInWriteAction(): Boolean = true
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean = true

    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (file == null) return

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