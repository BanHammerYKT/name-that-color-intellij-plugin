package il.co.galex.namethatcolor.plugin.annotator

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.xml.XmlTextImpl
import com.intellij.psi.xml.XmlTag
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.intention.NameColorIntention
import il.co.galex.namethatcolor.plugin.intention.NameXmlColorIntention
import il.co.galex.namethatcolor.plugin.util.*

class ColorAnnotator : Annotator {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {

        try {
            val color = HexColor(element.text)
            val parentTag = (element.parent as XmlTextImpl).parentTag ?: return

            when (parentTag.name) {
                // raw color text directly inside <resources>: offer to wrap it into a <color> tag
                RESOURCES_TAG_NAME -> {

                    // color list from name that color
                    holder.newAnnotation(HighlightSeverity.WEAK_WARNING, COLOR_ANNOTATION_MESSAGE)
                            .newFix(NameColorIntention(NAME_THAT_COLOR, color, ColorNameFinder::findColor))
                            .registerFix()
                            .create()

                    // material color palette
                    holder.newAnnotation(HighlightSeverity.WEAK_WARNING, MATERIAL_COLOR_ANNOTATION_MESSAGE)
                            .newFix(NameColorIntention(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor))
                            .registerFix()
                            .create()
                }

                // color inside a named tag (e.g. <color name="...">): offer to rename the tag
                else -> if (isColorTag(parentTag)) renameIfPossible(parentTag, color, holder)
            }
        } catch (e: Exception) {
            // found that a color is not valid for us, ignoring it
        }
    }

    /**
     * a tag that holds a named color, e.g. <color name="..."> or <item name="..." type="color">
     */
    private fun isColorTag(tag: XmlTag): Boolean {
        if (tag.getAttributeValue(NAME_ATTRIBUTE) == null) return false
        return tag.name == COLOR_TAG_NAME || tag.getAttributeValue(TYPE_ATTRIBUTE) == COLOR_TYPE_ATTRIBUTE_VALUE
    }

    private fun renameIfPossible(tag: XmlTag, color: HexColor, holder: AnnotationHolder) {

        // names that the tag would get from each palette
        val colorName = ColorNameFinder.findColor(color).second.name.toXmlName(color.percentAlpha)
        val materialName = ColorNameFinder.findMaterialColor(color).second.name.toXmlName(color.percentAlpha)

        // the tag is already named after the color, nothing to suggest
        val currentName = tag.getAttributeValue(NAME_ATTRIBUTE)
        if (currentName == colorName || currentName == materialName) return

        // color list from name that color
        holder.newAnnotation(HighlightSeverity.WEAK_WARNING, XML_COLOR_ANNOTATION_MESSAGE)
                .newFix(NameXmlColorIntention(NAME_THAT_COLOR, color, ColorNameFinder::findColor, tag))
                .registerFix()
                .create()

        // material color palette
        holder.newAnnotation(HighlightSeverity.WEAK_WARNING, XML_MATERIAL_COLOR_ANNOTATION_MESSAGE)
                .newFix(NameXmlColorIntention(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor, tag))
                .registerFix()
                .create()
    }
}