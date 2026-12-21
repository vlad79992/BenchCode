package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monkopedia.kodemirror.autocomplete.autocompletion
import com.monkopedia.kodemirror.autocomplete.closeBrackets
import com.monkopedia.kodemirror.autocomplete.closeBracketsKeymap
import com.monkopedia.kodemirror.autocomplete.completionKeymap
import com.monkopedia.kodemirror.commands.cursorDocEnd
import com.monkopedia.kodemirror.commands.cursorDocStart
import com.monkopedia.kodemirror.commands.cursorLineBoundaryBackward
import com.monkopedia.kodemirror.commands.cursorLineBoundaryForward
import com.monkopedia.kodemirror.commands.defaultKeymap
import com.monkopedia.kodemirror.commands.history
import com.monkopedia.kodemirror.commands.indentLess
import com.monkopedia.kodemirror.commands.selectDocEnd
import com.monkopedia.kodemirror.commands.selectDocStart
import com.monkopedia.kodemirror.commands.selectLineBoundaryBackward
import com.monkopedia.kodemirror.commands.selectLineBoundaryForward
import com.monkopedia.kodemirror.lang.cpp.cpp
import com.monkopedia.kodemirror.lang.java.java
import com.monkopedia.kodemirror.lang.python.python
import com.monkopedia.kodemirror.language.BracketMatchingConfig
import com.monkopedia.kodemirror.language.LanguageSupport
import com.monkopedia.kodemirror.language.StreamLanguage
import com.monkopedia.kodemirror.language.StreamParser
import com.monkopedia.kodemirror.language.StringStream
import com.monkopedia.kodemirror.language.defaultHighlightStyle
import com.monkopedia.kodemirror.language.foldGutter
import com.monkopedia.kodemirror.language.foldKeymap
import com.monkopedia.kodemirror.language.getIndentUnit
import com.monkopedia.kodemirror.language.indentOnInput
import com.monkopedia.kodemirror.language.indentService
import com.monkopedia.kodemirror.language.indentUnit
import com.monkopedia.kodemirror.language.matchBrackets
import com.monkopedia.kodemirror.language.syntaxHighlighting
import com.monkopedia.kodemirror.legacy.modes.ClikeState
import com.monkopedia.kodemirror.legacy.modes.csharp
import com.monkopedia.kodemirror.lint.lintKeymap
import com.monkopedia.kodemirror.search.highlightSelectionMatches
import com.monkopedia.kodemirror.search.searchKeymap
import com.monkopedia.kodemirror.state.allowMultipleSelections
import com.monkopedia.kodemirror.state.ChangeSpec
import com.monkopedia.kodemirror.state.DocPos
import com.monkopedia.kodemirror.state.EditorSelection
import com.monkopedia.kodemirror.state.Extension
import com.monkopedia.kodemirror.state.EditorState
import com.monkopedia.kodemirror.state.EditorStateConfig
import com.monkopedia.kodemirror.state.InsertContent
import com.monkopedia.kodemirror.state.Range
import com.monkopedia.kodemirror.state.RangeSet
import com.monkopedia.kodemirror.state.SelectionSpec
import com.monkopedia.kodemirror.state.Transaction
import com.monkopedia.kodemirror.state.TransactionSpec
import com.monkopedia.kodemirror.state.asDoc
import com.monkopedia.kodemirror.state.endPos
import com.monkopedia.kodemirror.state.extensionListOf
import com.monkopedia.kodemirror.view.Decoration
import com.monkopedia.kodemirror.view.DecorationSet
import com.monkopedia.kodemirror.view.EditorSession
import com.monkopedia.kodemirror.view.KeyBinding
import com.monkopedia.kodemirror.view.KodeMirror
import com.monkopedia.kodemirror.view.MarkDecorationSpec
import com.monkopedia.kodemirror.view.PluginValue
import com.monkopedia.kodemirror.view.ViewPlugin
import com.monkopedia.kodemirror.view.ViewUpdate
import com.monkopedia.kodemirror.view.crosshairCursor
import com.monkopedia.kodemirror.view.drawSelection
import com.monkopedia.kodemirror.view.dropCursor
import com.monkopedia.kodemirror.view.editable
import com.monkopedia.kodemirror.view.editorContentStyle
import com.monkopedia.kodemirror.view.editorTheme
import com.monkopedia.kodemirror.view.editorThemeFromColors
import com.monkopedia.kodemirror.view.highlightActiveLine
import com.monkopedia.kodemirror.view.highlightActiveLineGutter
import com.monkopedia.kodemirror.view.highlightSpecialChars
import com.monkopedia.kodemirror.view.keymapOf
import com.monkopedia.kodemirror.view.lineNumbers
import com.monkopedia.kodemirror.view.rectangularSelection
import com.monkopedia.kodemirror.view.setDoc
import com.monkopedia.kodemirror.view.tabRendering
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.jetbrains_mono_regular
import org.jetbrains.compose.resources.Font

