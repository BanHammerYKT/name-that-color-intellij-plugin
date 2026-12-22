package il.co.galex.namethatcolor.plugin.quickfix

import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.xml.XmlTag
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR

class NameXmlColorQuickFixTest : BasePlatformTestCase() {

    private fun fix(
            text: String = NAME_THAT_COLOR,
            input: String,
            palette: (HexColor) -> Pair<HexColor, Color> = ColorNameFinder::findColor,
            tag: XmlTag? = null
    ) = NameXmlColorQuickFix(text, HexColor(input), palette, tag)

    fun `test rename color tag`() {
        myFixture.configureByText(
                "colors.xml",
                """<resources><color name="color1">#000080</color></resources>"""
        )
        fix(input = "#000080").rename(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        myFixture.checkResult("""<resources><color name="$expectedName">#000080</color></resources>""")
    }

    fun `test rename with material palette`() {
        // 880E4F is "pink_900" in the material palette
        myFixture.configureByText(
                "colors.xml",
                """<resources><color name="color1">#880E4F</color></resources>"""
        )
        fix(
                text = NAME_THAT_MATERIAL_COLOR,
                input = "#880E4F",
                palette = ColorNameFinder::findMaterialColor
        ).rename(project, myFixture.file)

        val expectedName = ColorNameFinder.findMaterialColor(HexColor("#880E4F")).second.name.toXmlName(null)
        myFixture.checkResult("""<resources><color name="$expectedName">#880E4F</color></resources>""")
    }

    fun `test rename item tag with color type`() {
        myFixture.configureByText(
                "colors.xml",
                """<resources><item name="color1" type="color">#000080</item></resources>"""
        )
        fix(input = "#000080").rename(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        myFixture.checkResult("""<resources><item name="$expectedName" type="color">#000080</item></resources>""")
    }

    fun `test similar colors rename their own tag when tag is passed`() {
        myFixture.configureByText(
                "colors.xml",
                """<resources><color name="color1">#FF880E4F</color><color name="color2">#880E4F</color></resources>"""
        )

        // build the fix for the exact #880E4F tag (as the inspection does)
        val tag = PsiTreeUtil.findChildrenOfType(myFixture.file, XmlTag::class.java)
                .first { it.text.trim() == "#880E4F" }

        fix(input = "#880E4F", tag = tag).rename(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("#880E4F")).second.name.toXmlName(null)
        myFixture.checkResult(
                """<resources><color name="color1">#FF880E4F</color><color name="$expectedName">#880E4F</color></resources>"""
        )
    }

    fun `test quick fix does nothing when already named`() {
        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        myFixture.configureByText(
                "colors.xml",
                """<resources><color name="$expectedName">#000080</color></resources>"""
        )

        fix(input = "#000080").rename(project, myFixture.file)

        myFixture.checkResult(
                """<resources><color name="$expectedName">#000080</color></resources>"""
        )
    }
}