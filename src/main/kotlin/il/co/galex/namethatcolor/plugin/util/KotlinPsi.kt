package il.co.galex.namethatcolor.plugin.util

import com.intellij.psi.PsiElement
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty

/**
 * finds the nearest val/var property or parameter that can be renamed
 */
fun findRenameTarget(element: PsiElement): KtNamedDeclaration? {
    var current: PsiElement? = element
    while (current != null && current !is KtProperty && current !is KtParameter) {
        current = current.parent
    }
    return current as? KtNamedDeclaration
}