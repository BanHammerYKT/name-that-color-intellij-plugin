package il.co.galex.namethatcolor.plugin.intention

import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toKotlinName
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR
import org.jetbrains.kotlin.psi.KtConstantExpression

class NameKotlinColorIntentionTest : BasePlatformTestCase() {

    fun `test rename string color property`() {
        myFixture.configureByText("Test.kt", """val color1 = "#000080"""")
        myFixture.launchAction(myFixture.findSingleIntention(NAME_THAT_COLOR))
        myFixture.checkResult("""val navyBlue = "#000080"""")
    }

    fun `test rename integer color inside Color call`() {
        myFixture.configureByText("Test.kt", "val color1 = Color(0x000080)")
        myFixture.launchAction(myFixture.findSingleIntention(NAME_THAT_COLOR))
        myFixture.checkResult("val navyBlue = Color(0x000080)")
    }

    fun `test rename with material palette`() {
        // 880E4F is "pink_900" in the material palette
        myFixture.configureByText("Test.kt", "val color1 = Color(0x880E4F)")
        myFixture.launchAction(myFixture.findSingleIntention(NAME_THAT_MATERIAL_COLOR))
        myFixture.checkResult("val pink_900 = Color(0x880E4F)")
    }

    fun `test rename parameter`() {
        myFixture.configureByText("Test.kt", """fun render(color: String = "#000080") {}""")
        myFixture.launchAction(myFixture.findSingleIntention(NAME_THAT_COLOR))
        myFixture.checkResult("""fun render(navyBlue: String = "#000080") {}""")
    }

    fun `test similar colors rename their own declaration when literal is passed`() {
        myFixture.configureByText(
                "Test.kt",
                "val color1 = Color(0xFF880E4F)\nval color2 = Color(0x880E4F)"
        )

        // build the intention for the exact 0x880E4F literal (as the annotator does)
        val literal = PsiTreeUtil.findChildrenOfType(myFixture.file, KtConstantExpression::class.java)
                .first { it.text == "0x880E4F" }
        val intention = NameKotlinColorIntention(NAME_THAT_COLOR, HexColor("880E4F"), ColorNameFinder::findColor, literal)

        intention.invoke(project, myFixture.editor, myFixture.file)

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
        val intention = NameKotlinColorIntention(NAME_THAT_COLOR, HexColor("880E4F"), ColorNameFinder::findColor)

        intention.invoke(project, myFixture.editor, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("880E4F")).second.name.toKotlinName(null)
        myFixture.checkResult("val color1 = Color(0xFF880E4F)\nval $expectedName = Color(0x880E4F)")
    }

    fun `test intention does nothing when already named`() {
        myFixture.configureByText("Test.kt", """val navyBlue = "#000080"""")

        val intention = NameKotlinColorIntention(NAME_THAT_COLOR, HexColor("#000080"), ColorNameFinder::findColor)

        intention.invoke(project, myFixture.editor, myFixture.file)

        myFixture.checkResult("""val navyBlue = "#000080"""")
    }
}