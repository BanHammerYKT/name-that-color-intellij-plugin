package il.co.galex.namethatcolor.plugin.quickfix

import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toKotlinName
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR
import org.jetbrains.kotlin.psi.KtConstantExpression

class NameKotlinColorQuickFixTest : BasePlatformTestCase() {

    private fun fix(
            text: String = NAME_THAT_COLOR,
            input: String,
            palette: (HexColor) -> Pair<HexColor, Color> = ColorNameFinder::findColor,
            literal: PsiElement? = null
    ) = NameKotlinColorQuickFix(text, HexColor(input), palette, literal)

    fun `test rename string color property`() {
        myFixture.configureByText("Test.kt", """val color1 = "#000080"""")
        fix(input = "#000080").rename(project, myFixture.file)
        myFixture.checkResult("""val navyBlue = "#000080"""")
    }

    fun `test rename integer color inside Color call`() {
        myFixture.configureByText("Test.kt", "val color1 = Color(0x000080)")
        fix(input = "000080").rename(project, myFixture.file)
        myFixture.checkResult("val navyBlue = Color(0x000080)")
    }

    fun `test rename with material palette`() {
        // 880E4F is "pink_900" in the material palette
        myFixture.configureByText("Test.kt", "val color1 = Color(0x880E4F)")
        fix(
                text = NAME_THAT_MATERIAL_COLOR,
                input = "880E4F",
                palette = ColorNameFinder::findMaterialColor
        ).rename(project, myFixture.file)
        myFixture.checkResult("val pink_900 = Color(0x880E4F)")
    }

    fun `test rename parameter`() {
        myFixture.configureByText("Test.kt", """fun render(color: String = "#000080") {}""")
        fix(input = "#000080").rename(project, myFixture.file)
        myFixture.checkResult("""fun render(navyBlue: String = "#000080") {}""")
    }

    fun `test similar colors rename their own declaration when literal is passed`() {
        myFixture.configureByText(
                "Test.kt",
                "val color1 = Color(0xFF880E4F)\nval color2 = Color(0x880E4F)"
        )

        // build the fix for the exact 0x880E4F literal (as the annotator does)
        val literal = PsiTreeUtil.findChildrenOfType(myFixture.file, KtConstantExpression::class.java)
                .first { it.text == "0x880E4F" }

        fix(input = "880E4F", literal = literal).rename(project, myFixture.file)

        // only color2 is renamed, color1 keeps its name
        val expectedName = ColorNameFinder.findColor(HexColor("880E4F")).second.name.toKotlinName(null)
        myFixture.checkResult("val color1 = Color(0xFF880E4F)\nval $expectedName = Color(0x880E4F)")
    }

    fun `test similar colors fallback search matches the whole literal exactly`() {
        myFixture.configureByText(
                "Test.kt",
                "val color1 = Color(0xFF880E4F)\nval color2 = Color(0x880E4F)"
        )

        // no literal passed: the fallback must not confuse 0x880E4F with 0xFF880E4F
        fix(input = "880E4F").rename(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("880E4F")).second.name.toKotlinName(null)
        myFixture.checkResult("val color1 = Color(0xFF880E4F)\nval $expectedName = Color(0x880E4F)")
    }

    fun `test quick fix does nothing when already named`() {
        myFixture.configureByText("Test.kt", """val navyBlue = "#000080"""")

        fix(input = "#000080").rename(project, myFixture.file)

        myFixture.checkResult("""val navyBlue = "#000080"""")
    }
}