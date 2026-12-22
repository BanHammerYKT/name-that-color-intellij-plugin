package il.co.galex.namethatcolor.plugin.inspection

import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.plugin.util.KOTLIN_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_COLOR
import il.co.galex.namethatcolor.plugin.util.NAME_THAT_MATERIAL_COLOR

class KotlinColorNamingInspectionTest : BasePlatformTestCase() {

    private fun highlight(code: String): List<HighlightInfo> {
        myFixture.configureByText("Test.kt", code)
        myFixture.enableInspections(KotlinColorNamingInspection::class.java)
        return myFixture.doHighlighting()
    }

    private fun weakWarningMessages(highlights: List<HighlightInfo>): List<String> =
            highlights.filter { it.severity == HighlightSeverity.WEAK_WARNING }
                    .map { it.description }

    private fun quickFixNames(highlights: List<HighlightInfo>): List<String> =
            highlights.flatMap { highlight ->
                highlight.quickFixActionRanges.map { it.first.action?.text }
            }.filterNotNull()

    fun `test string color in property gets a weak warning with both quick fixes`() {
        val highlights = highlight("""val color1 = "#000080"""")
        assertTrue(weakWarningMessages(highlights).contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
        val fixes = quickFixNames(highlights)
        assertTrue(fixes.contains(NAME_THAT_COLOR))
        assertTrue(fixes.contains(NAME_THAT_MATERIAL_COLOR))
    }

    fun `test integer color inside Color call is reported`() {
        val highlights = highlight("val color1 = Color(0x000080)")
        assertTrue(weakWarningMessages(highlights).contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
    }

    fun `test string color in parameter is reported`() {
        val highlights = highlight("""fun render(color: String = "#000080") {}""")
        assertTrue(weakWarningMessages(highlights).contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
    }

    fun `test plain hex constant outside Color call is not reported`() {
        val highlights = highlight("val mask = 0x000080")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }

    fun `test string without hash is not reported`() {
        val highlights = highlight("""val text = "000080"""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }

    fun `test already correctly named declaration is not reported`() {
        // 000080 is "Navy Blue" -> navyBlue, the declaration is already named after it
        val highlights = highlight("""val navyBlue = "#000080"""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }

    fun `test color outside any declaration is not reported`() {
        val highlights = highlight("""fun render() { print("#000080") }""")
        assertTrue(weakWarningMessages(highlights).isEmpty())
    }
}