@Composable
internal fun KodeMirrorSolutionCodeField(
    code: String,
    language: Int?,
    onEdit: (String) -> Unit,
    modifier: Modifier,
    label: String,
    readOnly: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val editorColors =
        remember(colors) {
            editorThemeFromColors(
                background = colors.surface,
                foreground = colors.onSurface,
                primary = colors.primary,
                surface = colors.surfaceVariant,
                outline = colors.outline,
                dark = colors.surface.luminance() < 0.5f,
            )
        }
    val theme =
        remember(colors, editorColors) {
            editorTheme.of(
                editorColors.copy(
                    activeLineBackground = colors.primary.copy(alpha = 0.05f),
                    activeLineGutterBackground = colors.primary.copy(alpha = 0.07f),
                )
            )
        }
    val strictBracketExtension =
        remember(editorColors) {
            strictBracketMatching(
                editorColors.matchingBracketBackground,
                editorColors.nonMatchingBracketBackground,
            )
        }
    val editorFont = FontFamily(Font(Res.font.jetbrains_mono_regular))
    val currentOnEdit = rememberUpdatedState(onEdit)
    val currentCode = rememberUpdatedState(code)
    val extensions =
        remember(language, readOnly, theme, editorFont, strictBracketExtension) {
            extensionListOf(
                strictBasicSetup,
                strictBracketExtension,
                indentUnit.of(4),
                keymapOf(*(editorIndentKeymap + editorNavigationKeymap).toTypedArray()),
                languageSupport(language),
                theme,
                editorContentStyle.of(
                    TextStyle(
                        fontFamily = editorFont,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                    )
                ),
                EditorState.readOnly.of(readOnly),
                editable.of(!readOnly),
            )
        }
    val session =
        remember(extensions) {
            EditorSession(
                EditorState.create(
                    EditorStateConfig(
                        doc = code.asDoc(),
                        extensions = extensions,
                    )
                )
            ) { transaction ->
                val editedCode = transaction.state.doc.toString()
                if (transaction.docChanged && editedCode != currentCode.value) {
                    currentOnEdit.value(editedCode)
                }
            }
        }

    LaunchedEffect(code, session) {
        if (session.state.doc.toString() != code) session.setDoc(code)
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            KodeMirror(
                session = session,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private val strictBasicSetup =
    extensionListOf(
        lineNumbers,
        highlightActiveLineGutter,
        highlightSpecialChars,
        tabRendering,
        history(),
        foldGutter(),
        drawSelection,
        dropCursor,
        allowMultipleSelections.of(true),
        indentOnInput,
        syntaxHighlighting(defaultHighlightStyle, fallback = true),
        closeBrackets(),
        autocompletion(),
        rectangularSelection,
        crosshairCursor,
        highlightActiveLine,
        highlightSelectionMatches(),
        keymapOf(
            defaultKeymap +
                searchKeymap +
                foldKeymap +
                completionKeymap +
                lintKeymap +
                closeBracketsKeymap
        ),
    )

private val bracketMatchingConfig = BracketMatchingConfig()
private val closingBrackets = mapOf('(' to ')', '[' to ']', '{' to '}')
private val openingBrackets = closingBrackets.entries.associate { (open, close) -> close to open }

private fun strictBracketMatching(
    matchedColor: Color,
    unmatchedColor: Color,
): Extension =
    ViewPlugin.define(
            create = { view ->
                StrictBracketMatchingPlugin(view.state, matchedColor, unmatchedColor)
            },
            configure = {
                copy(
                    decorations = { plugin -> plugin.decorations }
                )
            },
        )
        .asExtension()

private class StrictBracketMatchingPlugin(
    state: EditorState,
    matchedColor: Color,
    unmatchedColor: Color,
) : PluginValue {
    private val matchedDecoration =
        Decoration.mark(
            MarkDecorationSpec(
                style = SpanStyle(background = matchedColor),
                cssClass = "cm-matchingBracket",
            )
        )
    private val unmatchedDecoration =
        Decoration.mark(
            MarkDecorationSpec(
                style = SpanStyle(background = unmatchedColor),
                cssClass = "cm-nonmatchingBracket",
            )
        )

    var decorations: DecorationSet = bracketDecorations(state)
        private set

    override fun update(update: ViewUpdate) {
        if (update.docChanged || update.selectionSet) {
            decorations = bracketDecorations(update.state)
        }
    }

    private fun bracketDecorations(state: EditorState): DecorationSet {
        val decorations = mutableListOf<Range<Decoration>>()
        for (selection in state.selection.ranges) {
            if (!selection.empty) continue
            val head = selection.head.value
            val match =
                if (isBracketAt(state, head - 1)) {
                    strictMatchAt(state, head - 1, -1)
                } else {
                    null
                } ?: if (isBracketAt(state, head)) {
                    strictMatchAt(state, head, 1)
                } else {
                    null
                } ?: continue
            val decoration = if (match.matched) matchedDecoration else unmatchedDecoration
            decorations.add(decoration.range(match.start, match.start + 1))
            match.end?.let { decorations.add(decoration.range(it, it + 1)) }
        }
        return RangeSet.of(decorations, sort = true)
    }

    private fun strictMatchAt(state: EditorState, position: Int, direction: Int): StrictBracketMatch {
        val bracketPosition = DocPos(position)
        val candidate = matchBrackets(state, bracketPosition, direction, bracketMatchingConfig)
        if (
            candidate != null &&
                candidate.start.from == bracketPosition &&
                isSingleCharacterRange(candidate.start.from, candidate.start.to) &&
                (!candidate.matched ||
                    candidate.end?.let {
                        isSingleCharacterRange(it.from, it.to) && isBracketAt(state, it.from.value)
                    } == true)
        ) {
            return StrictBracketMatch(
                start = bracketPosition,
                end = candidate.end?.from,
                matched = candidate.matched,
            )
        }
        return scanBracketMatch(state, position)
    }

    private fun isSingleCharacterRange(from: DocPos, to: DocPos): Boolean = to == from + 1

    private fun scanBracketMatch(state: EditorState, position: Int): StrictBracketMatch {
        val bracket =
            state.sliceDoc(DocPos(position), DocPos(position + 1)).singleOrNull()
                ?: error("Expected a bracket at position $position")
        val forward = bracket in closingBrackets
        val expected =
            mutableListOf(
                if (forward) closingBrackets.getValue(bracket) else openingBrackets.getValue(bracket)
            )
        var scanPosition = position + if (forward) 1 else -1
        var scanned = 0

        while (
            scanPosition in 0 until state.doc.endPos.value &&
                scanned < bracketMatchingConfig.maxScanDistance
        ) {
            val character =
                state.sliceDoc(DocPos(scanPosition), DocPos(scanPosition + 1)).singleOrNull()
            if (forward) {
                val closing = character?.let { closingBrackets[it] }
                if (closing != null) {
                    expected.add(closing)
                } else if (character != null && character == expected.last()) {
                    expected.removeAt(expected.lastIndex)
                    if (expected.isEmpty()) {
                        return StrictBracketMatch(
                            DocPos(position),
                            DocPos(scanPosition),
                            matched = true,
                        )
                    }
                }
            } else {
                val opening = character?.let { openingBrackets[it] }
                if (opening != null) {
                    expected.add(opening)
                } else if (character != null && character == expected.last()) {
                    expected.removeAt(expected.lastIndex)
                    if (expected.isEmpty()) {
                        return StrictBracketMatch(
                            DocPos(position),
                            DocPos(scanPosition),
                            matched = true,
                        )
                    }
                }
            }
            scanPosition += if (forward) 1 else -1
            scanned++
        }
        return StrictBracketMatch(DocPos(position), end = null, matched = false)
    }

    private fun isBracketAt(state: EditorState, position: Int): Boolean {
        if (position < 0 || position >= state.doc.endPos.value) return false
        val character = state.sliceDoc(DocPos(position), DocPos(position + 1)).singleOrNull()
        return character != null && character in bracketMatchingConfig.brackets
    }
}

private data class StrictBracketMatch(
    val start: DocPos,
    val end: DocPos?,
    val matched: Boolean,
)

private val insertIndentAtCursor: (EditorSession) -> Boolean = { session ->
    val state = session.state
    if (state.readOnly) {
        false
    } else {
        val selection = state.selection.main
        val indent = " ".repeat(getIndentUnit(state))
        session.dispatch(
            TransactionSpec(
                changes =
                    ChangeSpec.Single(
                        selection.from,
                        selection.to,
                        InsertContent.StringContent(indent),
                    ),
                selection =
                    SelectionSpec.EditorSelectionSpec(
                        EditorSelection.create(
                            listOf(EditorSelection.cursor(selection.from + indent.length)),
                            mainIndex = 0,
                        )
                    ),
                scrollIntoView = true,
                userEvent = "input.type",
                annotations = listOf(Transaction.addToHistory.of(true)),
            )
        )
        true
    }
}

private val editorIndentKeymap =
    listOf(
        KeyBinding(key = "Tab", run = insertIndentAtCursor),
        KeyBinding(key = "Shift-Tab", run = indentLess),
    )

private val editorNavigationKeymap =
    listOf(
        KeyBinding(
            key = "Meta-ArrowLeft",
            run = cursorLineBoundaryBackward,
            shift = selectLineBoundaryBackward,
        ),
        KeyBinding(
            key = "Meta-ArrowRight",
            run = cursorLineBoundaryForward,
            shift = selectLineBoundaryForward,
        ),
        KeyBinding(key = "Meta-ArrowUp", run = cursorDocStart, shift = selectDocStart),
        KeyBinding(key = "Meta-ArrowDown", run = cursorDocEnd, shift = selectDocEnd),
        KeyBinding(key = "Ctrl-ArrowUp", run = cursorDocStart, shift = selectDocStart),
        KeyBinding(key = "Ctrl-ArrowDown", run = cursorDocEnd, shift = selectDocEnd),
    )

// StreamLanguage's incremental parser currently starts its cached parser state
// with the library default indent unit (2), even when indentUnit.of(4) is
// configured on the editor. C-like indentation stores that value in its initial
// context, which then causes a 2-space offset on subsequent lines. Keep the
// C# parser logic, but force its initial state to use the editor's 4-space unit.
private val csharpWithFourSpaceIndent =
    object : StreamParser<ClikeState> {
        override val name: String
            get() = csharp.name

        override fun startState(indentUnit: Int): ClikeState = csharp.startState(4)

        override fun token(stream: StringStream, state: ClikeState): String? =
            csharp.token(stream, state)

        override fun blankLine(state: ClikeState, indentUnit: Int) {
            csharp.blankLine(state, 4)
        }

        override fun copyState(state: ClikeState): ClikeState = csharp.copyState(state)

        override fun indent(
            state: ClikeState,
            textAfter: String,
            context: com.monkopedia.kodemirror.language.IndentContext,
        ): Int? = csharp.indent(state, textAfter, context)

        override val languageData: Map<String, Any>
            get() = csharp.languageData

        override val tokenTable: Map<String, Any>
            get() = csharp.tokenTable

        override val mergeTokens: Boolean
            get() = csharp.mergeTokens
    }

private fun languageSupport(language: Int?): Extension =
    when (language) {
        0 -> cpp().extension
        1 -> LanguageSupport(StreamLanguage.define(csharpWithFourSpaceIndent)).extension
        2 -> java().extension
        3 ->
            extensionListOf(
                // In Python, pressing Enter immediately after a suite colon starts
                // the suite body one indentation level deeper. Keep this service
                // local to Python so the other languages retain their own behavior.
                indentService.of { context, _ ->
                    val breakPosition = context.simulateBreak
                    if (breakPosition == null) {
                        null
                    } else {
                        val line = context.lineAt(breakPosition, -1)
                        val offset =
                            (breakPosition - line.from).coerceIn(0, line.text.length)
                        val textBeforeEnter = line.text.substring(0, offset).trimEnd()
                        val isPythonBlockHeader =
                            Regex(
                                """^(async\s+)?(if|elif|else|for|while|def|class|try|except|finally|with|match|case)\b.*:$"""
                            ).containsMatchIn(textBeforeEnter.trimStart())
                        if (isPythonBlockHeader) {
                            context.lineIndent(line.from) + context.unit
                        } else {
                            null
                        }
                    }
                },
                python().extension,
            )
        else -> cpp().extension
    }
