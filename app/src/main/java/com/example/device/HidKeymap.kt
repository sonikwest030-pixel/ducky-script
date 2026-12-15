package com.example.device

/**
 * Maps DuckyScript keys, ASCII characters, Mouse movements/clicks, and Consumer Media/TV keys
 * to a standard Composite HID Report Descriptor:
 * - Report ID 1: Keyboard (8 bytes: [modifier, 0x00, key1..key6])
 * - Report ID 2: Mouse (4 bytes: [buttons, dx, dy, wheel])
 * - Report ID 3: Consumer Control / TV & Media Remote (2 bytes: [usageLo, usageHi])
 */
object HidKeymap {
    const val REPORT_ID_KEYBOARD: Int = 1
    const val REPORT_ID_MOUSE: Int = 2
    const val REPORT_ID_CONSUMER: Int = 3
    const val REPORT_ID_ABSOLUTE_POINTER: Int = 4

    const val MOD_NONE: Byte = 0x00
    const val MOD_LCTRL: Byte = 0x01
    const val MOD_LSHIFT: Byte = 0x02
    const val MOD_LALT: Byte = 0x04
    const val MOD_LGUI: Byte = 0x08

    const val MOUSE_NONE: Byte = 0x00
    const val MOUSE_LEFT: Byte = 0x01
    const val MOUSE_RIGHT: Byte = 0x02
    const val MOUSE_MIDDLE: Byte = 0x04

    // Consumer Control Usage IDs (Usage Page 0x0C)
    const val CONSUMER_PLAY_PAUSE: Int = 0x00CD
    const val CONSUMER_NEXT_TRACK: Int = 0x00B5
    const val CONSUMER_PREV_TRACK: Int = 0x00B6
    const val CONSUMER_STOP: Int = 0x00B7
    const val CONSUMER_MUTE: Int = 0x00E2
    const val CONSUMER_VOLUME_UP: Int = 0x00E9
    const val CONSUMER_VOLUME_DOWN: Int = 0x00EA
    const val CONSUMER_SEARCH: Int = 0x0221
    const val CONSUMER_HOME: Int = 0x0223
    const val CONSUMER_BACK: Int = 0x0224

