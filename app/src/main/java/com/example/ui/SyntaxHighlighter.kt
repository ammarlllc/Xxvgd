package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.model.CodeLanguage
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SyntaxComment
import com.example.ui.theme.SyntaxFunction
import com.example.ui.theme.SyntaxKeyword
import com.example.ui.theme.SyntaxNumber
import com.example.ui.theme.SyntaxString
import com.example.ui.theme.TextPrimary

private val PYTHON_KEYWORDS = setOf(
    "False", "None", "True", "and", "as", "assert", "async", "await", "break",
    "class", "continue", "def", "del", "elif", "else", "except", "finally", "for",
    "from", "global", "if", "import", "in", "is", "lambda", "nonlocal", "not", "or",
    "pass", "raise", "return", "try", "while", "with", "yield", "print", "range", "len"
)

private val GO_KEYWORDS = setOf(
    "break", "case", "chan", "const", "continue", "default", "defer", "else",
    "fallthrough", "for", "func", "go", "goto", "if", "import", "interface",
    "map", "package", "range", "return", "select", "struct", "switch", "type",
    "var", "fmt", "make", "len", "cap", "append", "close", "string", "int", "bool",
    "error", "nil", "true", "false"
)

private val TOKEN_REGEX = Regex(
    """(#[^\n]*|//[^\n]*|\"\"\"[\s\S]*?\"\"\"|'''[\s\S]*?'''|`[^`]*`|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)"""
)

fun highlightCode(code: String, language: CodeLanguage): AnnotatedString {
    val keywords = when (language) {
        CodeLanguage.PYTHON -> PYTHON_KEYWORDS
        CodeLanguage.GO -> GO_KEYWORDS
    }
    val commentPrefix = when (language) {
        CodeLanguage.PYTHON -> "#"
        CodeLanguage.GO -> "//"
    }
    val accentColor: Color = when (language) {
        CodeLanguage.PYTHON -> NeonEmerald
        CodeLanguage.GO -> CyberCyan
    }

    return buildAnnotatedString {
        append(code)
        addStyle(SpanStyle(color = TextPrimary), 0, code.length)

        for (match in TOKEN_REGEX.findAll(code)) {
            val token = match.value
            val start = match.range.first
            val end = match.range.last + 1

            when {
                token.startsWith(commentPrefix) -> {
                    addStyle(
                        SpanStyle(color = SyntaxComment, fontStyle = FontStyle.Italic),
                        start,
                        end
                    )
                }
                token.startsWith("\"") || token.startsWith("'") || token.startsWith("`") -> {
                    addStyle(SpanStyle(color = SyntaxString), start, end)
                }
                token.first().isDigit() -> {
                    addStyle(SpanStyle(color = SyntaxNumber), start, end)
                }
                token in keywords -> {
                    addStyle(
                        SpanStyle(color = SyntaxKeyword, fontWeight = FontWeight.SemiBold),
                        start,
                        end
                    )
                }
                end < code.length && code[end] == '(' -> {
                    addStyle(SpanStyle(color = SyntaxFunction), start, end)
                }
                token == "main" || token == "__main__" -> {
                    addStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold), start, end)
                }
            }
        }
    }
}

class CodeSyntaxVisualTransformation(
    private val language: CodeLanguage
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = highlightCode(text.text, language),
            offsetMapping = OffsetMapping.Identity
        )
    }
}
