package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_join_link
import org.codebench.composewebapp.ui.preview.HomeButtonLabel
import org.codebench.composewebapp.ui.preview.MockupTheme
import org.codebench.composewebapp.ui.preview.ScreenColors

@Composable
internal fun JoinCompetitionControls(
    compact: Boolean,
    code: String,
    error: String?,
    onCodeChange: (String) -> Unit,
    onJoin: () -> Unit,
    busy: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = code,
                onValueChange = onCodeChange,
                enabled = !busy,
                isError = error != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { if (!busy) onJoin() }),
                modifier =
                    (if (compact) Modifier.fillMaxWidth() else Modifier.width(300.dp)).heightIn(
                        min = 56.dp
                    ),
                placeholder = { Text("Код соревнования") },
                singleLine = true,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = ScreenColors.purple,
                        unfocusedBorderColor = ScreenColors.border,
                    ),
                shape = RoundedCornerShape(6.dp),
            )
            Button(
                onClick = onJoin,
                enabled = !busy,
                modifier =
                    (if (compact) Modifier.fillMaxWidth() else Modifier).heightIn(min = 56.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                HomeButtonLabel("Присоединиться к соревнованию", Res.drawable.mockup_join_link)
            }
        }
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Preview(name = "Присоединение по коду", widthDp = 680, heightDp = 160, showBackground = true)
@Composable
private fun JoinCompetitionCardPreview() {
    var code by remember { mutableStateOf("") }
    MockupTheme {
        JoinCompetitionControls(false, code, null, { code = it }, {})
    }
}
