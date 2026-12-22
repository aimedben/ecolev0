package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.licensing.CalculatorEvaluator
import com.example.ui.theme.CyanFrame
import com.example.ui.theme.ErrorRedBgSoft
import com.example.ui.theme.ErrorRedDark
import com.example.ui.theme.ErrorRedMid
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryViolet
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextPrimaryNavy
import com.example.ui.theme.TextSecondarySlate

private enum class CalcKeyStyle {
    DIGIT,
    OPERATOR,
    SCIENTIFIC,
    CLEAR,
    EQUALS
}

@Composable
fun ActivationCalculator(
    expression: String,
    onExpressionChange: (String) -> Unit,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSubmitResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f
    val haptics = LocalHapticFeedback.current
    var justEvaluated by remember { mutableStateOf(false) }
    var evaluatedDisplay by remember { mutableStateOf<String?>(null) }
    var syntaxError by remember { mutableStateOf(false) }

    val expressionScroll = rememberScrollState()
    LaunchedEffect(expression) {
        expressionScroll.scrollTo(expressionScroll.maxValue)
    }

    val livePreview = remember(expression, justEvaluated) {
        if (expression.isBlank() || justEvaluated) return@remember null
        val hasOperator = expression.any { it in "+−-×*÷/^!()" }
        if (!hasOperator) return@remember null
        CalculatorEvaluator.evaluate(expression)?.let { CalculatorEvaluator.formatResult(it) }
    }

    val displayBg = if (isDarkTheme) {
        MaterialTheme.colorScheme.surface
    } else {
        Color(0xFFF6F5FC)
    }
    val displayBorder = when {
        errorMessage != null || syntaxError -> ErrorRedMid.copy(alpha = 0.65f)
        isDarkTheme -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        else -> SubtleBorder
    }
    val primaryText = if (isDarkTheme) MaterialTheme.colorScheme.onBackground else TextPrimaryNavy
    val secondaryText = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else TextSecondarySlate

    val appendToken: (String, Boolean) -> Unit = { token, isOperator ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        syntaxError = false
        if (errorMessage != null) onClearError()

        val next = if (justEvaluated) {
            justEvaluated = false
            val base = evaluatedDisplay.orEmpty()
            evaluatedDisplay = null
            if (isOperator && base.isNotEmpty()) {
                base + token
            } else {
                token
            }
        } else {
            expression + token
        }
        onExpressionChange(next)
    }

    val onClear: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        justEvaluated = false
        evaluatedDisplay = null
        syntaxError = false
        if (errorMessage != null) onClearError()
        onExpressionChange("")
    }

    val onBackspace: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        syntaxError = false
        if (errorMessage != null) onClearError()
        if (justEvaluated) {
            justEvaluated = false
            evaluatedDisplay = null
        }
        if (expression.isNotEmpty()) {
            onExpressionChange(expression.dropLast(1))
        }
    }

    val onEvaluateAndSubmit: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (expression.isNotBlank()) {
            val evaluated = CalculatorEvaluator.evaluate(expression)
            if (evaluated == null) {
                syntaxError = true
                evaluatedDisplay = null
                justEvaluated = false
            } else {
                syntaxError = false
                val formatted = CalculatorEvaluator.formatResult(evaluated)
                evaluatedDisplay = formatted
                justEvaluated = true
                onSubmitResult(formatted)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag("activation_calculator"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Calculator Screen / Display
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = displayBg,
                border = BorderStroke(1.2.dp, displayBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(expressionScroll),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = expression.ifEmpty { "0" },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = if (expression.length > 16) 20.sp else 26.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (expression.isEmpty()) secondaryText.copy(alpha = 0.55f) else primaryText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("calc_display_expression")
                        )
                    }

                    val secondaryLineText = when {
                        syntaxError -> "Erreur"
                        evaluatedDisplay != null -> "= $evaluatedDisplay"
                        livePreview != null -> "= $livePreview"
                        else -> ""
                    }
                    Text(
                        text = secondaryLineText.ifEmpty { " " },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            syntaxError -> ErrorRedDark
                            evaluatedDisplay != null -> if (isDarkTheme) CyanFrame else PrimaryViolet
                            else -> secondaryText.copy(alpha = 0.78f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_display_result")
                    )
                }
            }

            // Inline error message beneath calculator screen
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ErrorRedBgSoft,
                        border = BorderStroke(1.dp, ErrorRedMid.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = ErrorRedDark,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Row 1: Scientific controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("(", CalcKeyStyle.SCIENTIFIC, isDarkTheme, Modifier.weight(1f).testTag("calc_key_lparen")) {
                    appendToken("(", false)
                }
                CalcKey(")", CalcKeyStyle.SCIENTIFIC, isDarkTheme, Modifier.weight(1f).testTag("calc_key_rparen")) {
                    appendToken(")", true)
                }
                CalcKey("^", CalcKeyStyle.SCIENTIFIC, isDarkTheme, Modifier.weight(1f).testTag("calc_key_pow")) {
                    appendToken("^", true)
                }
                CalcKey("!", CalcKeyStyle.SCIENTIFIC, isDarkTheme, Modifier.weight(1f).testTag("calc_key_fact")) {
                    appendToken("!", true)
                }
            }

            // Row 2: Clear, Backspace, Square, Divide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("C", CalcKeyStyle.CLEAR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_clear")) {
                    onClear()
                }
                CalcKey("⌫", CalcKeyStyle.CLEAR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_backspace")) {
                    onBackspace()
                }
                CalcKey("x²", CalcKeyStyle.SCIENTIFIC, isDarkTheme, Modifier.weight(1f).testTag("calc_key_square")) {
                    appendToken("^2", true)
                }
                CalcKey("÷", CalcKeyStyle.OPERATOR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_div")) {
                    appendToken("÷", true)
                }
            }

            // Row 3: 7 8 9 ×
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("7", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_7")) { appendToken("7", false) }
                CalcKey("8", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_8")) { appendToken("8", false) }
                CalcKey("9", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_9")) { appendToken("9", false) }
                CalcKey("×", CalcKeyStyle.OPERATOR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_mul")) { appendToken("×", true) }
            }

            // Row 4: 4 5 6 −
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("4", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_4")) { appendToken("4", false) }
                CalcKey("5", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_5")) { appendToken("5", false) }
                CalcKey("6", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_6")) { appendToken("6", false) }
                CalcKey("−", CalcKeyStyle.OPERATOR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_sub")) { appendToken("−", true) }
            }

            // Row 5: 1 2 3 +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("1", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_1")) { appendToken("1", false) }
                CalcKey("2", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_2")) { appendToken("2", false) }
                CalcKey("3", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_3")) { appendToken("3", false) }
                CalcKey("+", CalcKeyStyle.OPERATOR, isDarkTheme, Modifier.weight(1f).testTag("calc_key_add")) { appendToken("+", true) }
            }

            // Row 6: 0, decimal point, Equals / Validate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalcKey("0", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_0")) { appendToken("0", false) }
                CalcKey(".", CalcKeyStyle.DIGIT, isDarkTheme, Modifier.weight(1f).testTag("calc_key_dot")) { appendToken(".", false) }
                CalcKey("=", CalcKeyStyle.EQUALS, isDarkTheme, Modifier.weight(2f).testTag("calc_key_eq")) {
                    onEvaluateAndSubmit()
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    style: CalcKeyStyle,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush: Brush? = if (style == CalcKeyStyle.EQUALS) {
        Brush.horizontalGradient(listOf(PrimaryViolet, PrimaryBlue))
    } else {
        null
    }
    val bgColor = when (style) {
        CalcKeyStyle.DIGIT -> if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f) else Color(0xFFF6F7FC)
        CalcKeyStyle.OPERATOR -> if (isDarkTheme) PrimaryViolet.copy(alpha = 0.28f) else SoftLavender
        CalcKeyStyle.SCIENTIFIC -> if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f) else Color(0xFFECEEF9)
        CalcKeyStyle.CLEAR -> if (isDarkTheme) ErrorRedMid.copy(alpha = 0.20f) else ErrorRedBgSoft
        CalcKeyStyle.EQUALS -> Color.Transparent
    }
    val textColor = when (style) {
        CalcKeyStyle.DIGIT -> if (isDarkTheme) MaterialTheme.colorScheme.onBackground else TextPrimaryNavy
        CalcKeyStyle.OPERATOR -> if (isDarkTheme) CyanFrame else PrimaryViolet
        CalcKeyStyle.SCIENTIFIC -> if (isDarkTheme) MaterialTheme.colorScheme.onSurface else PrimaryViolet.copy(alpha = 0.9f)
        CalcKeyStyle.CLEAR -> if (isDarkTheme) Color(0xFFFCA5A5) else ErrorRedDark
        CalcKeyStyle.EQUALS -> Color.White
    }
    val border = when (style) {
        CalcKeyStyle.EQUALS -> null
        CalcKeyStyle.CLEAR -> BorderStroke(1.dp, ErrorRedMid.copy(alpha = if (isDarkTheme) 0.28f else 0.18f))
        CalcKeyStyle.DIGIT -> BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color(0xFFE5E8F5))
        else -> null
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        shadowElevation = if (style == CalcKeyStyle.EQUALS) 4.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .then(
                if (bgBrush != null) Modifier.background(bgBrush, shape) else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = when (style) {
                    CalcKeyStyle.EQUALS -> MaterialTheme.typography.headlineSmall
                    CalcKeyStyle.SCIENTIFIC -> MaterialTheme.typography.titleMedium
                    else -> MaterialTheme.typography.titleLarge
                },
                fontWeight = if (style == CalcKeyStyle.DIGIT) FontWeight.SemiBold else FontWeight.Bold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}
