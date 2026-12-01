package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.ui.theme.AppTheme

private val stringsAndWords =
    """"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'|\b(?:0[xX][0-9a-fA-F]+|\d+(?:\.\d+)?)\b|\b[A-Za-z_]\w*\b"""
private val cTokens = Regex("""//[^\n]*|/\*[\s\S]*?(?:\*/|$)|(?m:^[ \t]*#\w+)|""" + stringsAndWords)
private val managedTokens = Regex("""//[^\n]*|/\*[\s\S]*?(?:\*/|$)|""" + stringsAndWords)
private val pythonTokens = Regex("""#[^\n]*|"{3}[\s\S]*?"{3}|'{3}[\s\S]*?'{3}|""" + stringsAndWords)
private const val cKeywords =
    "auto break case char const continue default do double else enum float for goto if int long return short signed sizeof static struct switch typedef union unsigned void volatile while"
private const val managedKeywords =
    "abstract break case catch char class continue default do double else enum false final finally float for if int interface long new null private protected public return short static super switch this throw true try void while"
private val keywords =
    mapOf(
            0 to
                "$cKeywords bool class constexpr delete false namespace new nullptr public template true using",
            1 to
                "$managedKeywords async await bool decimal foreach internal namespace override string using var",
            2 to
                "$managedKeywords boolean extends implements import instanceof package synchronized throws",
            3 to cKeywords,
            4 to
                "and as assert async await break class continue def del elif else except False finally for from global if import in is lambda None nonlocal not or pass raise return True try while with yield",
        )
        .mapValues { (_, words) -> words.split(" ").toSet() }

private data class CodeColors(
    val keyword: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val directive: Color,
)

private val lightCodeColors =
    CodeColors(
        keyword = Color(0xFF0037A6),
        string = Color(0xFF9E251C),
        number = Color(0xFF00675B),
        comment = Color(0xFF3C6D27),
        directive = Color(0xFF783E87),
    )

private val darkCodeColors =
    CodeColors(
        keyword = Color(0xFF82AAFF),
        string = Color(0xFFF0A58F),
        number = Color(0xFFA8DFA7),
        comment = Color(0xFF9DBA87),
        directive = Color(0xFFE4ADEE),
    )

@Composable
internal fun codeHighlighting(language: Int?): VisualTransformation {
    val colors =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) darkCodeColors
        else lightCodeColors
    return remember(language, colors) {
        val words = keywords[language]
        if (words == null) VisualTransformation.None
        else
            VisualTransformation { source ->
                val tokens =
                    when (language) {
                        0,
                        3 -> cTokens
                        4 -> pythonTokens
                        else -> managedTokens
                    }
                val highlighted = buildAnnotatedString {
                    append(source)
                    tokens.findAll(source.text).forEach { match ->
                        val token = match.value.trimStart()
                        val style =
                            when {
                                token.startsWith("//") ||
                                    token.startsWith("/*") ||
                                    (language == 4 && token.startsWith("#")) ->
                                    SpanStyle(color = colors.comment)
                                token.startsWith("\"") || token.startsWith("'") ->
                                    SpanStyle(color = colors.string)
                                token.firstOrNull()?.isDigit() == true ->
                                    SpanStyle(color = colors.number)
                                token.startsWith("#") -> SpanStyle(color = colors.directive)
                                token in words ->
                                    SpanStyle(color = colors.keyword, fontWeight = FontWeight.Bold)
                                else -> null
                            }
                        if (style != null) addStyle(style, match.range.first, match.range.last + 1)
                    }
                }
                TransformedText(highlighted, OffsetMapping.Identity)
            }
    }
}

internal fun starterCode(language: Int): String =
    when (language) {
        0 -> "#include <iostream>\n\nint main() {\n    return 0;\n}\n"
        1 -> "using System;\n\nclass Program {\n    static void Main() {\n    }\n}\n"
        2 -> "public class Main {\n    public static void main(String[] args) {\n    }\n}\n"
        3 -> "#include <stdio.h>\n\nint main(void) {\n    return 0;\n}\n"
        4 -> "def main():\n    pass\n\nif __name__ == \"__main__\":\n    main()\n"
        else -> ""
    }

@Preview(name = "Подсветка C++", widthDp = 640, heightDp = 320, showBackground = true)
@Composable
private fun CodeHighlightingPreview() {
    AppTheme {
        SolutionCodeField(
            starterCode(0),
            0,
            {},
            Modifier.fillMaxSize().padding(16.dp),
            readOnly = true,
        )
    }
}
