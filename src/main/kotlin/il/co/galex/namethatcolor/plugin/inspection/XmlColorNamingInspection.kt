package il.co.galex.namethatcolor.plugin.inspection

import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.xml.XmlTag
import com.intellij.psi.xml.XmlText
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.quickfix.NameXmlColorQuickFix
import il.co.galex.namethatcolor.plugin.quickfix.WrapXmlColorQuickFix
import il.co.galex.namethatcolor.plugin.util.*

/**
 * Highlights hexadecimal colors inside XML color resource files (usually colors.xml)
 * and offers quick fixes to name them (Name that color / Material color).
 *
 * Two situations are handled:
 * - raw color text directly inside <resources>: offers to wrap it into a <color> tag
 * - color inside a named tag (e.g. <color name="...">): offers to rename the tag
 */
class XmlColorNamingInspection : LocalInspectionTool() {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                // only raw text nodes can hold an unnamed color
                if (element !is XmlText) return
                val parentTag = element.parent as? XmlTag ?: return

                try {
                    val color = HexColor(element.text)

                    when (parentTag.name) {
                        // raw color text directly inside <resources>: offer to wrap it into a <color> tag
                        RESOURCES_TAG_NAME -> holder.registerProblem(
                                element,
                                COLOR_ANNOTATION_MESSAGE,
                                ProblemHighlightType.WEAK_WARNING,
                                WrapXmlColorQuickFix(NAME_THAT_COLOR, color, ColorNameFinder::findColor),
                                WrapXmlColorQuickFix(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor)
                        )

                        // color inside a named tag (e.g. <color name="...">): offer to rename the tag
                        else -> if (isColorTag(parentTag)) renameIfPossible(parentTag, color, element, holder)
                    }
                } catch (_: Exception) {
                    // found that a color is not valid for us, ignoring it
                }
            }
        }
    }

    /**
     * a tag that holds a named color, e.g. <color name="..."> or <item name="..." type="color">
     */
    private fun isColorTag(tag: XmlTag): Boolean {
        if (tag.getAttributeValue(NAME_ATTRIBUTE) == null) return false
        return tag.name == COLOR_TAG_NAME || tag.getAttributeValue(TYPE_ATTRIBUTE) == COLOR_TYPE_ATTRIBUTE_VALUE
    }

    private fun renameIfPossible(tag: XmlTag, color: HexColor, element: XmlText, holder: ProblemsHolder) {

        // names that the tag would get from each palette
        val colorName = ColorNameFinder.findColor(color).second.name.toXmlName(color.percentAlpha)
        val materialName = ColorNameFinder.findMaterialColor(color).second.name.toXmlName(color.percentAlpha)

        // the tag is already named after the color, nothing to suggest
        val currentName = tag.getAttributeValue(NAME_ATTRIBUTE)
        if (currentName == colorName || currentName == materialName) return

        // color list from name that color + material palette quick fixes
        holder.registerProblem(
                element,
                XML_COLOR_ANNOTATION_MESSAGE,
                ProblemHighlightType.WEAK_WARNING,
                NameXmlColorQuickFix(NAME_THAT_COLOR, color, ColorNameFinder::findColor, tag),
                NameXmlColorQuickFix(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor, tag)
        )
    }
}