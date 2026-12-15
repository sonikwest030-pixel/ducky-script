package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.data.store.CuratedStoreCatalog
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.ExecutionLogEntry
import com.example.domain.model.IssueSeverity
import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.editor.CodeValidator
import com.example.editor.EditorInputProcessor
import com.example.editor.SyntaxHighlighter
import com.example.execution.IsolatedJsRunner
import com.example.execution.IsolatedPythonRunner
import com.example.execution.SandboxBridge
import com.example.execution.SandboxExecutionException
import com.example.execution.ScriptExecutionEngine
import com.example.ui.theme.SyntaxColors
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioEngineTests {

    @Test
    fun `ducky validation detects unknown commands and valid scripts`() {
        val valid = CodeValidator.validate(
            "REM Safe test\nDELAY 500\nSTRING Hello\nENTER",
            ScriptLanguage.DUCKY_SCRIPT
        )
        assertTrue(valid.isValid)

        val invalid = CodeValidator.validate(
            "DELAY abc\nUNKNOWN_CMD 123",
            ScriptLanguage.DUCKY_SCRIPT
        )
        assertFalse(invalid.isValid)
        assertEquals(2, invalid.issues.size)
    }

    @Test
    fun `security scanner blocks dangerous payloads`() {
        val dangerous = CodeValidator.validate(
            "STRING rm -rf /\nENTER",
            ScriptLanguage.DUCKY_SCRIPT,
            strictSecurityScanner = true
        )
        assertFalse(dangerous.isValid)
        assertTrue(dangerous.hasSecurityBlock)
        assertTrue(dangerous.issues.any { it.severity == IssueSeverity.SECURITY_BLOCK })
    }

    @Test
    fun `json validation checks syntax accurately`() {
        val ok = CodeValidator.validate("""{"name":"test","delayMs":300}""", ScriptLanguage.JSON)
        assertTrue(ok.isValid)

        val bad = CodeValidator.validate("""{"name":"test",}""", ScriptLanguage.JSON)
        assertFalse(bad.isValid)
    }

    @Test
    fun `syntax highlighter preserves exact text length and applies distinct colors`() {
        val pyCode = "# comment\ndef test():\n    x = 42\n    print(\"hello\")"
        val annotated = SyntaxHighlighter.highlight(pyCode, ScriptLanguage.PYTHON)
        assertEquals(pyCode.length, annotated.text.length)
        assertTrue(annotated.spanStyles.any { it.item.color == SyntaxColors.CommentGray })
        assertTrue(annotated.spanStyles.any { it.item.color == SyntaxColors.KeywordPurple })
        assertTrue(annotated.spanStyles.any { it.item.color == SyntaxColors.NumberOrange })
        assertTrue(annotated.spanStyles.any { it.item.color == SyntaxColors.StringGreen })
        assertTrue(annotated.spanStyles.any { it.item.color == SyntaxColors.CommandBlue })
    }

    @Test
    fun `editor input processor auto indents and closes brackets`() {
        val prev = TextFieldValue("def hello():", TextRange(12))
        val incoming = TextFieldValue("def hello():\n", TextRange(13))
        val processed = EditorInputProcessor.processChange(
            previous = prev,
            incoming = incoming,
            autoIndent = true,
            autoCloseBrackets = true,
            tabSize = 4
        )
        assertEquals("def hello():\n    ", processed.text)

        val prevParen = TextFieldValue("print", TextRange(5))
        val openParen = TextFieldValue("print(", TextRange(6))
        val closed = EditorInputProcessor.processChange(
            previous = prevParen,
            incoming = openParen,
            autoIndent = true,
            autoCloseBrackets = true,
            tabSize = 4
        )
        assertEquals("print()", closed.text)
        assertEquals(6, closed.selection.start)
    }

    @Test
    fun `isolated python runner executes loops functions and ducky bridge`() = runTest {
        val prints = mutableListOf<String>()
        val duckyCmds = mutableListOf<String>()
        val bridge = object : SandboxBridge {
            override suspend fun onPrint(text: String) { prints.add(text) }
            override suspend fun onDelay(ms: Long) {}
            override suspend fun onDuckyCommand(commandLine: String) { duckyCmds.add(commandLine) }
            override suspend fun checkPauseAndCancel() {}
        }

        val py = """
            import ducky
            def greet(n):
                return n * 2
            for i in range(1, 3):
                print(f"val={greet(i)}")
            ducky.string("OK")
            ducky.enter()
        """.trimIndent()

        IsolatedPythonRunner(bridge).run(py)
        assertEquals(listOf("val=2", "val=4"), prints)
        assertEquals(listOf("STRING OK", "ENTER"), duckyCmds)
    }

    @Test(expected = SandboxExecutionException::class)
    fun `isolated python runner blocks os module`() = runTest {
        val bridge = object : SandboxBridge {
            override suspend fun onPrint(text: String) {}
            override suspend fun onDelay(ms: Long) {}
            override suspend fun onDuckyCommand(commandLine: String) {}
            override suspend fun checkPauseAndCancel() {}
        }
        IsolatedPythonRunner(bridge).run("import os")
    }

    @Test
    fun `isolated js runner executes logs and ducky commands`() = runTest {
        val prints = mutableListOf<String>()
        val cmds = mutableListOf<String>()
        val bridge = object : SandboxBridge {
            override suspend fun onPrint(text: String) { prints.add(text) }
            override suspend fun onDelay(ms: Long) {}
            override suspend fun onDuckyCommand(commandLine: String) { cmds.add(commandLine) }
            override suspend fun checkPauseAndCancel() {}
        }
        IsolatedJsRunner(bridge).run("const a = \"Hi\";\nconsole.log(a + \"!\");\nducky.string(\"JS\");")
        assertEquals(listOf("Hi!"), prints)
        assertEquals(listOf("STRING JS"), cmds)
    }

    @Test
    fun `execution engine builds pre-run plan with accurate steps and warnings`() {
        val engine = ScriptExecutionEngine()
        val plan = engine.buildPlan(
            scriptName = "demo.ducky",
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = "REM demo\nDELAY 400\nSTRING Test\nENTER",
            connectedDevice = ConnectedDeviceInfo(),
            strictSecurity = true
        )
        assertEquals(3, plan.steps.size)
        assertTrue(plan.blockedReasons.isEmpty())
        assertTrue(plan.warnings.isNotEmpty()) // Notifies user no hardware device connected
    }

    @Test
    fun `hid keymap parses single and multi-modifier shortcuts accurately`() {
        val (guiMod, rKey) = com.example.device.HidKeymap.parseDuckyShortcut("GUI", "r")
        assertEquals(com.example.device.HidKeymap.MOD_LGUI, guiMod)
        assertEquals(0x15.toByte(), rKey)

        val (ctrlShiftMod, escKey) = com.example.device.HidKeymap.parseDuckyShortcut("CTRL", "SHIFT ESC")
        val expectedCtrlShift = (com.example.device.HidKeymap.MOD_LCTRL.toInt() or com.example.device.HidKeymap.MOD_LSHIFT.toInt()).toByte()
        assertEquals(expectedCtrlShift, ctrlShiftMod)
        assertEquals(0x29.toByte(), escKey)

        val (ctrlAltMod, tKey) = com.example.device.HidKeymap.parseDuckyShortcut("CTRL", "ALT t")
        val expectedCtrlAlt = (com.example.device.HidKeymap.MOD_LCTRL.toInt() or com.example.device.HidKeymap.MOD_LALT.toInt()).toByte()
        assertEquals(expectedCtrlAlt, ctrlAltMod)
        assertEquals(0x17.toByte(), tKey)

        val (altMod, f4Key) = com.example.device.HidKeymap.parseDuckyShortcut("ALT", "F4")
        assertEquals(com.example.device.HidKeymap.MOD_LALT, altMod)
        assertEquals(0x3D.toByte(), f4Key)
    }

    @Test
    fun `hid keymap builds valid composite mouse and consumer remote reports`() {
        val mouse = com.example.device.HidKeymap.buildMouseReport(
            buttons = com.example.device.HidKeymap.MOUSE_LEFT,
            dx = 25,
            dy = -14,
            wheel = 3
        )
        assertEquals(4, mouse.size)
        assertEquals(com.example.device.HidKeymap.MOUSE_LEFT, mouse[0])
        assertEquals(25.toByte(), mouse[1])
        assertEquals((-14).toByte(), mouse[2])
        assertEquals(3.toByte(), mouse[3])

        val volUp = com.example.device.HidKeymap.buildConsumerReport(
            com.example.device.HidKeymap.CONSUMER_VOLUME_UP
        )
        assertEquals(2, volUp.size)
        assertEquals(0xE9.toByte(), volUp[0])
        assertEquals(0x00.toByte(), volUp[1])

        val home = com.example.device.HidKeymap.buildConsumerReport(
            com.example.device.HidKeymap.CONSUMER_HOME
        )
        assertEquals(0x23.toByte(), home[0])
        assertEquals(0x02.toByte(), home[1])
    }

    @Test
    fun `curated store catalog contains over 120 valid safe diverse scripts`() = runTest {
        val scripts = CuratedStoreCatalog.scripts
        assertTrue("Expected at least 120 scripts, got ${scripts.size}", scripts.size >= 120)
        assertEquals(scripts.size, scripts.map { it.id }.distinct().size)
        assertTrue(scripts.any { it.category == StoreCategory.FUNNY })
        assertTrue(scripts.any { it.category == StoreCategory.SCARY })
        assertTrue(scripts.any { it.category == StoreCategory.PRANK })
        assertTrue(scripts.any { it.category == StoreCategory.CHAOS })
        assertTrue(scripts.any { it.category == StoreCategory.UTILITY })

        val noopBridge = object : SandboxBridge {
            override suspend fun onPrint(text: String) {}
            override suspend fun onDelay(ms: Long) {}
            override suspend fun onDuckyCommand(commandLine: String) {}
            override suspend fun checkPauseAndCancel() {}
        }

        scripts.forEach { script ->
            val validation = CodeValidator.validate(script.code, script.language, strictSecurityScanner = true)
            assertTrue(
                "Script '${script.title}' (${script.id}) failed validation: ${validation.issues}",
                validation.isValid && !validation.hasSecurityBlock
            )
            when (script.language) {
                ScriptLanguage.PYTHON -> IsolatedPythonRunner(noopBridge).run(script.code)
                ScriptLanguage.JAVASCRIPT -> IsolatedJsRunner(noopBridge).run(script.code)
                else -> Unit
            }
        }
    }

    @Test
    fun `hid keymap builds absolute pointer reports with clamping and descriptor id 4`() {
        val desc = com.example.device.HidKeymap.COMPOSITE_REPORT_DESCRIPTOR
        val hasReportId4 = (0 until desc.size - 1).any { idx ->
            desc[idx] == 0x85.toByte() && desc[idx + 1] == 0x04.toByte()
        }
        assertTrue("Composite descriptor must declare Report ID 4", hasReportId4)

        val mid = com.example.device.HidKeymap.buildAbsolutePointerReport(
            buttons = com.example.device.HidKeymap.MOUSE_LEFT,
            normX = 0.5f,
            normY = 0.25f
        )
        assertEquals(5, mid.size)
        assertEquals(com.example.device.HidKeymap.MOUSE_LEFT, mid[0])
        val xMid = (mid[1].toInt() and 0xFF) or ((mid[2].toInt() and 0xFF) shl 8)
        val yMid = (mid[3].toInt() and 0xFF) or ((mid[4].toInt() and 0xFF) shl 8)
        assertEquals(16383, xMid)
        assertEquals(8191, yMid)

        val clamped = com.example.device.HidKeymap.buildAbsolutePointerReport(
            buttons = com.example.device.HidKeymap.MOUSE_NONE,
            normX = -0.25f,
            normY = 1.75f
        )
        val xMin = (clamped[1].toInt() and 0xFF) or ((clamped[2].toInt() and 0xFF) shl 8)
        val yMax = (clamped[3].toInt() and 0xFF) or ((clamped[4].toInt() and 0xFF) shl 8)
        assertEquals(0, xMin)
        assertEquals(32767, yMax)
    }

    @Test
    fun `pc screen receiver decodes sequential dscr frames after noise and builds clean agent script`() {
        val frame1 = ByteArray(32) { idx -> (idx + 10).toByte() }
        val frame2 = ByteArray(48) { idx -> (idx * 3).toByte() }
        val noise = byteArrayOf(0x01, 0x02, 'D'.code.toByte(), 0x7F, 0x55)

        val streamBytes = noise +
            com.example.device.PcScreenReceiver.encodeDscrFrame(frame1) +
            com.example.device.PcScreenReceiver.encodeDscrFrame(frame2)

        val decoded = mutableListOf<ByteArray>()
        com.example.device.PcScreenReceiver.readDscrFrames(java.io.ByteArrayInputStream(streamBytes)) {
            decoded.add(it)
        }
        assertEquals(2, decoded.size)
        assertTrue(frame1.contentEquals(decoded[0]))
        assertTrue(frame2.contentEquals(decoded[1]))

        val agentScript = com.example.device.PcScreenReceiver.buildWindowsScreenAgentScript("192.168.1.42", 8728)
        assertTrue(agentScript.contains("192.168.1.42"))
        assertTrue(agentScript.contains("8728"))
        assertTrue(agentScript.contains("CopyFromScreen"))
        assertTrue(agentScript.contains("ComPort"))

        val oneLiner = com.example.device.PcScreenReceiver.buildHidLaunchOneLiner("192.168.1.42", 8728)
        assertTrue(oneLiner.contains("http://192.168.1.42:8728/agent.ps1"))
        assertTrue(oneLiner.length < 259)
        assertFalse(oneLiner.contains("-enc", ignoreCase = true))
        assertFalse(oneLiner.contains("iex(", ignoreCase = true))
    }

    @Test
    fun `code validator blocks wifi attack and spam commands strictly`() {
        val deauth = CodeValidator.validate(
            "STRING aireplay-ng --deauth 10 wlan0\nENTER",
            ScriptLanguage.DUCKY_SCRIPT,
            strictSecurityScanner = true
        )
        assertFalse(deauth.isValid)
        assertTrue(deauth.hasSecurityBlock)

        val spam = CodeValidator.validate(
            "REM mdk4 beacon flood wifi spam",
            ScriptLanguage.DUCKY_SCRIPT,
            strictSecurityScanner = true
        )
        assertFalse(spam.isValid)
        assertTrue(spam.hasSecurityBlock)
    }

    @Test
    fun `hid keymap maps russian jcuken scan codes and transliterates accurately`() {
        val lowerPe = com.example.device.HidKeymap.charToHidPairRussianLayout('п')
        val expectedG = com.example.device.HidKeymap.charToHidPair('g')
        assertEquals(expectedG, lowerPe)

        val upperA = com.example.device.HidKeymap.charToHidPairRussianLayout('А')
        val expectedShiftF = com.example.device.HidKeymap.charToHidPair('F')
        assertEquals(expectedShiftF, upperA)

        assertEquals("Privet mir", com.example.device.HidKeymap.transliterateToAscii("Привет мир"))
    }

    @Test
    fun `web portal sanitizes file names and provides safe html`() {
        val clean = com.example.device.LocalWebPortalServer.sanitizeFileName("../../evil\\script?.ducky")
        assertFalse(clean.contains(".."))
        assertFalse(clean.contains("/"))
        assertFalse(clean.contains("\\"))
        assertTrue(clean.endsWith(".ducky"))

        val html = com.example.device.PortalWebPageHtml.buildHtml()
        assertTrue(html.contains("Файлы"))
        assertTrue(html.contains("Экран и управление"))
        assertTrue(html.contains("Живой текст"))
        assertTrue(html.contains("Запросить доступ управления"))
    }

    @Test
    fun `ai chat history sanitizer enforces strict user model alternation`() {
        val messy = listOf(
            false to "orphan leading model reply",
            true to "   ",
            true to "failed user prompt 1",
            true to "successful user prompt 1",
            false to "model reply 1",
            true to "failed trailing user prompt 2"
        )
        val clean = com.example.ai.AiAssistantService.sanitizeChatHistory(messy)
        assertEquals(
            listOf(
                true to "successful user prompt 1",
                false to "model reply 1"
            ),
            clean
        )

        val onlyFailed = listOf(true to "only user without model")
        assertTrue(com.example.ai.AiAssistantService.sanitizeChatHistory(onlyFailed).isEmpty())
    }

    @Test
    fun `ai code extractor selects full substantive script block and runs security validation`() {
        val markdown = """
            Используй команду:
            ```
            DELAY 100
            ```
            Вот полный рабочий скрипт:
            ```ducky
            REM Полный сценарий
            DELAY 400
            STRING Hello Studio
            ENTER
            ```
        """.trimIndent()

        val extracted = com.example.ai.AiAssistantService.extractAndValidateCode(markdown, strictSecurity = true)
        assertTrue(extracted != null)
        assertEquals(ScriptLanguage.DUCKY_SCRIPT, extracted!!.language)
        assertTrue(extracted.code.contains("STRING Hello Studio"))
        assertTrue(extracted.validation.isValid)

        val blockedMarkdown = """
            ```ducky
            STRING aireplay-ng --deauth 5 wlan0
            ENTER
            ```
        """.trimIndent()
        val blocked = com.example.ai.AiAssistantService.extractAndValidateCode(blockedMarkdown, strictSecurity = true)
        assertFalse(blocked!!.validation.isValid)
        assertTrue(blocked.validation.hasSecurityBlock)
    }
}
