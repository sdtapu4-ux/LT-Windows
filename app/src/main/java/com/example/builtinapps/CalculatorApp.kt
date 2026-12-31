package com.example.builtinapps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CalculatorApp() {
    var display by remember { mutableStateOf("0") }
    var operand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }
    var expressionLine by remember { mutableStateOf("") }

    fun formatNum(value: Double): String {
        return if (value.isNaN() || value.isInfinite()) "Error"
        else if (value == value.toLong().toDouble()) value.toLong().toString()
        else "%.8f".format(value).trimEnd('0').trimEnd('.')
    }

    fun calculate(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "−" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                operand = null
                pendingOp = null
                resetOnNextDigit = false
                expressionLine = ""
            }
            "⌫" -> {
                display = if (display.length <= 1 || display == "Error") "0" else display.dropLast(1)
            }
            "±" -> {
                val n = display.toDoubleOrNull() ?: return
                display = formatNum(-n)
            }
            "%" -> {
                val n = display.toDoubleOrNull() ?: return
                display = formatNum(n / 100.0)
            }
            "+", "−", "×", "÷" -> {
                val current = display.toDoubleOrNull() ?: 0.0
                if (operand != null && pendingOp != null && !resetOnNextDigit) {
                    val res = calculate(operand!!, current, pendingOp!!)
                    operand = res
                    display = formatNum(res)
                } else {
                    operand = current
                }
                pendingOp = key
                expressionLine = "${formatNum(operand!!)} $key"
                resetOnNextDigit = true
            }
            "=" -> {
                val current = display.toDoubleOrNull() ?: return
                val a = operand
                val op = pendingOp
                if (a != null && op != null) {
                    val res = calculate(a, current, op)
                    expressionLine = "${formatNum(a)} $op ${formatNum(current)} ="
                    display = formatNum(res)
                    operand = null
                    pendingOp = null
                    resetOnNextDigit = true
                }
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."
                    resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display == "Error") {
                    display = key
                    resetOnNextDigit = false
                } else if (display.length < 14) {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("±", "0", ".", "="),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("calculator_app"),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = expressionLine.ifBlank { " " },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = display,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("calculator_display"),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { key ->
                        val isEquals = key == "="
                        val isOp = key in listOf("+", "−", "×", "÷", "C", "⌫", "%")
                        Button(
                            onClick = { onKey(key) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isEquals -> MaterialTheme.colorScheme.primary
                                    isOp -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                },
                                contentColor = when {
                                    isEquals -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .testTag("calc_btn_$key"),
                        ) {
                            Text(
                                text = key,
                                fontSize = 18.sp,
                                fontWeight = if (isEquals || isOp) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
