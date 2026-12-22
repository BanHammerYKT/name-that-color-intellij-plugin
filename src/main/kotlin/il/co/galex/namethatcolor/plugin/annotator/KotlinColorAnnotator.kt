package il.co.galex.namethatcolor.plugin.annotator

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiElement
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toKotlinName
import il.co.galex.namethatcolor.plugin.intention.NameKotlinColorIntention
import il.co.galex.namethatcolor.plugin.util.KOTLIN_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR
import il.co.galex.namethatcolor.plugin.util.findRenameTarget
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtValueArgument

/**
 * Highlights hexadecimal colors inside Kotlin (.kt) files and offers quick fixes
 * to name them (Name that color / Material color).
 *
 * Supported formats:
 * - string colors: "#FF5733", "#F33", "#8D90A1FF"
 * - integer colors inside a Color(...) call: Color(0xFF5733), Color(0x8D90A1FF)
 */
class KotlinColorAnnotator : Annotator {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {

        val input = when (element) {
            // string colors, only ones explicitly marked with '#' to avoid false positives
            is KtLiteralStringTemplateEntry -> element.text.takeIf { it.startsWith("#") }

            // integer colors (e.g. inside Color(0xFF5733)), only valid hex formats
            is KtConstantExpression ->
                element.text.takeIf { HEX_INT_REGEX.matches(it) && isColorCallArgument(element) }

            else -> null
        } ?: return

        // only offer the rename quick fix when the color lives in a renameable declaration (val/var or parameter)
        val declaration = findRenameTarget(element) ?: return
        val currentName = declaration?.name

        try {
            val color = HexColor(stripHexPrefix(input))

            // names that the declaration would get from each palette
            val colorName = ColorNameFinder.findColor(color).second.name.toKotlinName(color.percentAlpha)
            val materialName = ColorNameFinder.findMaterialColor(color).second.name.toKotlinName(color.percentAlpha)

            // the declaration is already named after the color, nothing to suggest
            if (currentName == colorName || currentName == materialName) return

            // color list from name that color (weak warning, not an error - the code is valid)
            holder.newAnnotation(HighlightSeverity.WEAK_WARNING, KOTLIN_COLOR_ANNOTATION_MESSAGE)
                    .newFix(NameKotlinColorIntention(NAME_THAT_COLOR, color, ColorNameFinder::findColor, element))
                    .registerFix()
                    .create()

            // material color palette
            holder.newAnnotation(HighlightSeverity.WEAK_WARNING, KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE)
                    .newFix(NameKotlinColorIntention(NAME_THAT_MATERIAL_COLOR, color, ColorNameFinder::findMaterialColor, element))
                    .registerFix()
                    .create()
        } catch (e: Exception) {
            // found that a color is not valid for us, ignoring it
        }
    }

    /**
     * checks that the literal is an argument of a Color(...) call,
     * so plain hex constants (bit masks, ids...) are not highlighted
     */
    private fun isColorCallArgument(element: PsiElement): Boolean {
        var current = element
        while (current.parent != null && current.parent !is KtValueArgument) {
            current = current.parent
        }
        val argument = current.parent as? KtValueArgument ?: return false
        val call = argument.parent?.parent as? KtCallExpression ?: return false
        return call.calleeExpression?.text == "Color"
    }

    private fun stripHexPrefix(text: String): String =
            if (text.startsWith("0x", ignoreCase = true)) text.substring(2) else text

    private companion object {
        // 0x followed by 3, 4, 6 or 8 hex digits (same formats as HexColor supports)
        val HEX_INT_REGEX = Regex("0[xX][0-9a-fA-F]{3}|0[xX][0-9a-fA-F]{4}|0[xX][0-9a-fA-F]{6}|0[xX][0-9a-fA-F]{8}")
    }
}