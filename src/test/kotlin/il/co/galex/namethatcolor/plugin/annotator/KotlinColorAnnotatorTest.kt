package il.co.galex.namethatcolor.plugin.annotator

import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import il.co.galex.namethatcolor.plugin.util.KOTLIN_COLOR_ANNOTATION_MESSAGE
import il.co.galex.namethatcolor.plugin.util.KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE

class KotlinColorAnnotatorTest : BasePlatformTestCase() {

    private fun weakWarningMessages(): List<String> =
            myFixture.doHighlighting()
                    .filter { it.severity == HighlightSeverity.WEAK_WARNING }
                    .map { it.description }

    fun `test string color in property is annotated`() {
        myFixture.configureByText("Test.kt", """val color1 = "#000080"""")
        val messages = weakWarningMessages()
        assertTrue(messages.contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
        assertTrue(messages.contains(KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE))
    }

    fun `test integer color inside Color call is annotated`() {
        myFixture.configureByText("Test.kt", "val color1 = Color(0x000080)")
        val messages = weakWarningMessages()
        assertTrue(messages.contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
        assertTrue(messages.contains(KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE))
    }

    fun `test string color in parameter is annotated`() {
        myFixture.configureByText("Test.kt", """fun render(color: String = "#000080") {}""")
        val messages = weakWarningMessages()
        assertTrue(messages.contains(KOTLIN_COLOR_ANNOTATION_MESSAGE))
        assertTrue(messages.contains(KOTLIN_MATERIAL_COLOR_ANNOTATION_MESSAGE))
    }

    fun `test plain hex constant outside Color call is not annotated`() {
        myFixture.configureByText("Test.kt", "val mask = 0x000080")
        assertTrue(weakWarningMessages().isEmpty())
    }

    fun `test string without hash is not annotated`() {
        myFixture.configureByText("Test.kt", """val text = "000080"""")
        assertTrue(weakWarningMessages().isEmpty())
    }

    fun `test already correctly named declaration is not annotated`() {
        // 000080 is "Navy Blue" -> navyBlue, the declaration is already named after it
        myFixture.configureByText("Test.kt", """val navyBlue = "#000080"""")
        assertTrue(weakWarningMessages().isEmpty())
    }

    fun `test color outside any declaration is not annotated`() {
        myFixture.configureByText("Test.kt", """fun render() { print("#000080") }""")
        assertTrue(weakWarningMessages().isEmpty())
    }
}