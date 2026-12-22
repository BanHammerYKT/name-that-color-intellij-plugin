package il.co.galex.namethatcolor.plugin.inspection

import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.core.manager.ColorNameFinder
import il.co.galex.namethatcolor.core.model.HexColor
import il.co.galex.namethatcolor.core.util.toXmlName
import il.co.galex.namethatcolor.plugin.util.COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR
import il.co.galex.namethatcolor.plugin.util.XML_COLOR_ANNOTATION_MESSAGE

class XmlColorNamingInspectionTest : BasePlatformTestCase() {

    private fun highlight(code: String): List<HighlightInfo> {
        myFixture.configureByText("colors.xml", code)
        myFixture.enableInspections(XmlColorNamingInspection::class.java)
        return myFixture.doHighlighting()
    }

    private fun weakWarningMessages(highlights: List<HighlightInfo>): List<String> =
            highlights.filter { it.severity == HighlightSeverity.WEAK_WARNING }
                    .map { it.description }

    private fun quickFixNames(highlights: List<HighlightInfo>): List<String> =
            highlights.flatMap { highlight ->
                highlight.quickFixActionRanges.map { it.first.action?.text }
            }.filterNotNull()

    fun `test raw color inside resources is reported with wrap quick fixes`() {
        val highlights = highlight("<resources>#000080</resources>")
        assertTrue(weakWarningMessages(highlights).contains(COLOR_ANNOTATION_MESSAGE))
        val fixes = quickFixNames(highlights)
        assertTrue(fixes.contains(NAME_THAT_COLOR))
        assertTrue(fixes.contains(NAME_THAT_MATERIAL_COLOR))
    }

    fun `test unnamed color tag is reported with rename quick fixes`() {
        val highlights = highlight("""<resources><color name="color1">#000080</color></resources>""")
        assertTrue(weakWarningMessages(highlights).contains(XML_COLOR_ANNOTATION_MESSAGE))
        val fixes = quickFixNames(highlights)
        assertTrue(fixes.contains(NAME_THAT_COLOR))
        assertTrue(fixes.contains(NAME_THAT_MATERIAL_COLOR))
    }

    fun `test already correctly named color tag is not reported`() {
        // 000080 is "Navy Blue" -> navy_blue, the tag is already named after it
        val expectedName = ColorNameFinder.findColor(HexColor("#000080")).second.name.toXmlName(null)
        val highlights = highlight("""<resources><color name="$expectedName">#000080</color></resources>""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }

    fun `test color in non color tag is not reported`() {
        val highlights = highlight("""<resources><string name="label">#000080</string></resources>""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }

    fun `test non color text is not reported`() {
        val highlights = highlight("""<resources><color name="label">hello</color></resources>""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }
}