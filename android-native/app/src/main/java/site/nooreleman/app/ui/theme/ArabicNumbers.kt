package site.nooreleman.app.ui.theme

/** Render numeric labels in the Arabic script used by the reading screens. */
internal fun arabicDigits(label: String): String = label.map { char ->
    when (char) {
        in '0'..'9' -> '\u0660' + (char - '0')
        '%' -> '\u066A'
        '.' -> '\u066B'
        else -> char
    }
}.joinToString("")