    // Composite HID Report Descriptor: Keyboard (ID 1) + Mouse (ID 2) + Consumer Control (ID 3)
    val COMPOSITE_REPORT_DESCRIPTOR = byteArrayOf(
        // --- Keyboard (Report ID 1) ---
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x06,             // Usage (Keyboard)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x01,    //   Report ID (1)
        0x05, 0x07,             //   Usage Page (Key Codes)
        0x19, 0xE0.toByte(),    //   Usage Minimum (224)
        0x29, 0xE7.toByte(),    //   Usage Maximum (231)
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x01,             //   Logical Maximum (1)
        0x75, 0x01,             //   Report Size (1)
        0x95.toByte(), 0x08,    //   Report Count (8)
        0x81.toByte(), 0x02,    //   Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01,    //   Report Count (1)
        0x75, 0x08,             //   Report Size (8)
        0x81.toByte(), 0x01,    //   Input (Constant)
        0x95.toByte(), 0x06,    //   Report Count (6)
        0x75, 0x08,             //   Report Size (8)
        0x15, 0x00,             //   Logical Minimum (0)
        0x25, 0x65,             //   Logical Maximum (101)
        0x05, 0x07,             //   Usage Page (Key Codes)
        0x19, 0x00,             //   Usage Minimum (0)
        0x29, 0x65,             //   Usage Maximum (101)
        0x81.toByte(), 0x00,    //   Input (Data, Array)
        0xC0.toByte(),          // End Collection

        // --- Mouse (Report ID 2) ---
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x02,             // Usage (Mouse)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x02,    //   Report ID (2)
        0x09, 0x01,             //   Usage (Pointer)
        0xA1.toByte(), 0x00,    //   Collection (Physical)
        0x05, 0x09,             //     Usage Page (Buttons)
        0x19, 0x01,             //     Usage Minimum (1)
        0x29, 0x03,             //     Usage Maximum (3)
        0x15, 0x00,             //     Logical Minimum (0)
        0x25, 0x01,             //     Logical Maximum (1)
        0x95.toByte(), 0x03,    //     Report Count (3)
        0x75, 0x01,             //     Report Size (1)
        0x81.toByte(), 0x02,    //     Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01,    //     Report Count (1)
        0x75, 0x05,             //     Report Size (5)
        0x81.toByte(), 0x01,    //     Input (Constant)
        0x05, 0x01,             //     Usage Page (Generic Desktop)
        0x09, 0x30,             //     Usage (X)
        0x09, 0x31,             //     Usage (Y)
        0x09, 0x38,             //     Usage (Wheel)
        0x15, 0x81.toByte(),    //     Logical Minimum (-127)
        0x25, 0x7F,             //     Logical Maximum (127)
        0x75, 0x08,             //     Report Size (8)
        0x95.toByte(), 0x03,    //     Report Count (3)
        0x81.toByte(), 0x06,    //     Input (Data, Variable, Relative)
        0xC0.toByte(),          //   End Collection
        0xC0.toByte(),          // End Collection

        // --- Consumer Control / TV & Media Remote (Report ID 3) ---
        0x05, 0x0C,             // Usage Page (Consumer)
        0x09, 0x01,             // Usage (Consumer Control)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x03,    //   Report ID (3)
        0x15, 0x00,             //   Logical Minimum (0)
        0x26, 0xFF.toByte(), 0x03, // Logical Maximum (1023)
        0x19, 0x00,             //   Usage Minimum (0)
        0x2A, 0xFF.toByte(), 0x03, // Usage Maximum (1023)
        0x75, 0x10,             //   Report Size (16)
        0x95.toByte(), 0x01,    //   Report Count (1)
        0x81.toByte(), 0x00,    //   Input (Data, Array)
        0xC0.toByte(),          // End Collection

        // --- Absolute Touch Screen / Digitizer Pointer (Report ID 4) ---
        0x05, 0x01,             // Usage Page (Generic Desktop)
        0x09, 0x02,             // Usage (Mouse)
        0xA1.toByte(), 0x01,    // Collection (Application)
        0x85.toByte(), 0x04,    //   Report ID (4)
        0x09, 0x01,             //   Usage (Pointer)
        0xA1.toByte(), 0x00,    //   Collection (Physical)
        0x05, 0x09,             //     Usage Page (Buttons)
        0x19, 0x01,             //     Usage Minimum (1)
        0x29, 0x03,             //     Usage Maximum (3)
        0x15, 0x00,             //     Logical Minimum (0)
        0x25, 0x01,             //     Logical Maximum (1)
        0x95.toByte(), 0x03,    //     Report Count (3)
        0x75, 0x01,             //     Report Size (1)
        0x81.toByte(), 0x02,    //     Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01,    //     Report Count (1)
        0x75, 0x05,             //     Report Size (5)
        0x81.toByte(), 0x01,    //     Input (Constant)
        0x05, 0x01,             //     Usage Page (Generic Desktop)
        0x09, 0x30,             //     Usage (X)
        0x09, 0x31,             //     Usage (Y)
        0x15, 0x00,             //     Logical Minimum (0)
        0x26, 0xFF.toByte(), 0x7F, //  Logical Maximum (32767)
        0x75, 0x10,             //     Report Size (16)
        0x95.toByte(), 0x02,    //     Report Count (2)
        0x81.toByte(), 0x02,    //     Input (Data, Variable, Absolute)
        0xC0.toByte(),          //   End Collection
        0xC0.toByte()           // End Collection
    )

    val KEYBOARD_REPORT_DESCRIPTOR: ByteArray = COMPOSITE_REPORT_DESCRIPTOR

    val RELEASE_REPORT = byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
    val MOUSE_RELEASE_REPORT = byteArrayOf(0, 0, 0, 0)
    val CONSUMER_RELEASE_REPORT = byteArrayOf(0, 0)

