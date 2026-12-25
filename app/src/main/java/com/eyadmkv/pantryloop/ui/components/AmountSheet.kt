package com.eyadmkv.pantryloop.ui.components

import com.eyadmkv.pantryloop.ui.theme.Radius
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * What the sheet says about the number in the field right now: whether the
 * confirm word is live, whether the rule was broken, and the line under the
 * field. Each sheet supplies its own rule; the sheet supplies the shape.
 */
data class AmountSheetState(
    val valid: Boolean,
    val error: Boolean,
    val helper: String,
)

/**
 * The one amount sheet in the app. Consume and adjust are the same object with a
 * different title, a different confirm word and a different rule, so they cannot
 * drift apart: one bottom sheet, grabber, bar, label, field with its unit, rule,
 * helper. It sizes to its content and swipes down to dismiss.
 */
@Composable
fun AmountSheet(
    title: String,
    confirmLabel: String,
    fieldLabel: String,
    unit: String,
    rule: @Composable (Double?) -> AmountSheetState,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
    initialText: String = "",
) {
    val colors = LocalPantryColors.current
    var text by remember { mutableStateOf(initialText) }
    val amount = text.replace(',', '.').toDoubleOrNull()
    // An empty field is not an error, it is just empty. Nothing is said about a
    // number until there is one, so opening a sheet never greets someone with a
    // complaint about something they have not done yet.
    val state = if (text.isBlank()) AmountSheetState(valid = false, error = false, helper = "") else rule(amount)

    var drag by remember { mutableStateOf(0f) }
    val offsetY by animateFloatAsState(targetValue = drag, label = "sheet-drag")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag > 90f) onDismiss()
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                ) { _, delta ->
                    if (delta > 0f || drag > 0f) drag = (drag + delta).coerceAtLeast(0f)
                }
            }
            .clip(RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet))
            .background(colors.card)
            .navigationBarsPadding()
            .padding(bottom = Spacing.lg),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm, bottom = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.separator),
            )
        }
        SheetTextBar(
            title = title,
            cancelLabel = androidx.compose.ui.res.stringResource(com.eyadmkv.pantryloop.R.string.action_cancel),
            confirmLabel = confirmLabel,
            confirmEnabled = state.valid,
            onCancel = onDismiss,
            onConfirm = { amount?.let(onConfirm) },
        )
        Column(modifier = Modifier.padding(horizontal = Spacing.xl)) {
            Text(
                text = fieldLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFeatureSettings = "tnum",
                    ),
                    cursorBrush = SolidColor(iosTint()),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .padding(vertical = Spacing.sm),
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(if (state.error) MaterialTheme.colorScheme.error else colors.separator),
            )
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = state.helper,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
