package com.example

import com.example.archivemanager.ArchiveSecurity
import com.example.automation.AutomationEngine
import com.example.education.EducationLogic
import com.example.filecomparator.DiffKind
import com.example.filecomparator.FileComparatorEngine
import com.example.gifstudio.GifEncoder
import com.example.workflow.WorkflowEngine
import com.example.workflow.WorkflowNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UltimateV4UnitTest {

    @Test
    fun fileComparator_identicalStreams_matchSha256() {
        val data = "LT Windows 11 Launcher 4.0".toByteArray(Charsets.UTF_8)
        val res = FileComparatorEngine.compareStreams(ByteArrayInputStream(data), ByteArrayInputStream(data))
        assertTrue(res.identical)
        assertEquals(res.leftSha256, res.rightSha256)
        assertEquals(-1L, res.firstDiffOffset)
        assertEquals(data.size.toLong(), res.leftBytes)
    }

    @Test
    fun fileComparator_differentStreams_reportsExactOffset() {
        val a = "hello world".toByteArray(Charsets.UTF_8)
        val b = "hello World".toByteArray(Charsets.UTF_8)
        val res = FileComparatorEngine.compareStreams(ByteArrayInputStream(a), ByteArrayInputStream(b))
        assertFalse(res.identical)
        assertEquals(6L, res.firstDiffOffset)
    }

    @Test
    fun fileComparator_textDiff_detectsModifiedAndAdded() {
        val diff = FileComparatorEngine.diffTextLines("line1\nold\n", "line1\nnew\nextra")
        assertEquals(DiffKind.SAME, diff[0].kind)
        assertEquals(DiffKind.MODIFIED, diff[1].kind)
        assertEquals(DiffKind.MODIFIED, diff[2].kind) // "" vs "extra"
    }

    @Test
    fun archiveSecurity_blocksZipSlipAndAbsolutePaths() {
        val root = File(System.getProperty("java.io.tmpdir"), "lt_zip_test_root").apply { mkdirs() }
        assertNull(ArchiveSecurity.resolveSafeEntry(root, "../evil.txt"))
        assertNull(ArchiveSecurity.resolveSafeEntry(root, "sub/../../evil.txt"))
        assertNull(ArchiveSecurity.resolveSafeEntry(root, "/etc/passwd"))
        assertNull(ArchiveSecurity.resolveSafeEntry(root, "C:\\Windows\\system32\\cmd.exe"))
        assertNotNull(ArchiveSecurity.resolveSafeEntry(root, "docs/notes.txt"))
        assertTrue(ArchiveSecurity.isSuspiciousExtension("payload.apk"))
        assertTrue(ArchiveSecurity.isSuspiciousExtension("script.sh"))
        assertFalse(ArchiveSecurity.isSuspiciousExtension("photo.jpg"))
        assertTrue(ArchiveSecurity.isFormatSupported("backup.ZIP"))
        assertTrue(ArchiveSecurity.isFormatSupported("log.gz"))
        assertFalse(ArchiveSecurity.isFormatSupported("archive.7z"))
    }

    @Test
    fun workflowEngine_validatesCyclesAndExecutesInOrder() {
        val cyclic = listOf(
            WorkflowNode("a", "TRIGGER", "Start", "MANUAL", nextId = "b"),
            WorkflowNode("b", "ACTION", "Step", "DESKTOP_MESSAGE", "hi", nextId = "a"),
        )
        assertFalse(WorkflowEngine.validateGraph(cyclic).valid)

        val valid = listOf(
            WorkflowNode("t", "TRIGGER", "Start", "MANUAL", nextId = "a1"),
            WorkflowNode("a1", "ACTION", "Theme", "SET_THEME", "LIGHT", nextId = "a2"),
            WorkflowNode("a2", "ACTION", "Stop", "STOP"),
        )
        val ran = mutableListOf<String>()
        val result = WorkflowEngine.execute(valid, { type, value -> ran.add("$type:$value") })
        assertEquals("SUCCESS", result.status)
        assertEquals(listOf("SET_THEME:LIGHT", "STOP:"), ran)
        assertEquals(8, WorkflowEngine.defaultTemplates().size)
        assertTrue(WorkflowEngine.defaultTemplates().all { !it.enabled && it.isTemplate })
    }

    @Test
    fun educationLogic_sm2SchedulingProgressesProperly() {
        val first = EducationLogic.scheduleSm2(2.5f, 0, 0, 4, nowMillis = 0L)
        assertEquals(1, first.intervalDays)
        assertEquals(1, first.repetitions)

        val second = EducationLogic.scheduleSm2(first.easeFactor, first.intervalDays, first.repetitions, 4, nowMillis = 0L)
        assertEquals(6, second.intervalDays)
        assertEquals(2, second.repetitions)

        val lapsed = EducationLogic.scheduleSm2(second.easeFactor, second.intervalDays, second.repetitions, 1, nowMillis = 0L)
        assertEquals(1, lapsed.intervalDays)
        assertEquals(0, lapsed.repetitions)
    }

    @Test
    fun automationEngine_evaluatesConditionsSafely() {
        val lowBat = AutomationEngine.RuntimeContext(batteryPercent = 15, isCharging = false, isConnected = false, currentHour24 = 10, userConfirmed = false)
        assertFalse(AutomationEngine.evaluateCondition("BATTERY_MIN", "30", lowBat).first)
        assertFalse(AutomationEngine.evaluateCondition("NETWORK_REQUIRED", "", lowBat).first)
        assertFalse(AutomationEngine.evaluateCondition("REQUIRE_CONFIRM", "", lowBat).first)
        assertTrue(AutomationEngine.evaluateCondition("TIME_WINDOW", "8-18", lowBat).first)
        assertTrue(AutomationEngine.evaluateCondition("REQUIRE_CONFIRM", "", lowBat.copy(userConfirmed = true)).first)
    }

    @Test
    fun gifEncoder_producesValidGif89aHeaderAndTrailer() {
        val baos = ByteArrayOutputStream()
        val enc = GifEncoder(baos, 4, 4, loopCount = 0)
        enc.addFrame(IntArray(16) { 0xFFFF0000.toInt() }, 100)
        enc.addFrame(IntArray(16) { 0xFF0000FF.toInt() }, 100)
        enc.finish()
        val bytes = baos.toByteArray()
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertEquals(0x3B.toByte(), bytes.last())
    }
}