    private val specialKeys: Map<String, Byte> = mapOf(
        "ENTER" to 0x28,
        "RETURN" to 0x28,
        "ESC" to 0x29,
        "ESCAPE" to 0x29,
        "BACKSPACE" to 0x2A,
        "TAB" to 0x2B,
        "SPACE" to 0x2C,
        "CAPSLOCK" to 0x39,
        "DELETE" to 0x4C,
        "HOME" to 0x4A,
        "END" to 0x4D,
        "PAGEUP" to 0x4B,
        "PAGEDOWN" to 0x4E,
        "RIGHT" to 0x4F,
        "RIGHTARROW" to 0x4F,
        "LEFT" to 0x50,
        "LEFTARROW" to 0x50,
        "DOWN" to 0x51,
        "DOWNARROW" to 0x51,
        "UP" to 0x52,
        "UPARROW" to 0x52,
        "F1" to 0x3A,
        "F2" to 0x3B,
        "F3" to 0x3C,
        "F4" to 0x3D,
        "F5" to 0x3E,
        "F6" to 0x3F,
        "F7" to 0x40,
        "F8" to 0x41,
        "F9" to 0x42,
        "F10" to 0x43,
        "F11" to 0x44,
        "F12" to 0x45,
        "PRINTSCREEN" to 0x46,
        "PAUSE" to 0x48,
        "INSERT" to 0x49,
        "MENU" to 0x65,
        "APP" to 0x65
    )

    fun modifierBitFor(token: String): Byte? = when (token.trim().uppercase()) {
        "GUI", "WINDOWS", "WIN", "COMMAND", "META" -> MOD_LGUI
        "CTRL", "CONTROL" -> MOD_LCTRL
        "ALT" -> MOD_LALT
        "SHIFT" -> MOD_LSHIFT
        else -> null
    }

    fun parseDuckyShortcut(cmd: String, arg: String): Pair<Byte, Byte> {
        val tokens = listOf(cmd.trim()) + arg.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        var modifierMask = 0
        var keyCode: Byte = 0x00

        for (token in tokens) {
            val modBit = modifierBitFor(token)
            if (modBit != null) {
                modifierMask = modifierMask or modBit.toInt()
            } else {
                keyNameToUsage(token)?.let { keyCode = it }
            }
        }
        return modifierMask.toByte() to keyCode
    }

    fun keyNameToUsage(name: String): Byte? {
        val upper = name.trim().uppercase()
        specialKeys[upper]?.let { return it }
        if (upper.length == 1) {
            return charToHidPair(upper[0].lowercaseChar())?.second
        }
        return null
    }

    fun charToHidPair(ch: Char): Pair<Byte, Byte>? {
        return when (ch) {
            in 'a'..'z' -> MOD_NONE to (0x04 + (ch - 'a')).toByte()
            in 'A'..'Z' -> MOD_LSHIFT to (0x04 + (ch - 'A')).toByte()
            '1' -> MOD_NONE to 0x1E
            '!' -> MOD_LSHIFT to 0x1E
            '2' -> MOD_NONE to 0x1F
            '@' -> MOD_LSHIFT to 0x1F
            '3' -> MOD_NONE to 0x20
            '#' -> MOD_LSHIFT to 0x20
            '4' -> MOD_NONE to 0x21
            '$' -> MOD_LSHIFT to 0x21
            '5' -> MOD_NONE to 0x22
            '%' -> MOD_LSHIFT to 0x22
            '6' -> MOD_NONE to 0x23
            '^' -> MOD_LSHIFT to 0x23
            '7' -> MOD_NONE to 0x24
            '&' -> MOD_LSHIFT to 0x24
            '8' -> MOD_NONE to 0x25
            '*' -> MOD_LSHIFT to 0x25
            '9' -> MOD_NONE to 0x26
            '(' -> MOD_LSHIFT to 0x26
            '0' -> MOD_NONE to 0x27
            ')' -> MOD_LSHIFT to 0x27
            '\n' -> MOD_NONE to 0x28
            '\t' -> MOD_NONE to 0x2B
            ' ' -> MOD_NONE to 0x2C
            '-' -> MOD_NONE to 0x2D
            '_' -> MOD_LSHIFT to 0x2D
            '=' -> MOD_NONE to 0x2E
            '+' -> MOD_LSHIFT to 0x2E
            '[' -> MOD_NONE to 0x2F
            '{' -> MOD_LSHIFT to 0x2F
            ']' -> MOD_NONE to 0x30
            '}' -> MOD_LSHIFT to 0x30
            '\\' -> MOD_NONE to 0x31
            '|' -> MOD_LSHIFT to 0x31
            ';' -> MOD_NONE to 0x33
            ':' -> MOD_LSHIFT to 0x33
            '\'' -> MOD_NONE to 0x34
            '"' -> MOD_LSHIFT to 0x34
            '`' -> MOD_NONE to 0x35
            '~' -> MOD_LSHIFT to 0x35
            ',' -> MOD_NONE to 0x36
            '<' -> MOD_LSHIFT to 0x36
            '.' -> MOD_NONE to 0x37
            '>' -> MOD_LSHIFT to 0x37
            '/' -> MOD_NONE to 0x38
            '?' -> MOD_LSHIFT to 0x38
            else -> null
        }
    }

