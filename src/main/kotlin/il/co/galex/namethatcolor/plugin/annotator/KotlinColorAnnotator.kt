package il.co.galex.namethatcolor.plugin.annotator

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiElement
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.plugin.intention.NameKotlinColorIntention
import il.co.galex.namethatcolor.plugin.util.KOTLIN_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry

/**
 * Highlights hexadecimal color strings inside Kotlin (.kt) files and offers quick fixes
 * to name them (Name that color / Material color)
 */
class KotlinColorAnnotator : Annotator {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {

        if (element !is KtLiteralStringTemplateEntry) return

        try {
            // only strings explicitly marked as colors (starting with '#') to avoid false positives
            if (!element.text.startsWith("#")) return

            val color = HexColor(element.text)

            // color list from name that color
            holder.newAnnotation(HighlightSeverity.ERROR, KOTLIN_COLOR_ANNOTATION_MESSAGE)
                    .newFix(NameKotlinColorIntention(NAME_THAT_COLOR, color, ColorNameFinder::findColor))
                    .registerFix()
                    .create()

            // material color palette
            holder.newAnnotation(HighlightSeverity.ERROR, KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE)
                    .newFix(NameKotlinColorIntention(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor))
                    .registerFix()
                    .create()
        } catch (e: Exception) {
            // found that a color is not valid for us, ignoring it
        }
    }
}