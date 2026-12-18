package org.codebench.composewebapp.ui.competition

import com.monkopedia.kodemirror.autocomplete.autocompletion
import com.monkopedia.kodemirror.autocomplete.closeBrackets
import com.monkopedia.kodemirror.commands.defaultKeymap
import com.monkopedia.kodemirror.commands.newlineAndIndent
import com.monkopedia.kodemirror.language.LanguageSupport
import com.monkopedia.kodemirror.language.StreamLanguage
import com.monkopedia.kodemirror.language.defaultHighlightStyle
import com.monkopedia.kodemirror.language.foldGutter
import com.monkopedia.kodemirror.language.indentOnInput
import com.monkopedia.kodemirror.language.indentUnit
import com.monkopedia.kodemirror.language.matchBrackets
import com.monkopedia.kodemirror.language.syntaxHighlighting
import com.monkopedia.kodemirror.legacy.modes.csharp
import com.monkopedia.kodemirror.state.EditorState
import com.monkopedia.kodemirror.state.EditorStateConfig
import com.monkopedia.kodemirror.state.asDoc
import com.monkopedia.kodemirror.state.extensionListOf
import com.monkopedia.kodemirror.view.EditorSession
import com.monkopedia.kodemirror.view.drawSelection
import com.monkopedia.kodemirror.view.dropCursor
import com.monkopedia.kodemirror.view.editorContentStyle
import com.monkopedia.kodemirror.view.highlightActiveLine
import com.monkopedia.kodemirror.view.highlightActiveLineGutter
import com.monkopedia.kodemirror.view.highlightSpecialChars
import com.monkopedia.kodemirror.view.keymapOf
import com.monkopedia.kodemirror.view.lineNumbers
import com.monkopedia.kodemirror.view.tabRendering
import kotlin.test.Test

class IndentProbeTest {
    @Test
    fun probe() {
        val extensions =
            extensionListOf(
                lineNumbers,
                highlightActiveLineGutter,
                highlightSpecialChars,
                tabRendering,
                com.monkopedia.kodemirror.commands.history(),
                foldGutter(),
                drawSelection,
                dropCursor,
                com.monkopedia.kodemirror.state.allowMultipleSelections.of(true),
                indentOnInput,
                syntaxHighlighting(defaultHighlightStyle, fallback = true),
                closeBrackets(),
                autocompletion(),
                com.monkopedia.kodemirror.view.rectangularSelection,
                com.monkopedia.kodemirror.view.crosshairCursor,
                highlightActiveLine,
                com.monkopedia.kodemirror.search.highlightSelectionMatches(),
                keymapOf(com.monkopedia.kodemirror.commands.defaultKeymap),
                indentUnit.of(4),
                LanguageSupport(StreamLanguage.define(csharp)).extension,
            )
        val text = "Console.WriteLine(\"Hello\");"
        val state =
            EditorState.create(
                EditorStateConfig(
                    doc = text.asDoc(),
                    selection =
                        com.monkopedia.kodemirror.state.SelectionSpec.EditorSelectionSpec(
                            com.monkopedia.kodemirror.state.EditorSelection.create(
                                listOf(
                                    com.monkopedia.kodemirror.state.EditorSelection.cursor(
                                        com.monkopedia.kodemirror.state.DocPos(text.length)
                                    )
                                ),
                                mainIndex = 0,
                            )
                        ),
                    extensions = extensions,
                )
            )
        val session = EditorSession(state) {}
        println("unit=${com.monkopedia.kodemirror.language.getIndentUnit(session.state)}")
        newlineAndIndent(session)
        println("after=${session.state.doc.toString().replace("\n", "\\n")}")
    }
}