    fun buildReport(modifier: Byte, keyCode: Byte): ByteArray =
        byteArrayOf(modifier, 0x00, keyCode, 0x00, 0x00, 0x00, 0x00, 0x00)

    fun buildMouseReport(buttons: Byte, dx: Int, dy: Int, wheel: Int = 0): ByteArray =
        byteArrayOf(
            buttons,
            dx.coerceIn(-127, 127).toByte(),
            dy.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte()
        )

    fun buildConsumerReport(usage: Int): ByteArray =
        byteArrayOf((usage and 0xFF).toByte(), ((usage ushr 8) and 0xFF).toByte())

    fun buildAbsolutePointerReport(buttons: Byte, normX: Float, normY: Float): ByteArray {
        val x = (normX.coerceIn(0f, 1f) * 32767f).toInt().coerceIn(0, 32767)
        val y = (normY.coerceIn(0f, 1f) * 32767f).toInt().coerceIn(0, 32767)
        return byteArrayOf(
            buttons,
            (x and 0xFF).toByte(),
            ((x ushr 8) and 0xFF).toByte(),
            (y and 0xFF).toByte(),
            ((y ushr 8) and 0xFF).toByte()
        )
    }

    private val russianLowerToUsKey: Map<Char, Char> = mapOf(
        'й' to 'q', 'ц' to 'w', 'у' to 'e', 'к' to 'r', 'е' to 't', 'н' to 'y', 'г' to 'u',
        'ш' to 'i', 'щ' to 'o', 'з' to 'p', 'х' to '[', 'ъ' to ']',
        'ф' to 'a', 'ы' to 's', 'в' to 'd', 'а' to 'f', 'п' to 'g', 'р' to 'h', 'о' to 'j',
        'л' to 'k', 'д' to 'l', 'ж' to ';', 'э' to '\'',
        'я' to 'z', 'ч' to 'x', 'с' to 'c', 'м' to 'v', 'и' to 'b', 'т' to 'n', 'ь' to 'm',
        'б' to ',', 'ю' to '.', 'ё' to '`', '.' to '/', ',' to '?'
    )

    /**
     * Maps Russian Cyrillic characters to physical US-QWERTY HID scan codes so a PC
     * currently switched to a Russian (ЙЦУКЕН) keyboard layout receives the intended Russian text.
     */
    fun charToHidPairRussianLayout(ch: Char): Pair<Byte, Byte>? {
        val lower = ch.lowercaseChar()
        val mapped = russianLowerToUsKey[lower] ?: return charToHidPair(ch)
        val isUpperRu = ch != lower && ch in 'А'..'Я' || ch == 'Ё'
        val base = charToHidPair(mapped) ?: return null
        return if (isUpperRu) {
            (base.first.toInt() or MOD_LSHIFT.toInt()).toByte() to base.second
        } else {
            base
        }
    }

    private val translitMap: Map<Char, String> = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "yo",
        'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m",
        'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
        'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch",
        'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
    )

    fun transliterateToAscii(text: String): String = buildString(text.length) {
        for (ch in text) {
            val lower = ch.lowercaseChar()
            val mapped = translitMap[lower]
            if (mapped == null) {
                append(ch)
            } else if (mapped.isNotEmpty()) {
                if (ch.isUpperCase()) {
                    append(mapped.replaceFirstChar { it.uppercaseChar() })
                } else {
                    append(mapped)
                }
            }
        }
    }
}
