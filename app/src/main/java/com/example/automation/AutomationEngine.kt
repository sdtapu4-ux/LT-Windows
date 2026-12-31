package com.example.automation

/**
 * Pure-Kotlin condition evaluator for LT Smart Automation.
 * Directly covered by JVM unit tests. Never runs shell commands or bypasses Android permissions.
 */
object AutomationEngine {
    data class RuntimeContext(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val isConnected: Boolean,
        val currentHour24: Int,
        val userConfirmed: Boolean = false,
    )

    fun evaluateCondition(conditionType: String, conditionValue: String, ctx: RuntimeContext): Pair<Boolean, String> =
        when (conditionType.uppercase()) {
            "NONE" -> true to "No condition"
            "BATTERY_MIN" -> {
                val min = conditionValue.toIntOrNull() ?: 20
                val ok = ctx.batteryPercent >= min
                ok to if (ok) "Battery ${ctx.batteryPercent}% ≥ $min%" else "Skipped: battery ${ctx.batteryPercent}% < $min%"
            }
            "NETWORK_REQUIRED" -> {
                ctx.isConnected to if (ctx.isConnected) "Network connected" else "Skipped: offline"
            }
            "TIME_WINDOW" -> {
                val parts = conditionValue.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (parts.size == 2) {
                    val (start, end) = parts
                    val ok = if (start <= end) ctx.currentHour24 in start..end else ctx.currentHour24 >= start || ctx.currentHour24 <= end
                    ok to if (ok) "Hour ${ctx.currentHour24} in $start..$end" else "Skipped: outside hours $start..$end"
                } else true to "Invalid window ignored"
            }
            "REQUIRE_CONFIRM" -> {
                ctx.userConfirmed to if (ctx.userConfirmed) "User confirmed" else "Awaiting user approval"
            }
            else -> true to "Condition passed"
        }

    val ALLOWED_ACTIONS = listOf(
        "OPEN_MODULE" to "Open LT Module",
        "SHOW_NOTIFICATION" to "Show Notification",
        "SET_THEME" to "Switch LT Theme (DARK/LIGHT)",
        "START_TIMER" to "Open Pomodoro Timer",
        "DESKTOP_MESSAGE" to "Show Desktop Message",
        "CREATE_REMINDER" to "Add Calendar Reminder",
    )
}
