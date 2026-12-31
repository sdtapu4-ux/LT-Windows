package com.example.workflow

import com.example.database.WorkflowEntity
import org.json.JSONArray
import org.json.JSONObject

data class WorkflowNode(
    val id: String,
    val category: String, // TRIGGER, ACTION, LOGIC, DATA
    val label: String,
    val actionType: String,
    val value: String = "",
    val xDp: Float = 40f,
    val yDp: Float = 40f,
    val nextId: String? = null,
)

data class WorkflowValidationResult(val valid: Boolean, val error: String? = null)

data class WorkflowExecutionResult(
    val status: String, // SUCCESS, FAILED, CANCELLED
    val executedSteps: List<String>,
    val summary: String,
)

/**
 * Pure-Kotlin safe no-code workflow graph validator and bounded execution engine.
 * Detects cycles, enforces step limits, and never executes arbitrary code. Directly unit-tested!
 */
object WorkflowEngine {
    const val MAX_STEPS = 25

    fun parseNodes(json: String): List<WorkflowNode> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WorkflowNode(
                id = o.getString("id"),
                category = o.optString("category", "ACTION"),
                label = o.optString("label", "Step"),
                actionType = o.optString("actionType", "DESKTOP_MESSAGE"),
                value = o.optString("value", ""),
                xDp = o.optDouble("xDp", 40.0).toFloat(),
                yDp = o.optDouble("yDp", 40.0).toFloat(),
                nextId = o.optString("nextId", "").takeIf { it.isNotBlank() },
            )
        }
    }.getOrDefault(emptyList())

    fun encodeNodes(nodes: List<WorkflowNode>): String = JSONArray().apply {
        nodes.forEach { n ->
            put(
                JSONObject()
                    .put("id", n.id)
                    .put("category", n.category)
                    .put("label", n.label)
                    .put("actionType", n.actionType)
                    .put("value", n.value)
                    .put("xDp", n.xDp.toDouble())
                    .put("yDp", n.yDp.toDouble())
                    .put("nextId", n.nextId.orEmpty())
            )
        }
    }.toString()

    fun validateGraph(nodes: List<WorkflowNode>): WorkflowValidationResult {
        if (nodes.isEmpty()) return WorkflowValidationResult(false, "Workflow has no nodes.")
        val byId = nodes.associateBy { it.id }
        if (byId.size != nodes.size) return WorkflowValidationResult(false, "Duplicate node IDs detected.")
        for (n in nodes) {
            if (n.nextId != null && n.nextId !in byId) {
                return WorkflowValidationResult(false, "Node \"${n.label}\" points to missing node ${n.nextId}.")
            }
        }
        // Detect cycles using DFS
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun hasCycle(id: String): Boolean {
            if (id in visiting) return true
            if (id in visited) return false
            visiting.add(id)
            val next = byId[id]?.nextId
            if (next != null && hasCycle(next)) return true
            visiting.remove(id)
            visited.add(id)
            return false
        }
        for (n in nodes) {
            if (hasCycle(n.id)) return WorkflowValidationResult(false, "Invalid cycle detected involving \"${n.label}\".")
        }
        return WorkflowValidationResult(true)
    }

    fun execute(
        nodes: List<WorkflowNode>,
        onAction: (actionType: String, value: String) -> Unit,
        maxSteps: Int = MAX_STEPS,
    ): WorkflowExecutionResult {
        val check = validateGraph(nodes)
        if (!check.valid) return WorkflowExecutionResult("FAILED", emptyList(), check.error ?: "Invalid workflow")
        val byId = nodes.associateBy { it.id }
        var cur: WorkflowNode? = nodes.firstOrNull { it.category == "TRIGGER" } ?: nodes.first()
        val trace = mutableListOf<String>()
        var steps = 0

        while (cur != null && steps < maxSteps) {
            steps++
            when (cur.category) {
                "TRIGGER" -> trace.add("Trigger: ${cur.label}")
                "LOGIC" -> {
                    trace.add("Logic: ${cur.label}")
                    if (cur.actionType == "STOP") break
                }
                "DATA" -> trace.add("Data: ${cur.label}=${cur.value}")
                else -> {
                    onAction(cur.actionType, cur.value)
                    trace.add("Action: ${cur.label} (${cur.actionType})")
                }
            }
            cur = cur.nextId?.let { byId[it] }
        }
        val capped = steps >= maxSteps && cur != null
        return WorkflowExecutionResult(
            status = if (capped) "CANCELLED" else "SUCCESS",
            executedSteps = trace,
            summary = if (capped) "Stopped at safety limit ($maxSteps steps)" else "Completed ${trace.size} step(s)",
        )
    }

    /** 8 editable, disabled-by-default sample workflow templates. */
    fun defaultTemplates(): List<WorkflowEntity> = listOf(
        WorkflowEntity("tpl_morning_study", "Morning Study Routine", "Open Education Center, switch to Light mode, and start study message.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Manual Start", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Light Theme", "SET_THEME", "LIGHT", xDp = 30f, yDp = 100f, nextId = "n3"),
            WorkflowNode("n3", "ACTION", "Open Education", "OPEN_MODULE", "EDUCATION_CENTER", xDp = 30f, yDp = 176f, nextId = "n4"),
            WorkflowNode("n4", "ACTION", "Notify Start", "SHOW_NOTIFICATION", "Morning Study Routine active", xDp = 30f, yDp = 252f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_daily_reminder", "Daily Reminder", "Post a friendly daily productivity reminder.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Scheduled Start", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Remind", "SHOW_NOTIFICATION", "Review your LT Daily Planner!", xDp = 30f, yDp = 110f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_focus_session", "Focus Study Session", "Switch to dark focus mode and launch Pomodoro.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Start Focus", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Dark Mode", "SET_THEME", "DARK", xDp = 30f, yDp = 100f, nextId = "n3"),
            WorkflowNode("n3", "ACTION", "Launch Pomodoro", "START_TIMER", "25", xDp = 30f, yDp = 176f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_fav_apps", "Open Favorite LT Apps", "Open Browser and Daily Planner quickly.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Manual Start", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Open Planner", "OPEN_MODULE", "DAILY_PLANNER", xDp = 30f, yDp = 100f, nextId = "n3"),
            WorkflowNode("n3", "ACTION", "Open Browser", "OPEN_MODULE", "BROWSER", xDp = 30f, yDp = 176f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_evening_rev", "Evening Revision", "Notify and open Habit Tracker for evening check-in.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Evening Trigger", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Open Habits", "OPEN_MODULE", "HABIT_TRACKER", xDp = 30f, yDp = 100f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_quick_desktop", "Quick Desktop Setup", "Apply dark theme and open Personalization Studio.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Manual Start", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Open Studio", "OPEN_MODULE", "PERSONALIZATION_STUDIO", xDp = 30f, yDp = 100f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_weekly_plan", "Weekly Study Planner", "Open Calendar & show weekly review reminder.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Weekly Trigger", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Open Planner", "OPEN_MODULE", "DAILY_PLANNER", xDp = 30f, yDp = 100f, nextId = "n3"),
            WorkflowNode("n3", "ACTION", "Notify", "SHOW_NOTIFICATION", "Plan next week's exams & tasks!", xDp = 30f, yDp = 176f),
        )), enabled = false, isTemplate = true),
        WorkflowEntity("tpl_file_org", "File Organization Shortcut", "Launch File Explorer & Archive Manager together.", encodeNodes(listOf(
            WorkflowNode("n1", "TRIGGER", "Manual Start", "MANUAL", xDp = 30f, yDp = 24f, nextId = "n2"),
            WorkflowNode("n2", "ACTION", "Open Files", "OPEN_MODULE", "FILE_EXPLORER", xDp = 30f, yDp = 100f, nextId = "n3"),
            WorkflowNode("n3", "ACTION", "Open Archives", "OPEN_MODULE", "ARCHIVE_MANAGER", xDp = 30f, yDp = 176f),
        )), enabled = false, isTemplate = true),
    )
}
