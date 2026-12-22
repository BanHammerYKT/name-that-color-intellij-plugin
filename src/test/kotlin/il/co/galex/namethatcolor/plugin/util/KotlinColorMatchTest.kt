package il.co.galex.namethatcolor.plugin.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KotlinColorMatchTest {

    @Test
    fun `strip hex prefix`() {
        assertEquals("FF5733", "0xFF5733".stripHexPrefix())
        assertEquals("FF5733", "0XFF5733".stripHexPrefix())
        assertEquals("#FF5733", "#FF5733".stripHexPrefix())
        assertEquals("FF5733", "FF5733".stripHexPrefix())
    }

    @Test
    fun `integer literal matches exactly`() {
        assertTrue(matchesColorLiteral("0x880E4F", "880E4F"))
        assertTrue(matchesColorLiteral("0X880E4F", "880E4f"))
    }

    @Test
    fun `similar colors are not confused`() {
        // regression: 0x880E4F used to be found inside 0xFF880E4F by substring search
        assertFalse(matchesColorLiteral("0xFF880E4F", "880E4F"))
        assertFalse(matchesColorLiteral("0x880E4F", "FF880E4F"))
    }

    @Test
    fun `string literal matches exactly`() {
        assertTrue(matchesColorLiteral("#000080", "#000080"))
        assertTrue(matchesColorLiteral("#000080", "#000080"))
        assertFalse(matchesColorLiteral("#000080", "#000081"))
    }
}