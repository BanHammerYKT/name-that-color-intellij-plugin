package il.co.galex.namethatcolor.plugin.quickfix

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.Color
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR

class WrapXmlColorQuickFixTest : BasePlatformTestCase() {

    private fun fix(
            text: String = NAME_THAT_COLOR,
            input: String,
            palette: (HexColor) -> Pair<HexColor, Color> = ColorNameFinder::findColor
    ) = WrapXmlColorQuickFix(text, HexColor(input), palette)

    fun `test wrap raw color into color tag`() {
        myFixture.configureByText("colors.xml", """<resources>#000080</resources>""")
        fix(input = "#000080").wrap(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        myFixture.checkResult("""<resources><color name="$expectedName">#000080</color></resources>""")
    }

    fun `test wrap with material palette`() {
        myFixture.configureByText("colors.xml", """<resources>#880E4F</resources>""")
        fix(
                text = NAME_THAT_MATERIAL_COLOR,
                input = "#880E4F",
                palette = ColorNameFinder::findMaterialColor
        ).wrap(project, myFixture.file)

        val expectedName = ColorNameFinder.findMaterialColor(HexColor("#880E4F")).second.name.toXmlName(null)
        myFixture.checkResult("""<resources><color name="$expectedName">#880E4F</color></resources>""")
    }

    fun `test wrap keeps text before and after the color`() {
        myFixture.configureByText("colors.xml", """<resources>prefix#000080suffix</resources>""")
        fix(input = "#000080").wrap(project, myFixture.file)

        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        myFixture.checkResult(
                """<resources>prefix<color name="$expectedName">#000080</color>suffix</resources>"""
        )
    }
}