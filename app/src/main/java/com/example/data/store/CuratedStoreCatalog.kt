package com.example.data.store

import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreScriptItem

object CuratedStoreCatalog {

    private val baseScripts: List<StoreScriptItem> = listOf(
        // 1 - SCARY DuckyScript + CMD Matrix
        StoreScriptItem(
            id = "curated_01_cmd_matrix_rain",
            userId = "system_curated",
            authorName = "NeoDuck",
            title = "Зелёный дождь CMD (Матрица)",
            description = "Открывает командную строку через Win+R, красит терминал в кислотно-зелёный цвет и запускает бесконечный поток дерева системных папок.",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Безопасный эффект матрицы в CMD (нажмите Ctrl+C для остановки)
                DELAY 500
                GUI r
                DELAY 600
                STRING cmd
                ENTER
                DELAY 700
                STRING color 0a & title MATRIX_NODE_28 & cls & tree C:\Windows\System32
                ENTER
            """.trimIndent(),
            likesCount = 312,
            downloadsCount = 740,
            tags = listOf("cmd", "матрица", "win+r"),
            builtInCurated = true
        ),
        // 2 - SCARY DuckyScript + CMD Red Ghost
        StoreScriptItem(
            id = "curated_02_cmd_ghost_red_screen",
            userId = "system_curated",
            authorName = "DarkDuck",
            title = "Красный терминал призрака",
            description = "Сжимает окно CMD до мрачной мини-консоли, включает кроваво-красный шрифт и выводит пугающее послание с паузой через ping.",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Атмосферный хоррор-скример в CMD без вреда для ПК
                DELAY 500
                GUI r
                DELAY 600
                STRING cmd /k "color 04 & mode con: cols=62 lines=16 & title SIGNAL_LOST & echo [ALERT] SOMETHING IS BEHIND YOU... & ping -n 3 127.0.0.1 >nul & echo Relax, it is just CyberDuck!"
                ENTER
            """.trimIndent(),
            likesCount = 268,
            downloadsCount = 615,
            tags = listOf("cmd", "хоррор", "призрак"),
            builtInCurated = true
        ),
        // 3 - PRANK DuckyScript + CMD FBI Duck
        StoreScriptItem(
            id = "curated_03_cmd_fbi_duck_alert",
            userId = "system_curated",
            authorName = "AgentQuack",
            title = "Срочный ордер Утиного Бюро",
            description = "Запускает ярко-красное окно CMD с заголовком TOP SECRET и требует немедленно сделать перерыв на кофе.",
            category = StoreCategory.PRANK,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Безобидный офисный розыгрыш через CMD
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /k "color 0c & title TOP SECRET DUCK PROTOCOL & echo === CLASSIFIED === & echo Status: CRITICAL COFFEE DEFICIT & pause"
                ENTER
            """.trimIndent(),
            likesCount = 249,
            downloadsCount = 590,
            tags = listOf("cmd", "пранк", "офис"),
            builtInCurated = true
        ),
        // 4 - FUNNY DuckyScript + CMD whoami roast
        StoreScriptItem(
            id = "curated_04_cmd_system_roast",
            userId = "system_curated",
            authorName = "ProdDown",
            title = "Исповедь твоего ПК в CMD",
            description = "Вызывает whoami и hostname в командной строке, после чего компьютер честно жалуется на 100 вкладок в браузере.",
            category = StoreCategory.FUNNY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Реальные команды диагностики + шутка
                DELAY 450
                GUI r
                DELAY 550
                STRING cmd /k "color 0b & title PC_CONFESSION & whoami & hostname & echo Verdict: Too many browser tabs open! Send help!"
                ENTER
            """.trimIndent(),
            likesCount = 294,
            downloadsCount = 688,
            tags = listOf("cmd", "юмор", "whoami"),
            builtInCurated = true
        ),
        // 5 - FUNNY DuckyScript + CMD Ping Oracle
        StoreScriptItem(
            id = "curated_05_cmd_ping_oracle",
            userId = "system_curated",
            authorName = "PingMaster",
            title = "Пинг-оракул локалхоста",
            description = "Запускает настоящий ping до 127.0.0.1 в жёлтом CMD и ставит программисту диагноз по потере пакетов.",
            category = StoreCategory.FUNNY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Пинг собственной души через CMD
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /k "color 0e & title LOCALHOST_ORACLE & ping -n 3 127.0.0.1 & echo Diagnosis: 0% packet loss, 100% coding legend."
                ENTER
            """.trimIndent(),
            likesCount = 188,
            downloadsCount = 419,
            tags = listOf("cmd", "ping", "смешно"),
            builtInCurated = true
        ),
        // 6 - PRANK DuckyScript + CTRL SHIFT ESC + CMD
        StoreScriptItem(
            id = "curated_06_cmd_taskmgr_jumpscare",
            userId = "system_curated",
            authorName = "ShortcutNinja",
            title = "Диспетчер задач + CMD-вердикт",
            description = "Моментально открывает Диспетчер задач (Ctrl+Shift+Esc), ждёт секунду и запускает CMD с диагнозом про пиццу.",
            category = StoreCategory.PRANK,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Комбинация Ctrl+Shift+Esc и запуск CMD
                DELAY 400
                CTRL SHIFT ESC
                DELAY 1100
                GUI r
                DELAY 550
                STRING cmd /k "color 0a & title TASK_VERDICT & echo CPU is 99% busy thinking about pizza!"
                ENTER
            """.trimIndent(),
            likesCount = 221,
            downloadsCount = 507,
            tags = listOf("cmd", "горячие клавиши", "пранк"),
            builtInCurated = true
        ),
        // 7 - SCARY DuckyScript + CMD Countdown -> Notepad
        StoreScriptItem(
            id = "curated_07_cmd_countdown_notepad",
            userId = "system_curated",
            authorName = "MrTickTock",
            title = "Таймер CMD -> Блокнот",
            description = "Отсчитывает 3..2..1 в тревожном красном CMD, затем сам открывает Блокнот и печатает в него тайное послание.",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Драматичный отсчёт в CMD с запуском Notepad
                DELAY 450
                GUI r
                DELAY 550
                STRING cmd /k "color 04 & echo PROTOCOL X: 3... & ping -n 2 127.0.0.1 >nul & echo 2... 1... & start notepad"
                ENTER
                DELAY 1600
                STRING Pusk! Zdravstvui, operator. Ne zabud' sdelat' git commit!
                ENTER
            """.trimIndent(),
            likesCount = 205,
            downloadsCount = 472,
            tags = listOf("cmd", "таймер", "notepad"),
            builtInCurated = true
        ),
        // 8 - UTILITY DuckyScript + CMD Network Audit
        StoreScriptItem(
            id = "curated_08_cmd_network_audit",
            userId = "system_curated",
            authorName = "NetOps28",
            title = "Экспресс-диагностика сети CMD",
            description = "Полезный скрипт: запускает CMD и быстро выводит только IPv4-адреса, DNS-серверы и проверку локалхоста.",
            category = StoreCategory.UTILITY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Быстрая проверка IPv4 и DNS через CMD
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /k "color 0a & title NET_DIAG & ipconfig /all | findstr /I \"IPv4 DNS\" & ping -n 2 127.0.0.1"
                ENTER
            """.trimIndent(),
            likesCount = 276,
            downloadsCount = 695,
            tags = listOf("cmd", "сеть", "утилита"),
            builtInCurated = true
        ),
        // 9 - UTILITY DuckyScript + CMD SystemInfo
        StoreScriptItem(
            id = "curated_09_cmd_systeminfo_fast",
            userId = "system_curated",
            authorName = "DevBench",
            title = "Паспорт ПК (systeminfo в CMD)",
            description = "Открывает командную строку и вытаскивает версию ОС, сборку и время последнего запуска системы.",
            category = StoreCategory.UTILITY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Полезная выжимка systeminfo в CMD
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /k "color 0b & title SYS_PASSPORT & systeminfo | findstr /B /C:\"OS Name\" /C:\"OS Version\" /C:\"System Boot Time\""
                ENTER
            """.trimIndent(),
            likesCount = 234,
            downloadsCount = 561,
            tags = listOf("cmd", "systeminfo", "диагностика"),
            builtInCurated = true
        ),
        // 10 - SCARY DuckyScript + CMD ASCII Skull
        StoreScriptItem(
            id = "curated_10_cmd_ascii_skull",
            userId = "system_curated",
            authorName = "PixelCrypt",
            title = "ASCII-череп в красном CMD",
            description = "Очищает мини-окно командной строки и внезапно рисует в нём зловещий ASCII-череп с надписью BOO!",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Мини-окно CMD с ASCII-артом
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /k "color 0c & mode con: cols=50 lines=16 & cls & echo    ______ & echo   / X  X \ & echo   ^|  ()  ^|  BOO! & echo   \______/"
                ENTER
            """.trimIndent(),
            likesCount = 281,
            downloadsCount = 640,
            tags = listOf("cmd", "ascii", "страшилка"),
            builtInCurated = true
        ),
        // 11 - FUNNY Python -> CMD launcher
        StoreScriptItem(
            id = "curated_11_python_cmd_excuses",
            userId = "system_curated",
            authorName = "PyDuck",
            title = "Python + CMD: отмазка на дейли",
            description = "В песочнице Python выбирает случайную причину задержки релиза и сразу открывает её через Win+R в CMD на устройстве!",
            category = StoreCategory.FUNNY,
            language = ScriptLanguage.PYTHON,
            code = """
                # Python генерирует фразу и открывает её в реальном CMD
                import random
                import ducky

                reasons = [
                    "ducks chewed the localhost cable",
                    "the cache achieved consciousness",
                    "it worked fine on localhost yesterday",
                    "cosmic rays flipped a boolean"
                ]
                pick = random.choice(reasons)
                print("Выбрано для CMD: " + pick)
                ducky.command("GUI r")
                ducky.delay(550)
                ducky.string("cmd /k \"color 0e & title DAILY_EXCUSE & echo Excuse: " + pick + "\"")
                ducky.enter()
            """.trimIndent(),
            likesCount = 302,
            downloadsCount = 715,
            tags = listOf("cmd", "python", "юмор"),
            builtInCurated = true
        ),
        // 12 - CHAOS Python -> CMD Toaster 3000
        StoreScriptItem(
            id = "curated_12_python_toaster_cmd",
            userId = "system_curated",
            authorName = "ToastMaster",
            title = "Бунт Тостера-3000 в CMD",
            description = "Вычисляет процент прожарки в Python и выводит манифест умного тостера в ярко-жёлтом окне командной строки.",
            category = StoreCategory.CHAOS,
            language = ScriptLanguage.PYTHON,
            code = """
                # Хаос-сценарий: Python + Win+R CMD
                import random
                import ducky

                crisp = random.randint(92, 100)
                print("Уровень прожарки: " + str(crisp) + "%")
                ducky.command("GUI r")
                ducky.delay(550)
                ducky.string("cmd /k \"color 06 & title TOASTER_3000 & echo Error 418: I am a toaster! Crisp=" + str(crisp) + "%\"")
                ducky.enter()
            """.trimIndent(),
            likesCount = 193,
            downloadsCount = 432,
            tags = listOf("cmd", "python", "тостер"),
            builtInCurated = true
        ),
        // 13 - SCARY JavaScript -> CMD Matrix
        StoreScriptItem(
            id = "curated_13_js_cmd_matrix",
            userId = "system_curated",
            authorName = "NeoGreen",
            title = "JS-сигнал -> системный CMD",
            description = "Печатает тревожный лог в песочнице JS, затем через Win+R запускает CMD с поиском драйверов в зелёном цвете.",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.JAVASCRIPT,
            code = """
                // JS + реальное открытие CMD через HID
                const node = "0x28F0";
                console.log("СИГНАЛ ИЗ МАТРИЦЫ: " + node);
                ducky.command("GUI r");
                ducky.delay(550);
                ducky.string("cmd /k \"color 0a & title NEO_DUCK & dir C:\\Windows\\System32\\drivers\\etc\"");
                ducky.enter();
            """.trimIndent(),
            likesCount = 211,
            downloadsCount = 480,
            tags = listOf("cmd", "js", "матрица"),
            builtInCurated = true
        ),
        // 14 - UTILITY JSON -> CMD tasklist
        StoreScriptItem(
            id = "curated_14_json_cmd_tasklist",
            userId = "system_curated",
            authorName = "StudioQA",
            title = "JSON-пакет: список процессов CMD",
            description = "Готовый JSON-макрос, который открывает CMD и показывает активные процессы через tasklist.",
            category = StoreCategory.UTILITY,
            language = ScriptLanguage.JSON,
            code = """
                {
                  "name": "cmd_tasklist_audit",
                  "delayMs": 300,
                  "commands": [
                    "REM Запуск списка процессов Windows через CMD",
                    "GUI r",
                    "DELAY 550",
                    "STRING cmd /k \"color 0a & title PROCESS_AUDIT & tasklist\"",
                    "ENTER"
                  ]
                }
            """.trimIndent(),
            likesCount = 197,
            downloadsCount = 459,
            tags = listOf("cmd", "json", "tasklist"),
            builtInCurated = true
        ),
        // 15 - FUNNY DuckyScript -> Linux Terminal (Ctrl+Alt+T)
        StoreScriptItem(
            id = "curated_15_linux_terminal_duck",
            userId = "system_curated",
            authorName = "TuxDuck28",
            title = "Linux-терминал (Ctrl+Alt+T)",
            description = "Нажимает Ctrl+Alt+T на Linux-ПК, открывает терминал и запускает uname -a, uptime и кряк Кибер-Утки.",
            category = StoreCategory.FUNNY,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Действие для Ubuntu / Debian / Arch Linux
                DELAY 400
                CTRL ALT t
                DELAY 800
                STRING echo "QUACK! Terminal connected via keyboard_28" && uname -a && uptime
                ENTER
            """.trimIndent(),
            likesCount = 219,
            downloadsCount = 498,
            tags = listOf("cmd", "linux", "терминал"),
            builtInCurated = true
        ),
        // 16 - CHAOS DuckyScript -> PowerShell Rainbow
        StoreScriptItem(
            id = "curated_16_powershell_rainbow",
            userId = "system_curated",
            authorName = "ShellWizard",
            title = "Неоновый PowerShell-привет",
            description = "Через Win+R запускает интерактивный PowerShell, красит надпись в кибер-циан и выводит текущую дату и время.",
            category = StoreCategory.CHAOS,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Безопасный цветной вывод в PowerShell
                DELAY 450
                GUI r
                DELAY 600
                STRING powershell -NoExit -Command "Write-Host 'CYBER DUCK STUDIO ONLINE' -ForegroundColor Cyan; Get-Date"
                ENTER
            """.trimIndent(),
            likesCount = 242,
            downloadsCount = 548,
            tags = listOf("cmd", "powershell", "неон"),
            builtInCurated = true
        ),
        // 17 - PRANK DuckyScript -> Win+D Desktop Blink + CMD
        StoreScriptItem(
            id = "curated_17_desktop_peek_prank",
            userId = "system_curated",
            authorName = "BlinkHacker",
            title = "Моргание окон (Win+D) + CMD",
            description = "Сворачивает все окна на экран (Win+D), через секунду возвращает их обратно и открывает CMD с вопросом: «Показалось?»",
            category = StoreCategory.PRANK,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Забавная проверка внимания через Win+D и CMD
                DELAY 400
                GUI d
                DELAY 1100
                GUI d
                DELAY 500
                GUI r
                DELAY 550
                STRING cmd /k "color 0d & title BLINK_TEST & echo Blink! Did all your windows just vanish?"
                ENTER
            """.trimIndent(),
            likesCount = 264,
            downloadsCount = 602,
            tags = listOf("cmd", "пранк", "win+d"),
            builtInCurated = true
        ),
        // 18 - SCARY TXT -> CMD Night Watch
        StoreScriptItem(
            id = "curated_18_txt_cmd_nightwatch",
            userId = "system_curated",
            authorName = "GhostShell",
            title = "Ночная смена 03:13 (TXT -> CMD)",
            description = "Текстовый сценарий с паузами, который выводит лог в приложение и открывает фиолетовый CMD-монитор ночной смены.",
            category = StoreCategory.SCARY,
            language = ScriptLanguage.AUTOMATION_TXT,
            code = """
                # Сценарий TXT с реальным запуском CMD
                LOG Активация протокола 03:13...
                WAIT 400
                GUI r
                DELAY 550
                STRING cmd /k "color 05 & title NIGHT_WATCH_0313 & echo [03:13] Server cooler whispers: go to sleep..."
                ENTER
            """.trimIndent(),
            likesCount = 175,
            downloadsCount = 389,
            tags = listOf("cmd", "txt", "хоррор"),
            builtInCurated = true
        ),
        // 19 - PRANK DuckyScript -> CMD launches Calc & Notepad
        StoreScriptItem(
            id = "curated_19_cmd_calc_notepad_combo",
            userId = "system_curated",
            authorName = "ComboDuck",
            title = "CMD-комбо: Калькулятор + Блокнот",
            description = "Командная строка за доли секунды запускает Калькулятор и Блокнот одной командой `start` и тихо закрывается сама.",
            category = StoreCategory.PRANK,
            language = ScriptLanguage.DUCKY_SCRIPT,
            code = """
                REM Однострочник CMD для запуска двух программ
                DELAY 400
                GUI r
                DELAY 550
                STRING cmd /c "start calc & start notepad & exit"
                ENTER
            """.trimIndent(),
            likesCount = 238,
            downloadsCount = 577,
            tags = listOf("cmd", "калькулятор", "комбо"),
            builtInCurated = true
        ),
        // 20 - CHAOS JSON -> CMD Cyber Borsch Status
        StoreScriptItem(
            id = "curated_20_json_cmd_borsch",
            userId = "system_curated",
            authorName = "ChefByte",
            title = "Кибер-борщ версии ОС в CMD",
            description = "JSON-сценарий открывает CMD, проверяет версию Windows (`ver`), текущее время и подаёт цифровой борщ к столу.",
            category = StoreCategory.CHAOS,
            language = ScriptLanguage.JSON,
            code = """
                {
                  "name": "cyber_borsch_cmd",
                  "delayMs": 300,
                  "commands": [
                    "REM Проверка версии Windows и времени для кибер-борща",
                    "GUI r",
                    "DELAY 550",
                    "STRING cmd /k \"color 0c & title CYBER_BORSCH_V2 & ver & time /t & echo Serving neon borsch now!\"",
                    "ENTER"
                  ]
                }
            """.trimIndent(),
            likesCount = 289,
            downloadsCount = 670,
            tags = listOf("cmd", "json", "мем"),
            builtInCurated = true
        )
    )

    val scripts: List<StoreScriptItem> = baseScripts + CuratedStoreCatalogExtended.scripts
}
