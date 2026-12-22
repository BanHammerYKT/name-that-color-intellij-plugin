package il.co.galex.namethatcolor.plugin.util

/**
 * strips the 0x prefix from a hex literal text (0xFF5733 -> FF5733)
 */
fun String.stripHexPrefix(): String =
        if (startsWith("0x", ignoreCase = true)) substring(2) else this

/**
 * checks that a Kotlin color literal text (string "#FF5733" or integer 0xFF5733)
 * matches the color input exactly, so that similar colors like 0x880E4F and
 * 0xFF880E4F are not confused with each other
 */
fun matchesColorLiteral(literalText: String, colorInput: String): Boolean =
        literalText.stripHexPrefix().equals(colorInput, ignoreCase = true)