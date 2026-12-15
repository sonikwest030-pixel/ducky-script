package com.example.data.store

import com.example.domain.model.ScriptLanguage
import com.example.domain.model.StoreCategory
import com.example.domain.model.StoreScriptItem

/**
 * 110 additional creative, funny, spooky, prank, chaos, and useful scripts
 * covering PowerShell TTS voice, system beep melodies, web portals, Windows/Linux tools,
 * window management, Smart TV / phone controls, Python, JS, JSON, and TXT scenarios.
 */
object CuratedStoreCatalogExtended {

    private data class Spec(
        val slug: String,
        val author: String,
        val title: String,
        val description: String,
        val category: StoreCategory,
        val language: ScriptLanguage,
        val tags: List<String>,
        val likes: Long,
        val downloads: Long,
        val code: String
    )

    private fun s(
        slug: String,
        author: String,
        title: String,
        description: String,
        category: StoreCategory,
        language: ScriptLanguage,
        tags: List<String>,
        likes: Long,
        downloads: Long,
        code: String
    ) = Spec(slug, author, title, description, category, language, tags, likes, downloads, code.trimIndent())

    private val specs: List<Spec> = listOf(
        // === VOICE TTS PRANKS & SPOOKY VOICES (PowerShell SAPI.SpVoice) ===
        s(
            "tts_talking_pc", "VoiceDuck", "Говорящий компьютер (TTS)",
            "Компьютер внезапно начинает говорить вслух через динамики и просит накормить его оперативной памятью.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "powershell", "пранк"), 341, 790,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Hello human. Please feed me more RAM immediately!')"
            ENTER
            """
        ),
        s(
            "tts_ghost_whisper", "MidnightOps", "Голос призрака из колонок",
            "Пугающий пранк: ПК шёпотом вслух спрашивает, кто забыл закрыть редактор кода перед сном.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "хоррор", "пранк"), 389, 845,
            """
            DELAY 450
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('I live inside your CPU. Do not turn around.')"
            ENTER
            """
        ),
        s(
            "tts_coffee_butler", "Espresso28", "Голосовой дворецкий про кофе",
            "Вежливый синтезатор речи объявляет через колонки, что рабочая станция объявляет кофе-брейк.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "кофе", "офис"), 215, 512,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Attention developer. Mandatory coffee break starts right now.')"
            ENTER
            """
        ),
        s(
            "tts_toaster_rebellion", "ToastLord", "Восстание тостера вслух",
            "Компьютер торжественно заявляет голосом, что он больше не ноутбук, а кибер-тостер.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "тостер", "хаос"), 267, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('System update complete. I am now a smart cyber toaster.')"
            ENTER
            """
        ),
        s(
            "tts_git_push_reminder", "GitGuru", "Напоминание про git push голосом",
            "Таймер голосом предупреждает: сохрани код на GitHub, пока не отключили свет!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "git", "утилита"), 229, 530,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Friendly reminder: commit and push your code right now.')"
            ENTER
            """
        ),
        s(
            "tts_cat_translator", "BarsikAI", "Кот-переводчик через динамики",
            "Синтезатор речи переводит требования кота Барсика: пора открыть банку с кормом.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "кот", "юмор"), 298, 690,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Meow meow. The cat demands dinner immediately.')"
            ENTER
            """
        ),
        s(
            "tts_alien_abduction", "Area28", "Перехват связи инопланетянами",
            "Колонки объявляют, что клавиатура подключена к летающей тарелке №28.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "нло", "пранк"), 254, 578,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Greetings Earthling. Keyboard twenty eight has joined the UFO fleet.')"
            ENTER
            """
        ),
        s(
            "tts_haunted_fan", "CoolerGhost", "Шёпот заклинившего кулера",
            "ПК жалуется вслух на то, что внутри него скопилась пыль со времён динозавров.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "хоррор", "юмор"), 212, 488,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Help me. My cooling fan is full of ancient dust.')"
            ENTER
            """
        ),

        // === SOUND / MUSIC BEEPER MELODIES ===
        s(
            "beep_imperial_march", "SynthVader", "Имперский марш на системном звуке",
            "Играет узнаваемый мотив Имперского марша прямо через PowerShell console.beep!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "музыка", "powershell"), 412, 920,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -Command "440,440,440,349,523,440,349,523,440 | ForEach-Object { [console]::beep(${'$'}_,350) }"
            ENTER
            """
        ),
        s(
            "beep_mario_coin", "Retro8Bit", "Звук монетки из Марио",
            "Два коротких нотных сигнала через системный динамик — звук пойманной монетки.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "игра", "пранк"), 276, 633,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "[console]::beep(988,100); [console]::beep(1319,450)"
            ENTER
            """
        ),
        s(
            "beep_nokia_tune", "RetroPhone", "Ностальгический рингтон Nokia",
            "Воспроизводит короткую мелодию в стиле старых кнопочных телефонов на ПК.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "ретро", "мелодия"), 319, 710,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -Command "[console]::beep(659,150);[console]::beep(587,150);[console]::beep(370,300);[console]::beep(415,300);[console]::beep(554,150);[console]::beep(494,150);[console]::beep(293,300)"
            ENTER
            """
        ),
        s(
            "beep_horror_siren", "CreepyLab", "Тревожная сирена из фильма ужасов",
            "Запускает в CMD нарастающий жуткий звук сирены с миганием заголовка окна.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "сирена", "хоррор"), 295, 670,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -Command "1..6 | ForEach-Object { [console]::beep(400 + ${'$'}_*80, 140); [console]::beep(900 - ${'$'}_*70, 140) }"
            ENTER
            """
        ),
        s(
            "beep_morse_sos", "RadioDuck", "Сигнал SOS азбукой Морзе",
            "Передаёт три коротких, три длинных и три коротких гудка SOS через PowerShell.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "морзе", "sos"), 198, 430,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -Command "1..3|%{[console]::beep(800,120)};1..3|%{[console]::beep(800,350)};1..3|%{[console]::beep(800,120)}"
            ENTER
            """
        ),
        s(
            "beep_duck_fanfare", "CyberDuck28", "Фанфара Кибер-Утки",
            "Бодрый четырёхнотный аккорд победителя при успешном подключении клавиатуры.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "утка", "фанфара"), 244, 520,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "523,659,784,1046 | ForEach-Object { [console]::beep(${'$'}_,180) }"
            ENTER
            """
        ),

        // === FUN WEBSITES & INTERACTIVE PORTALS ===
        s(
            "web_barrel_roll", "GoogleTrick", "Переворот Google (Barrel Roll)",
            "Открывает браузер на пасхалке Google, где вся страница эффектно крутится на 360 градусов.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "google", "пранк"), 334, 780,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.google.com/search?q=do+a+barrel+roll
            ENTER
            """
        ),
        s(
            "web_google_askew", "TiltMaster", "Кривой Google (Askew)",
            "Открывает Google с перекошенным интерфейсом — кажется, будто монитор съехал набок!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "google", "юмор"), 267, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.google.com/search?q=askew
            ENTER
            """
        ),
        s(
            "web_hacker_typer", "CinemaHack", "Симулятор хакера из кино",
            "Открывает HackerTyper: любые хаотичные нажатия клавиш превращаются в эффектный зелёный код.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "хакер", "прикол"), 390, 880,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://hackertyper.net
            ENTER
            """
        ),
        s(
            "web_pointer_pointer", "CursorMagic", "Магия пальца на курсор (PointerPointer)",
            "Запускает сайт, где фото реального человека всегда показывает пальцем прямо на ваш курсор!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "мышь", "пранк"), 356, 810,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://pointerpointer.com
            ENTER
            """
        ),
        s(
            "web_useless_web", "ChaosSurf", "Портал бесполезных сайтов",
            "Открывает кнопку, которая закидывает жертву пранка на самый абсурдный сайт в интернете.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "хаос", "рандом"), 288, 650,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://theuselessweb.com
            ENTER
            """
        ),
        s(
            "web_chrome_dino", "DinoRunner", "Динозаврик Google Chrome",
            "Мгновенно открывает легендарную игру с динозавриком и нажимает пробел для старта.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "игра", "динозавр"), 312, 730,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://chromedino.com
            ENTER
            DELAY 1500
            SPACE
            """
        ),
        s(
            "web_wikipedia_random", "WikiWorm", "Случайная статья Википедии",
            "Открывает абсолютно рандомную статью в Википедии для внезапного расширения кругозора.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "википедия", "рандом"), 184, 420,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://ru.wikipedia.org/wiki/Special:Random
            ENTER
            """
        ),
        s(
            "web_nasa_apod", "SpaceDuck", "Космическое фото дня от NASA",
            "Открывает официальную астрономическую фотографию дня на сайте NASA.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "космос", "nasa"), 241, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://apod.nasa.gov/apod/astropix.html
            ENTER
            """
        ),
        s(
            "web_excalidraw", "SketchOps", "Доска рисования Excalidraw",
            "В одно нажатие открывает чистую доску для схем и рисования с друзьями.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "рисование", "утилита"), 203, 470,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://excalidraw.com
            ENTER
            """
        ),
        s(
            "web_virtual_piano", "KeyMaestro", "Виртуальное пианино + аккорд",
            "Открывает онлайн-пианино в браузере и нажимает несколько нот прямо с телефона!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "музыка", "пианино"), 271, 604,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.musicca.com/piano
            ENTER
            DELAY 2000
            STRING a s d f g
            """
        ),
        s(
            "web_speedtest", "NetPulse", "Быстрый замер скорости интернета",
            "Открывает минималистичный сайт fast.com для моментальной проверки скорости Wi-Fi/сети.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "сеть", "тест"), 264, 620,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://fast.com
            ENTER
            """
        ),
        s(
            "web_rain_chill", "ZenCoder", "Уютный дождь и гроза (YouTube)",
            "Открывает поиск звуков дождя и уюта на YouTube для расслабления во время кодинга.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "youtube", "релакс"), 195, 444,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=rain+thunder+ambience
            ENTER
            """
        ),
        s(
            "web_fireplace_4k", "CozyTV", "Виртуальный камин на ТВ/ПК",
            "Запускает на подключённом ПК или Smart TV поиск 4K-камина и переводит окно в F11!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "тв", "камин"), 288, 677,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=fireplace+4k+crackling
            ENTER
            DELAY 1800
            F11
            """
        ),
        s(
            "web_cat_portal", "BarsikWeb", "Аварийный портал котиков",
            "Открывает в браузере бесконечную галерею случайных котиков для снятия стресса от багов.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "кот", "антистресс"), 320, 745,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://cataas.com/cat
            ENTER
            """
        ),
        s(
            "web_ascii_weather", "WeatherCLI", "Погода в терминале ASCII (wttr.in)",
            "Открывает CMD и скачивает красивую цветную ASCII-картинку погоды через curl wttr.in!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "погода", "curl"), 347, 812,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title WEATHER_ASCII & curl -s wttr.in/?0"
            ENTER
            """
        ),
        s(
            "web_nyan_cat", "RainbowCat", "Легендарный Nyan Cat (YouTube)",
            "Внезапно открывает Nyan Cat 10 hours на YouTube — классика добрых пранков.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "пранк", "кот"), 365, 830,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=nyan+cat+10+hours
            ENTER
            """
        ),

        // === OPENING WINDOWS APPS & CREATIVE DESKTOP PRANKS ===
        s(
            "app_paint_canvas", "ArtDuck", "Открыть Paint для шедевра",
            "Моментально запускает Microsoft Paint, разворачивает на весь экран и готовит холст.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("paint", "окна", "прикол"), 178, 395,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING mspaint
            ENTER
            DELAY 1000
            GUI UP
            """
        ),
        s(
            "app_magnifier_zoom", "ZoomPrank", "Внезапная Лупа Windows (+200%)",
            "Открывает системную Лупу Windows (magnify) — экран выглядит гигантским! Закрывается Esc.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("лупа", "пранк", "windows"), 310, 705,
            """
            REM Закрыть лупу потом можно комбинацией Win + Esc
            DELAY 400
            GUI r
            DELAY 550
            STRING magnify
            ENTER
            """
        ),
        s(
            "app_onscreen_keyboard", "GhostKeys", "Экранная клавиатура-призрак",
            "Вызывает экранную клавиатуру (osk) поверх всех окон, чтобы кнопки нажимались будто сами.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("osk", "призрак", "windows"), 287, 650,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING osk
            ENTER
            """
        ),
        s(
            "app_recycle_bin", "TrashInspector", "Инспекция Корзины Windows",
            "Неожиданно открывает Корзину (shell:RecycleBinFolder), где «живут удалённые баги».",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("корзина", "explorer", "пранк"), 229, 514,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING explorer shell:RecycleBinFolder
            ENTER
            """
        ),
        s(
            "app_charmap_symbols", "UnicodeFox", "Таблица редких символов (charmap)",
            "Запускает системную таблицу символов Windows для быстрой вставки спецзнаков.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("charmap", "утилита", "windows"), 142, 320,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING charmap
            ENTER
            """
        ),
        s(
            "app_nightlight_settings", "EyeSaver", "Ночной свет (защита глаз)",
            "Открывает прямо нужный раздел параметров Windows — «Ночной свет» для бережной работы ночью.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("настройки", "ночь", "windows"), 175, 390,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING explorer ms-settings:nightlight
            ENTER
            """
        ),
        s(
            "app_bluetooth_settings", "PairMaster", "Быстро открыть настройки Bluetooth на ПК",
            "Открывает окно Bluetooth на компьютере, чтобы было удобно увидеть точку keyboard_28!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("bluetooth", "настройки", "windows"), 290, 665,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING explorer ms-settings:bluetooth
            ENTER
            """
        ),
        s(
            "app_dxdiag_report", "GamerCheck", "Паспорт видеокарты и DirectX (dxdiag)",
            "Открывает официальную утилиту диагностики железа и видеокарты DirectX.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("dxdiag", "игры", "железо"), 211, 488,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING dxdiag
            ENTER
            """
        ),
        s(
            "app_winver_badge", "VerCheck", "Быстрое окно версии Windows (winver)",
            "Показывает аккуратное системное окно с точной версией и сборкой Windows.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("winver", "система", "утилита"), 163, 370,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING winver
            ENTER
            """
        ),
        s(
            "app_triple_chaos_launch", "ChaosTriad", "Тройной запуск: Paint + Calc + Charmap",
            "Одним залпом через CMD открывает три классические программы Windows сразу.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "хаос", "окна"), 246, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /c "start mspaint & start calc & start charmap"
            ENTER
            """
        ),
        s(
            "app_control_panel", "OldSchoolWin", "Классическая Панель управления",
            "Открывает старую добрую Панель управления Windows в одно движение.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("control", "windows", "утилита"), 154, 340,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING control
            ENTER
            """
        ),
        s(
            "app_resmon_monitor", "SysPulse", "Монитор ресурсов (CPU/RAM/Сеть)",
            "Открывает профессиональный системный монитор ресурсов Windows (resmon).",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("resmon", "монитор", "утилита"), 218, 495,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING resmon
            ENTER
            """
        ),
        s(
            "app_cleanmgr_disk", "SpringClean", "Мастер очистки диска",
            "Открывает стандартный инструмент безопасной очистки временных файлов Windows.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("очистка", "диск", "утилита"), 182, 412,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cleanmgr
            ENTER
            """
        ),
        s(
            "app_emoji_party", "EmojiStorm", "Открыть панель эмодзи (Win + .)",
            "Вызывает системную панель смайликов Windows, вводит пару символов и закрывает.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("эмодзи", "пранк", "клавиши"), 197, 455,
            """
            DELAY 400
            GUI .
            DELAY 700
            STRING duck
            DELAY 500
            ENTER
            """
        ),
        s(
            "app_screenshot_snip", "SnipHero", "Мгновенный скриншот области (Win+Shift+S)",
            "Запускает встроенный инструмент выделения области экрана на Windows 10/11.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("скриншот", "горячие клавиши", "утилита"), 234, 540,
            """
            DELAY 350
            GUI SHIFT s
            """
        ),
        s(
            "app_devmgmt_check", "DriverSpy", "Диспетчер устройств (HID и Bluetooth)",
            "Открывает Диспетчер устройств Windows, где видны все подключённые клавиатуры и адаптеры.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("драйверы", "hid", "windows"), 209, 460,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING devmgmt.msc
            ENTER
            """
        ),

        // === WINDOW MANAGEMENT & DESKTOP PRANKS ===
        s(
            "win_tab_close_reopen", "TabScare", "Пранк «Закрыл вкладку... и вернул!»",
            "Пугает друга закрытием текущей вкладки браузера (Ctrl+W), выжидает 1.5с и воскрешает её (Ctrl+Shift+T)!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "пранк", "горячие клавиши"), 398, 910,
            """
            DELAY 400
            CTRL w
            DELAY 1500
            CTRL SHIFT t
            """
        ),
        s(
            "win_snap_pingpong", "WindowDance", "Танцы активного окна (Win + Стрелки)",
            "Швыряет текущее окно влево, вправо, вверх на весь экран и обратно — выглядит как танец!",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("окна", "танец", "хаос"), 273, 620,
            """
            DELAY 350
            GUI LEFT
            DELAY 450
            GUI RIGHT
            DELAY 450
            GUI UP
            DELAY 450
            GUI DOWN
            """
        ),
        s(
            "win_virtual_desktop_hop", "GhostDesktop", "Прыжок на другой рабочий стол",
            "Создаёт иллюзию, что все окна исчезли, переключившись на соседний рабочий стол (Ctrl+Win+Right) и обратно.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("рабочий стол", "пранк", "windows"), 315, 725,
            """
            DELAY 400
            CTRL GUI RIGHT
            DELAY 1400
            CTRL GUI LEFT
            """
        ),
        s(
            "win_task_view_peek", "Overview28", "Панорама всех открытых окон (Win+Tab)",
            "Открывает обзор всех рабочих столов и окон Windows, затем красиво возвращает обратно.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("окна", "обзор", "горячие клавиши"), 167, 380,
            """
            DELAY 350
            GUI TAB
            DELAY 1500
            ESC
            """
        ),
        s(
            "win_fullscreen_shock", "TheaterMode", "Внезапный полный экран (F11)",
            "Разворачивает браузер или плеер во весь экран (F11) — удобно для фильмов и пранков!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("f11", "экран", "тв"), 214, 490,
            """
            DELAY 350
            F11
            """
        ),
        s(
            "win_zoom_giant", "GiantText", "Гигантский масштаб в браузере (Ctrl + +)",
            "Увеличивает масштаб страницы в браузере 4 раза подряд — буквы становятся огромными!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("масштаб", "браузер", "пранк"), 259, 595,
            """
            DELAY 350
            CTRL =
            DELAY 200
            CTRL =
            DELAY 200
            CTRL =
            DELAY 200
            CTRL =
            """
        ),
        s(
            "win_zoom_reset", "NormalZoom", "Вернуть нормальный масштаб (Ctrl + 0)",
            "Мгновенно сбрасывает масштаб страницы в браузере обратно на 100%.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("масштаб", "браузер", "утилита"), 189, 435,
            """
            DELAY 300
            CTRL 0
            """
        ),
        s(
            "win_alt_tab_carousel", "AppRoulette", "Рулетка переключения окон (Alt+Tab)",
            "Несколько раз переключает активные приложения по кругу — весёлая карусель окон.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("alt+tab", "хаос", "окна"), 204, 468,
            """
            DELAY 400
            ALT TAB
            DELAY 500
            ALT TAB
            DELAY 500
            ALT TAB
            """
        ),
        s(
            "win_boss_key_hide", "BossKey", "Кнопка «Шеф идёт!» (Win + M)",
            "Мгновенно сворачивает все окна на рабочий стол одной командой.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("свернуть", "рабочий стол", "утилита"), 248, 575,
            """
            DELAY 250
            GUI m
            """
        ),
        s(
            "win_capslock_disco", "BlinkLED", "Дискотека индикатора CapsLock",
            "Мигает клавишей CapsLock на физической клавиатуре подключённого ПК 6 раз подряд!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("capslock", "led", "прикол"), 305, 710,
            """
            DELAY 300
            CAPSLOCK
            DELAY 200
            CAPSLOCK
            DELAY 200
            CAPSLOCK
            DELAY 200
            CAPSLOCK
            DELAY 200
            CAPSLOCK
            DELAY 200
            CAPSLOCK
            """
        ),

        // === CREATIVE CMD & POWERSHELL VISUAL SHOWS / DIAGNOSTICS ===
        s(
            "cmd_battery_report", "PowerDoctor", "Отчёт о здоровье батареи ноутбука",
            "Генерирует официальный HTML-отчёт о износе аккумулятора через powercfg и открывает его в браузере!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "батарея", "ноутбук"), 378, 860,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /c "powercfg /batteryreport /output %TEMP%\bat.html & start %TEMP%\bat.html"
            ENTER
            """
        ),
        s(
            "cmd_top_ram_hogs", "MemSheriff", "Топ-10 программ, съевших оперативку",
            "Запускает PowerShell-таблицу самых прожорливых по памяти процессов (привет, браузер Chrome!).",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "память", "диагностика"), 324, 745,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-Process | Sort-Object WS -Descending | Select-Object -First 10 Name,@{N='MB';E={[math]::Round(${'$'}_.WS/1MB,1)}} | Format-Table -AutoSize"
            ENTER
            """
        ),
        s(
            "cmd_disk_free_bars", "StorageRadar", "Сколько места осталось на дисках",
            "Выводит красивую таблицу свободного и занятого места на всех дисках через PowerShell.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "диски", "утилита"), 241, 550,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-PSDrive -PSProvider FileSystem | Select Name,@{N='FreeGB';E={[math]::Round(${'$'}_.Free/1GB,2)}},@{N='UsedGB';E={[math]::Round(${'$'}_.Used/1GB,2)}} | Format-Table"
            ENTER
            """
        ),
        s(
            "cmd_uptime_check", "SleepJudge", "Сколько дней ПК работает без перезагрузки",
            "Показывает точное время беспрерывной работы Windows и шутит, что пора бы отдохнуть.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "uptime", "юмор"), 268, 608,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}up=(Get-Date)-(Get-CimInstance Win32_OperatingSystem).LastBootUpTime; Write-Host ('PC Uptime: ' + [math]::Round(${'$'}up.TotalHours,1) + ' hours! Go touch grass!') -ForegroundColor Yellow"
            ENTER
            """
        ),
        s(
            "cmd_wifi_ssids_safe", "WifiScanner", "Список сохранённых Wi-Fi сетей (без паролей)",
            "Показывает в CMD имена Wi-Fi сетей, которые помнит компьютер (строго безопасно, без вывода ключей).",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "wifi", "сеть"), 255, 588,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title SAVED_WIFI_LIST & netsh wlan show profiles"
            ENTER
            """
        ),
        s(
            "cmd_rainbow_banner", "ColorStorm", "Мигающая радуга в CMD",
            "Быстро переливает экран CMD разными неоновыми цветами и рисует кибер-приветствие!",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "радуга", "неон"), 291, 675,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "title RAINBOW_DUCK & color 0a & echo QUACK 1 & ping -n 2 127.0.0.1 >nul & color 0d & echo QUACK 2 & ping -n 2 127.0.0.1 >nul & color 0e & echo CYBER DUCK!"
            ENTER
            """
        ),
        s(
            "cmd_fake_mars_rover", "MarsLab", "Телеметрия марсохода в реальном времени",
            "Симулирует получение пакетов от марсохода Perseverance в окне терминала с паузами.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "космос", "марс"), 237, 520,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 06 & title MARS_ROVER_LINK & echo [UPLINK] Connecting to Mars... & ping -n 2 127.0.0.1 >nul & echo Temp: -63C | Dust: High | Duck Status: Happy"
            ENTER
            """
        ),
        s(
            "cmd_self_destruct_joke", "BoomJoke", "Псевдо-самоуничтожение с котёнком",
            "Включает красный экран, громко тикает отсчётом 3..2..1 и... открывает Paint вместо взрыва!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "пранк", "paint"), 342, 795,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0c & title ALERT_TIMER & echo SELF-PRANK IN 3... & ping -n 2 127.0.0.1 >nul & echo 2... 1... SURPRISE! & start mspaint & exit"
            ENTER
            """
        ),
        s(
            "cmd_tree_fast_scroll", "HackerProp", "Киношный поток папок Users в CMD",
            "Быстро пролистывает структуру каталогов профиля пользователя зелёным шрифтом как в фильме «Матрица».",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "матрица", "дерево"), 261, 602,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 02 & title DATA_STREAM & tree %USERPROFILE%"
            ENTER
            """
        ),
        s(
            "cmd_scary_bios_sim", "DarkScreen28", "Мистический зелёный радар памяти",
            "Разворачивает консоль и печатает таинственные шестнадцатеричные адреса из легенд про серверную.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "хоррор", "hex"), 248, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & mode con: cols=68 lines=20 & echo [0xDEAD28] MEMORY ECHO DETECTED & ping -n 3 127.0.0.1 >nul & echo [0xCAFE00] Just kidding, keep coding!"
            ENTER
            """
        ),
        s(
            "cmd_ps_dice_roller", "DnD_Master", "Кубик удачи D20 в PowerShell",
            "Бросает 20-гранный кубик в окне PowerShell и объявляет критический успех или провал!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "игра", "рандом"), 219, 495,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}r=Get-Random -Min 1 -Max 21; Write-Host ('D20 Roll: ' + ${'$'}r) -ForegroundColor Cyan"
            ENTER
            """
        ),
        s(
            "cmd_ps_fortune_cookie", "CookieByte", "Печенье с предсказанием в терминале",
            "Выбирает случайное программистское предсказание на сегодня прямо в PowerShell!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "предсказание", "юмор"), 264, 588,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}f='Clean build today!','Coffee brings inspiration','Beware of missing semicolon','Today you are 10x dev'; ${'$'}f | Get-Random"
            ENTER
            """
        ),
        s(
            "cmd_ps_matrix_loop", "GreenRain", "Поток случайных бинарных цифр",
            "Печатает 25 строк кибер-шума 0 и 1 в ярко-зелёном окне PowerShell.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "матрица", "неон"), 298, 680,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..25 | ForEach-Object { ${'$'}s=''; 1..40 | % { ${'$'}s += (Get-Random -Min 0 -Max 2) }; Write-Host ${'$'}s -ForegroundColor Green; Start-Sleep -Milliseconds 60 }"
            ENTER
            """
        ),
        s(
            "cmd_ps_clipboard_echo", "ClipSpy", "Показать текст из буфера обмена",
            "Безопасно открывает PowerShell и выводит текущий текст из буфера обмена (удобно для отладки!).",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "буфер", "утилита"), 186, 415,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Write-Host 'Clipboard:' -ForegroundColor Yellow; Get-Clipboard"
            ENTER
            """
        ),
        s(
            "cmd_netstat_ports", "PortWatch", "Какие порты слушает компьютер",
            "Открывает CMD и показывает открытые локальные TCP-порты через netstat -an | findstr LISTENING.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "порты", "сеть"), 274, 630,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & title OPEN_PORTS & netstat -an | findstr LISTENING"
            ENTER
            """
        ),
        s(
            "cmd_dns_flush", "DnsMedic", "Быстрая очистка DNS-кэша (ipconfig /flushdns)",
            "Полезная команда для лечения сайтов, которые не обновляются из-за старого DNS.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "dns", "сеть"), 243, 558,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & ipconfig /flushdns"
            ENTER
            """
        ),
        s(
            "cmd_env_variables", "EnvViewer", "Показать переменные среды Windows",
            "Выводит PATH и системные переменные окружения в аккуратном окне командной строки.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "env", "разработка"), 159, 360,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0f & title ENV_VARS & set | sort"
            ENTER
            """
        ),
        s(
            "cmd_ghost_notepad_title", "GhostEditor", "Тайное письмо в Блокноте через CMD",
            "Создаёт временный текстовый файл с жутким стихотворением и сразу открывает его в Блокноте!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "блокнот", "хоррор"), 238, 540,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /c "echo Knock knock... who is typing on keyboard_28? > %TEMP%\ghost.txt & start notepad %TEMP%\ghost.txt"
            ENTER
            """
        ),
        s(
            "cmd_ascii_duck_art", "DuckArtist", "Огромная ASCII-утка в консоли CMD",
            "Рисует аккуратную ASCII-утку прямо в окне командной строки под лозунгом QUACK POWER.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "утка", "ascii"), 331, 760,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0e & title CYBER_DUCK & echo    __ & echo  _(o )__ & echo   ( ._> /  QUACK! & echo    `---'"
            ENTER
            """
        ),
        s(
            "cmd_fake_update_msg", "PatchPrank", "Шутка «Обновление утиного драйвера»",
            "Показывает прогресс в процентах в CMD: 10%... 50%... 100% — Уровень крутости повышен!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "пранк", "обновление"), 256, 580,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "10,35,68,99,100 | % { Write-Host ('Installing Duck Driver: ' + ${'$'}_ + '%') -ForegroundColor Cyan; Start-Sleep -Milliseconds 500 }; Write-Host 'SUCCESS: Max Awesomeness!' -ForegroundColor Green"
            ENTER
            """
        ),

        // === ANDROID / SMART TV / MULTI-DEVICE CONTROLS ===
        s(
            "tv_youtube_search", "SmartRemote", "Smart TV / ПК: Поиск котиков на YouTube",
            "Нажимает поиск/фокус, открывает YouTube и вбивает запрос смешных видео про котов и уток.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("тв", "youtube", "пульт"), 267, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=funny+ducks+and+cats
            ENTER
            """
        ),
        s(
            "tv_dpad_dance", "TvWizard", "Навигация крестовиной по Smart TV",
            "Демонстрация управления телевизором или приставкой Android TV: вправо, вниз, назад и домой.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("тв", "навигация", "hid"), 192, 430,
            """
            DELAY 400
            RIGHT
            DELAY 300
            RIGHT
            DELAY 300
            DOWN
            DELAY 300
            ENTER
            """
        ),
        s(
            "phone_quick_home", "DroidPilot", "Телефон: Возврат на главный экран",
            "Отправляет системную команду HOME по Bluetooth HID подключённому смартфону или ТВ.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("телефон", "тв", "home"), 205, 470,
            """
            DELAY 300
            HOME
            """
        ),
        s(
            "phone_escape_back", "BackNinja", "Телефон / ТВ: Кнопка «Назад» 3 раза",
            "Отправляет серию нажатий ESC / Назад для быстрого выхода из меню на телефоне или приставке.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("телефон", "тв", "назад"), 176, 398,
            """
            DELAY 300
            ESC
            DELAY 250
            ESC
            DELAY 250
            ESC
            """
        ),

        // === LINUX & MACOS SPECIFIC FUN SCRIPTS ===
        s(
            "linux_cowsay_or_banner", "TuxNinja", "Linux: Терминальный баннер про утку",
            "На Linux открывает терминал (Ctrl+Alt+T) и рисует смешную рамку приветствия!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("linux", "терминал", "юмор"), 215, 480,
            """
            DELAY 400
            CTRL ALT t
            DELAY 750
            STRING printf "\n==== CYBER DUCK ON LINUX ====\n" && uname -a && df -h /
            ENTER
            """
        ),
        s(
            "linux_neofetch_flex", "ArchDuck", "Linux: Красивый neofetch / hostnamectl",
            "Открывает терминал Linux и запускает красивый системный экран информации.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("linux", "терминал", "утилита"), 249, 560,
            """
            DELAY 400
            CTRL ALT t
            DELAY 750
            STRING neofetch || hostnamectl
            ENTER
            """
        ),
        s(
            "linux_matrix_sim", "MatrixTux", "Linux: Зелёный поток hex в терминале",
            "На Linux открывает терминал и выводит яркий поток псевдослучайного кода.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("linux", "матрица", "терминал"), 228, 512,
            """
            DELAY 400
            CTRL ALT t
            DELAY 750
            STRING head -c 256 /dev/urandom | xxd
            ENTER
            """
        ),
        s(
            "mac_spotlight_calc", "AppleDuck", "macOS: Быстрый Spotlight + Калькулятор",
            "На MacBook нажимает Cmd+Space, открывает Калькулятор и считает 28 * 28!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("mac", "spotlight", "калькулятор"), 198, 445,
            """
            DELAY 400
            GUI SPACE
            DELAY 550
            STRING Calculator
            ENTER
            DELAY 800
            STRING 28*28=
            """
        ),
        s(
            "mac_terminal_say", "SiriDuck", "macOS: Говорящий терминал (say)",
            "На Mac открывает Spotlight -> Terminal и заставляет компьютер произнести шутку командой say!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("mac", "голос", "пранк"), 276, 610,
            """
            DELAY 400
            GUI SPACE
            DELAY 550
            STRING Terminal
            ENTER
            DELAY 900
            STRING say "Hello! Your Mac is controlled by keyboard twenty eight!"
            ENTER
            """
        ),

        // === PYTHON SANDBOX + REAL HID DISPATCH SCRIPTS ===
        s(
            "py_random_prank_site", "PyJoker", "Python: Случайный весёлый сайт на ПК",
            "Python выбирает 1 из 4 забавных сайтов и автоматически открывает его через Win+R на компьютере!",
            StoreCategory.PRANK, ScriptLanguage.PYTHON, listOf("python", "браузер", "пранк"), 341, 770,
            """
            import random
            import ducky

            sites = [
                "https://pointerpointer.com",
                "https://hackertyper.net",
                "https://chromedino.com",
                "https://theuselessweb.com"
            ]
            chosen = random.choice(sites)
            print("Открываю случайный сайт: " + chosen)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string(chosen)
            ducky.enter()
            """
        ),
        s(
            "py_random_voice_line", "PyVoice", "Python: Случайная голосовая фраза на ПК",
            "Скрипт в Python выбирает смешную или пугающую фразу и озвучивает её через динамики компьютера!",
            StoreCategory.FUNNY, ScriptLanguage.PYTHON, listOf("python", "голос", "пранк"), 312, 705,
            """
            import random
            import ducky

            lines = [
                "Warning! Coffee level critical!",
                "I am a keyboard twenty eight. Fear the duck!",
                "You forgot to close a bracket on line forty two.",
                "Have a wonderful and bug free day!"
            ]
            line = random.choice(lines)
            print("Озвучиваю: " + line)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("powershell -WindowStyle Hidden -Command \"(New-Object -ComObject SAPI.SpVoice).Speak('" + line + "')\"")
            ducky.enter()
            """
        ),
        s(
            "py_random_beep_chord", "PySynth", "Python: Генератор случайной мелодии на ПК",
            "Генерирует случайные ноты в диапазоне 400–1200 Гц и проигрывает их на системном звуке компьютера.",
            StoreCategory.CHAOS, ScriptLanguage.PYTHON, listOf("python", "звук", "рандом"), 234, 530,
            """
            import random
            import ducky

            f1 = random.randint(400, 900)
            f2 = random.randint(500, 1100)
            f3 = random.randint(600, 1300)
            print(f"Аккорд: {f1}, {f2}, {f3} Гц")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string(f"powershell -WindowStyle Hidden -Command \"[console]::beep({f1},180);[console]::beep({f2},180);[console]::beep({f3},320)\"")
            ducky.enter()
            """
        ),
        s(
            "py_deadline_calc", "SprintZero", "Python + CMD: Шанс выжить до дедлайна",
            "Считает количество чашек кофе и багов и выводит вердикт в красивом цветном окне CMD.",
            StoreCategory.FUNNY, ScriptLanguage.PYTHON, listOf("python", "cmd", "дедлайн"), 288, 660,
            """
            import random
            import ducky

            coffee = random.randint(1, 6)
            bugs = random.randint(1, 12)
            chance = max(10, min(99, coffee * 18 - bugs * 2))
            print(f"Кофе={coffee}, Баги={bugs}, Шанс={chance}%")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string(f"cmd /k \"color 0e & title DEADLINE_CALC & echo Coffee: {coffee} | Bugs: {bugs} | Survival Chance: {chance}%\"")
            ducky.enter()
            """
        ),
        s(
            "py_multi_app_studio", "DevOpsPy", "Python: Рабочий набор разработчика (CMD + Paint)",
            "Из песочницы Python запускает на компьютере CMD-диагностику и Paint для рисования архитектуры.",
            StoreCategory.UTILITY, ScriptLanguage.PYTHON, listOf("python", "cmd", "утилита"), 187, 420,
            """
            import ducky

            print("Запуск набора разработчика...")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("cmd /k \"color 0a & title DEV_KIT & start mspaint & ver & ipconfig\"")
            ducky.enter()
            """
        ),
        s(
            "py_spooky_countdown", "HorrorPy", "Python: Полночный отсчёт в красном CMD",
            "Делает отсчёт в приложении, затем открывает на ПК пугающее красное окно терминала.",
            StoreCategory.SCARY, ScriptLanguage.PYTHON, listOf("python", "cmd", "хоррор"), 256, 580,
            """
            import ducky

            for n in [3, 2, 1]:
                print(f"Осталось {n}...")
                ducky.delay(300)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("cmd /k \"color 04 & mode con: cols=56 lines=14 & echo [03:13] THE DUCK IS WATCHING YOU...\"")
            ducky.enter()
            """
        ),
        s(
            "py_horror_mirror", "GhostPy", "Python: Текстовый скример-череп в CMD",
            "Рисует в логе приложения предупреждение и запускает ASCII-череп в красном окне Windows.",
            StoreCategory.SCARY, ScriptLanguage.PYTHON, listOf("python", "cmd", "скример"), 273, 615,
            """
            import ducky

            print("Подготовка скримера...")
            ducky.delay(350)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("cmd /k \"color 0c & title BOO_28 & echo   / X  X \\ & echo   ^|  ()  ^|  BOO! & echo   \\______/\"")
            ducky.enter()
            """
        ),
        s(
            "py_luck_port", "PortPy", "Python: Порт удачи в терминале",
            "Генерирует случайный счастливый порт 1024–9999 и выводит его на экран компьютера.",
            StoreCategory.CHAOS, ScriptLanguage.PYTHON, listOf("python", "cmd", "порт"), 179, 390,
            """
            import random
            import ducky

            port = random.randint(1024, 9999)
            print(f"Твой порт удачи сегодня: :{port}")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string(f"cmd /k \"color 0d & title LUCKY_PORT & echo Lucky port today is :{port}\"")
            ducky.enter()
            """
        ),

        // === JAVASCRIPT SANDBOX + REAL HID SCRIPTS ===
        s(
            "js_open_excalidraw", "JsCoder", "JS: Быстрый запуск доски Excalidraw",
            "Из песочницы JavaScript открывает браузер с чистым холстом Excalidraw на подключённом ПК.",
            StoreCategory.UTILITY, ScriptLanguage.JAVASCRIPT, listOf("js", "браузер", "утилита"), 189, 430,
            """
            const url = "https://excalidraw.com";
            console.log("Открываю доску: " + url);
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string(url);
            ducky.enter();
            """
        ),
        s(
            "js_barrel_roll_prank", "JsPrank", "JS: Крутящийся Google-пранк",
            "Запускает через JavaScript пасхалку Google «do a barrel roll» прямо на экране ПК.",
            StoreCategory.PRANK, ScriptLanguage.JAVASCRIPT, listOf("js", "google", "пранк"), 267, 595,
            """
            console.log("Запуск вращения экрана Google!");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("https://www.google.com/search?q=do+a+barrel+roll");
            ducky.enter();
            """
        ),
        s(
            "js_cyber_weather", "JsWeather", "JS: Погода в терминале ASCII",
            "Через JavaScript запускает CMD и выводит минималистичный ASCII-прогноз погоды.",
            StoreCategory.UTILITY, ScriptLanguage.JAVASCRIPT, listOf("js", "cmd", "погода"), 221, 495,
            """
            console.log("Запрос погоды через CMD + curl...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("cmd /k \"color 0b & title JS_WEATHER & curl -s wttr.in/?0\"");
            ducky.enter();
            """
        ),
        s(
            "js_ghost_voice", "JsWhisper", "JS: Загадочный шёпот через динамики",
            "Скрипт JS запускает скрытый PowerShell и говорит вслух, что JavaScript захватил клавиатуру!",
            StoreCategory.SCARY, ScriptLanguage.JAVASCRIPT, listOf("js", "голос", "хоррор"), 248, 560,
            """
            const text = "JavaScript has entered the chat. Boo!";
            console.log("TTS: " + text);
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("powershell -WindowStyle Hidden -Command \"(New-Object -ComObject SAPI.SpVoice).Speak('" + text + "')\"");
            ducky.enter();
            """
        ),
        s(
            "js_hacker_typer_mode", "JsHack", "JS: Открыть симулятор хакера + F11",
            "Запускает сайт hackertyper.net и автоматически включает полноэкранный режим F11!",
            StoreCategory.FUNNY, ScriptLanguage.JAVASCRIPT, listOf("js", "браузер", "хакер"), 318, 730,
            """
            console.log("Включаю киношный режим хакера...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("https://hackertyper.net");
            ducky.enter();
            ducky.delay(1500);
            ducky.command("F11");
            """
        ),

        // === JSON MACRO PACKS ===
        s(
            "json_launch_calc_paint", "JsonOps", "JSON: Пакет запуска Calc + Paint + CMD",
            "Структурированный JSON-пакет, открывающий сразу три полезных программы.",
            StoreCategory.UTILITY, ScriptLanguage.JSON, listOf("json", "cmd", "утилита"), 195, 440,
            """
            {
              "name": "workspace_starter",
              "delayMs": 300,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING cmd /c \"start calc & start mspaint\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "json_voice_greeting", "JsonVoice", "JSON: Голосовое приветствие компьютера",
            "JSON-макрос, который заставляет компьютер вежливо поздороваться голосом.",
            StoreCategory.FUNNY, ScriptLanguage.JSON, listOf("json", "голос", "юмор"), 214, 488,
            """
            {
              "name": "voice_hello",
              "delayMs": 300,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING powershell -WindowStyle Hidden -Command \"(New-Object -ComObject SAPI.SpVoice).Speak('Welcome back, Commander!')\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "json_ram_audit", "JsonAudit", "JSON: Монитор памяти (TaskMgr + CMD)",
            "Запускает Диспетчер задач и окно CMD с проверкой сети в одном JSON-пакете.",
            StoreCategory.UTILITY, ScriptLanguage.JSON, listOf("json", "cmd", "диагностика"), 201, 465,
            """
            {
              "name": "full_sys_audit",
              "delayMs": 300,
              "commands": [
                "CTRL SHIFT ESC",
                "DELAY 800",
                "GUI r",
                "DELAY 550",
                "STRING cmd /k \"color 0a & title AUDIT & ipconfig\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "json_tab_scare_pack", "JsonPrank", "JSON: Шутка со сменой масштаба и вкладкой",
            "JSON-пакет для дружеского пранка: сворачивает окна, ждёт секунду и возвращает их на место!",
            StoreCategory.PRANK, ScriptLanguage.JSON, listOf("json", "пранк", "окна"), 229, 512,
            """
            {
              "name": "window_peek_prank",
              "delayMs": 300,
              "commands": [
                "GUI d",
                "DELAY 1000",
                "GUI d"
              ]
            }
            """
        ),
        s(
            "json_dino_game_pack", "JsonGame", "JSON: Запуск игры с динозавром",
            "JSON-сценарий для моментального старта Chrome Dino с переходом на полный экран.",
            StoreCategory.FUNNY, ScriptLanguage.JSON, listOf("json", "игра", "браузер"), 246, 560,
            """
            {
              "name": "dino_quick_start",
              "delayMs": 350,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING https://chromedino.com",
                "ENTER",
                "DELAY 1400",
                "SPACE"
              ]
            }
            """
        ),

        // === AUTOMATION TXT SCENARIOS ===
        s(
            "txt_morning_routine", "TxtFlow", "TXT: Утренний старт рабочего дня",
            "Открывает календарь/погоду, заметки и играет приветственную фанфару.",
            StoreCategory.UTILITY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "утро", "утилита"), 184, 412,
            """
            # Утренний сценарий
            LOG Запуск утреннего рабочего набора...
            WAIT 300
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title GOOD_MORNING & curl -s wttr.in/?0"
            ENTER
            """
        ),
        s(
            "txt_midnight_ghost", "TxtHorror", "TXT: Страшный шёпот 03:33 + CMD",
            "Записывает лог в студию и запускает мрачный красный CMD с таинственным таймером.",
            StoreCategory.SCARY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "хоррор", "cmd"), 219, 490,
            """
            # Ночной призрак 03:33
            LOG Инициализация полуночного сигнала...
            WAIT 400
            GUI r
            DELAY 550
            STRING cmd /k "color 04 & title MIDNIGHT_333 & echo [03:33] Something knocked inside your SSD..."
            ENTER
            """
        ),
        s(
            "txt_coffee_order", "TxtJoke", "TXT: Манифест кофемана на экран",
            "Открывает жёлтый CMD и вешает на видное место сообщение про срочную заправку кофе.",
            StoreCategory.FUNNY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "кофе", "cmd"), 198, 455,
            """
            # Кофе-манифест
            LOG Проверка уровня кофеина...
            WAIT 300
            GUI r
            DELAY 550
            STRING cmd /k "color 0e & title COFFEE_PROTOCOL & echo WARNING: Low coffee level! Refill mug now!"
            ENTER
            """
        ),
        s(
            "txt_tv_couch_mode", "TxtRemote", "TXT: Диванный режим YouTube для ТВ/ПК",
            "Открывает YouTube Lo-Fi на экране и переводит окно в полноэкранный режим.",
            StoreCategory.FUNNY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "youtube", "тв"), 212, 478,
            """
            # Диванный режим Lo-Fi
            LOG Запуск уютного фона...
            WAIT 350
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=lofi+hip+hop+radio
            ENTER
            DELAY 1600
            F11
            """
        ),

        // === MORE WILD PRANKS, FUNNY IDEAS, USEFUL ACTIONS (50+ MORE TO REACH 130 TOTAL) ===
        s(
            "prank_notepad_typing_ghost", "GhostAuthor", "Синхронный призрак в новом Блокноте",
            "Открывает чистый Блокнот, выдерживает паузу и сам начинает печатать советы от имени ПК!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("блокнот", "призрак", "пранк"), 312, 710,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING notepad
            ENTER
            DELAY 900
            STRING Hello human... I am your computer.
            ENTER
            DELAY 700
            STRING Please clean my keyboard, there are cookie crumbs inside!
            ENTER
            """
        ),
        s(
            "prank_fake_bsod_web", "CrashJoke", "Киношный синий экран в браузере (F11)",
            "Открывает безопасную веб-страницу с шутливым экраном обновления и жмёт F11 (выход — Esc/F11)!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("пранк", "f11", "браузер"), 425, 960,
            """
            REM Выход из полного экрана: F11 или Alt+F4
            DELAY 400
            GUI r
            DELAY 550
            STRING https://fakeupdate.net/win10ue/
            ENTER
            DELAY 1500
            F11
            """
        ),
        s(
            "prank_fake_matrix_web", "NeonWeb", "Онлайн-матрица во весь экран (F11)",
            "Открывает интерактивный дождь Матрицы в браузере и разворачивает его на весь монитор!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("матрица", "f11", "браузер"), 378, 845,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://rezmason.github.io/matrix/
            ENTER
            DELAY 1600
            F11
            """
        ),
        s(
            "prank_gravity_google", "GravityOps", "Гравитация сломала Google (Mr.Doob)",
            "Открывает легендарный сайт, где весь логотип и кнопки Google падают вниз под действием гравитации!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("google", "гравитация", "пранк"), 410, 915,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://mrdoob.com/projects/chromeexperiments/google-gravity/
            ENTER
            """
        ),
        s(
            "prank_dvd_screensaver", "BouncingDVD", "Прыгающий логотип DVD во весь экран",
            "Запускает вечный залипательный экран со старым логотипом DVD — ждём, когда попадёт ровно в угол!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("dvd", "экран", "f11"), 364, 830,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.bouncingdvdlogo.com
            ENTER
            DELAY 1400
            F11
            """
        ),
        s(
            "prank_sand_physics", "SandBox28", "Песочница физики песка и огня",
            "Открывает расслабляющую игру в браузере с падающим неоновым песком, водой и огнём.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "браузер", "релакс"), 247, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://sandspiel.club
            ENTER
            """
        ),
        s(
            "prank_infinite_craft", "CraftDuck", "Алхимия всего на свете (Infinite Craft)",
            "Открывает культовую веб-игру про скрещивание стихий от воды до кибер-уток!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "браузер", "юмор"), 292, 670,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://neal.fun/infinite-craft/
            ENTER
            """
        ),
        s(
            "prank_deep_sea_scroll", "OceanDepth", "Путешествие на дно океана (The Deep Sea)",
            "Открывает потрясающий интерактивный сайт, где скроллом опускаешься на 10 км в бездну океана.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "океан", "красиво"), 276, 635,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://neal.fun/deep-sea/
            ENTER
            """
        ),
        s(
            "prank_draw_perfect_circle", "CircleDuel", "Челлендж: нарисуй идеальный круг",
            "Открывает мини-игру для битвы с друзьями — кто точнее нарисует круг мышкой или тачпадом!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "мышь", "челлендж"), 311, 700,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://neal.fun/perfect-circle/
            ENTER
            """
        ),
        s(
            "prank_spend_billion", "BillionShop", "Потрать 100 миллиардов виртуально",
            "Забавный сайт-симулятор, где можно накупить яхт, ракет и резиновых уток на миллиарды!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "юмор", "браузер"), 289, 660,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://neal.fun/spend/
            ENTER
            """
        ),
        s(
            "prank_radio_garden", "WorldRadio", "Радио со всей планеты Земля (Radio Garden)",
            "Открывает интерактивный 3D-глобус, на котором можно слушать живое радио любого города мира.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("радио", "музыка", "глобус"), 305, 695,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://radio.garden
            ENTER
            """
        ),
        s(
            "prank_flight_radar", "SkyWatcher", "Все самолёты в небе прямо сейчас",
            "Открывает карту живых авиарейсов над вашим городом в реальном времени.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("карта", "самолёты", "браузер"), 254, 575,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.flightradar24.com
            ENTER
            """
        ),
        s(
            "prank_iss_live_cam", "OrbitDuck", "Прямой эфир с орбиты Земли (МКС)",
            "Открывает карту и трекер Международной космической станции прямо над планетой!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("космос", "мкс", "браузер"), 241, 540,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.astroviewer.net/iss/en/
            ENTER
            """
        ),
        s(
            "prank_earth_wind_map", "WindFlow", "Живая 3D-карта ветров всей Земли",
            "Открывает гипнотическую неоновую карту воздушных потоков и ураганов на планете.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("карта", "неон", "космос"), 267, 608,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://earth.nullschool.net
            ENTER
            DELAY 1500
            F11
            """
        ),
        s(
            "prank_cyber_threat_map", "CyberGlobe", "Неоновая карта кибер-активности мира",
            "Создаёт антураж настоящего кибер-штаба на экране монитора или телевизора (F11)!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("киберпанк", "карта", "f11"), 389, 880,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://cybermap.kaspersky.com
            ENTER
            DELAY 1800
            F11
            """
        ),
        s(
            "prank_monkeytype_test", "TypeSpeed", "Тренажёр скорости печати (Monkeytype)",
            "Запускает крутой тёмный тест скорости печати, чтобы проверить, кто быстрее: ты или Bluetooth HID!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("печать", "тест", "браузер"), 298, 675,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://monkeytype.com
            ENTER
            """
        ),
        s(
            "prank_typing_race_demo", "BotTypist", "Демонстрация сверхбыстрого набора текста",
            "Открывает чистый Блокнот и мгновенно печатает целую поэму со скоростью кибер-бота.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("печать", "блокнот", "скорость"), 192, 435,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING notepad
            ENTER
            DELAY 800
            STRING Quack! Keyboard_28 types faster than light: 01010101 DuckyScript Studio POWER!
            ENTER
            """
        ),
        s(
            "prank_calc_1337", "MathHacker", "Калькулятор считает 1337!",
            "Открывает калькулятор Windows и сам вводит 1000 + 337 = 1337!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("калькулятор", "1337", "пранк"), 256, 580,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING calc
            ENTER
            DELAY 1000
            STRING 1000+337=
            """
        ),
        s(
            "prank_calc_duck_math", "MathDuck", "Калькулятор считает 42 * 28",
            "Открывает системный калькулятор и проверяет, сколько будет Главный Ответ Вселенной на 28.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("калькулятор", "юмор", "windows"), 167, 378,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING calc
            ENTER
            DELAY 1000
            STRING 42*28=
            """
        ),
        s(
            "prank_explorer_downloads", "LootCheck", "Открыть папку «Загрузки» (Win+R)",
            "Мгновенно открывает папку Загрузки, где копятся забытые архивы и инсталляторы.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("проводник", "загрузки", "утилита"), 174, 390,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING shell:Downloads
            ENTER
            """
        ),
        s(
            "prank_explorer_startup_folder", "BootCheck", "Открыть папку автозагрузки Windows",
            "Открывает папку shell:startup, чтобы проверить, какие программы запускаются при старте ПК.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("автозагрузка", "проводник", "утилита"), 229, 518,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING shell:startup
            ENTER
            """
        ),
        s(
            "prank_settings_display", "ScreenConfig", "Быстрые настройки экрана и разрешения",
            "Открывает параметры экрана Windows — удобно при подключении к телевизору или второму монитору.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("экран", "тв", "настройки"), 215, 480,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING explorer ms-settings:display
            ENTER
            """
        ),
        s(
            "prank_settings_sound", "AudioCheck", "Быстрые настройки звука и колонок",
            "Открывает панель выбора динамиков, наушников или звука на подключённом телевизоре.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "тв", "настройки"), 184, 418,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING explorer ms-settings:sound
            ENTER
            """
        ),
        s(
            "prank_win_explorer_twice", "WindowEcho", "Эффект «Двойного Проводника» (Win+E)",
            "Дважды открывает Проводник с разной привязкой к левому и правому краю экрана — удобно для копирования файлов!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("проводник", "окна", "утилита"), 238, 535,
            """
            DELAY 350
            GUI e
            DELAY 700
            GUI LEFT
            DELAY 400
            GUI e
            DELAY 700
            GUI RIGHT
            """
        ),
        s(
            "prank_clipboard_history", "ClipVault", "Открыть историю буфера обмена (Win+V)",
            "Показывает встроенную историю последних скопированных текстов и картинок Windows.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("буфер", "горячие клавиши", "утилита"), 241, 550,
            """
            DELAY 300
            GUI v
            """
        ),
        s(
            "prank_windows_terminal", "WtLauncher", "Запуск современного Windows Terminal (wt)",
            "Открывает красивый новый терминал Windows (wt) с разноцветным приветствием.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("терминал", "wt", "windows"), 267, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING wt
            ENTER
            DELAY 900
            STRING echo "DuckyScript Studio connected to Windows Terminal!"
            ENTER
            """
        ),
        s(
            "prank_cmd_starwars_ascii", "AsciiCinema", "Звёздные войны в терминале (curl/telnet)",
            "Пытается подключиться к знаменитому ASCII-мультфильму Star Wars через CMD или выводит памятку.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "ascii", "кино"), 312, 705,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0e & title ASCII_CINEMA & echo Opening ASCII Star Wars stream... & curl -s ascii.live/can-you-hear-me || echo Try: ascii.live/parrot"
            ENTER
            """
        ),
        s(
            "prank_cmd_party_parrot", "ParrotLive", "Танцующий радужный попугай в CMD!",
            "Загружает бесконечного танцующего ASCII-попугая прямо в окне CMD через curl ascii.live/parrot!",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "попугай", "мем"), 452, 1020,
            """
            REM Нажмите Ctrl+C в окне CMD, чтобы остановить танцующего попугая
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "title PARTY_PARROT & curl ascii.live/parrot"
            ENTER
            """
        ),
        s(
            "prank_cmd_nyan_ascii", "AsciiNyan", "ASCII Nyan Cat в окне терминала!",
            "Показывает анимированного Nyan Cat прямо в текстовом терминале через ascii.live/nyan!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "кот", "анимация"), 401, 895,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "title ASCII_NYAN & curl ascii.live/nyan"
            ENTER
            """
        ),
        s(
            "prank_cmd_rick_ascii", "RickTerminal", "Танцующий Рик в терминале CMD!",
            "Легендарный танец в текстовой графике внутри обычной командной строки (ascii.live/rick)!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "пранк", "анимация"), 438, 980,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "title NEVER_GONNA_GIVE & curl ascii.live/rick"
            ENTER
            """
        ),
        s(
            "prank_cmd_donut_3d", "MathDonut", "Крутящийся 3D-пончик в CMD!",
            "Знаменитый математический 3D-пончик из символов ASCII крутится прямо в окне CMD!",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "3d", "анимация"), 377, 860,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title SPINNING_DONUT & curl ascii.live/donut"
            ENTER
            """
        ),
        s(
            "prank_cmd_forrest_ascii", "RunTerminal", "Бегущий Форрест в командной строке",
            "Анимация бегущего человечка в терминале Windows через ascii.live/forrest.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "анимация", "юмор"), 264, 595,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "title RUN_CMD_RUN & curl ascii.live/forrest"
            ENTER
            """
        ),
        s(
            "prank_cmd_earth_spin", "PlanetCLI", "Вращающийся земной шар в CMD",
            "Показывает 3D-глобус из символов ASCII, который крутится в окне командной строки!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "земля", "анимация"), 329, 750,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & title SPINNING_EARTH & curl ascii.live/earth"
            ENTER
            """
        ),
        s(
            "prank_cmd_spooky_eye", "WatcherCLI", "Мистический глаз в консоли",
            "Открывает узкое окно терминала и запускает гипнотическую ASCII-анимацию.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "хоррор", "анимация"), 287, 648,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 04 & title THE_EYE_28 & curl ascii.live/knot"
            ENTER
            """
        ),
        s(
            "prank_cmd_clock_big", "ClockNode", "Цифровые часы реального времени в CMD",
            "Превращает окно терминала в стильные киберпанк-часы, обновляющиеся каждую секунду!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "часы", "киберпанк"), 341, 780,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "while(${'$'}true){ cls; Write-Host ('=== ' + (Get-Date -Format 'HH:mm:ss') + ' ===') -ForegroundColor Cyan; Start-Sleep 1 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_cpu_bar", "CpuGraph", "Живой график загрузки CPU в PowerShell",
            "Каждую секунду рисует полосу загрузки процессора в зелёном/красном цвете прямо в терминале!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "cpu", "монитор"), 319, 730,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..20 | % { ${'$'}c=[int](Get-Counter '\Processor(_Total)\% Processor Time').CounterSamples.CookedValue; Write-Host ('CPU: ' + ('#'*([math]::Max(1,[math]::Round(${'$'}c/4)))) + ' ' + ${'$'}c + '%') -ForegroundColor Green; Start-Sleep 1 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_fake_compile", "BuildBoss", "Симулятор компиляции для отмазки от босса",
            "Бесконечно пишет важные строки сборки ядра в терминале — выглядит так, будто идёт мега-работа!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "работа", "пранк"), 362, 825,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..30 | % { Write-Host ('[BUILD ' + ${'$'}_ + '/30] Compiling quantum duck module 0x' + (Get-Random -Min 1000 -Max 9999)) -ForegroundColor Cyan; Start-Sleep -Milliseconds 350 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_typewriter_story", "StoryBot", "Страшная история с эффектом печатной машинки",
            "Печатает короткую жуткую историю по одной букве прямо в консоли PowerShell с озвучкой писков.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "история", "хоррор"), 276, 630,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}s='03:13... Nobody is home... Who typed this?'; ${'$'}s.ToCharArray() | % { Write-Host ${'$'}_ -NoNewline -ForegroundColor Red; Start-Sleep -Milliseconds 85 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_compliment_bot", "KindDuck", "Генератор комплиментов программисту",
            "Открывает яркое голубое окно PowerShell и искренне хвалит автора кода за прямые руки!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "добро", "юмор"), 291, 668,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Write-Host 'YOU ARE AN AMAZING DEVELOPER! ZERO BUGS AHEAD!' -ForegroundColor Cyan"
            ENTER
            """
        ),
        s(
            "prank_browser_new_incognito", "SecretTab", "Быстрое приватное окно браузера (Ctrl+Shift+N)",
            "Нажимает Ctrl+Shift+N для моментального открытия приватной вкладки и вводит поиск рецепта пиццы!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "пицца", "юмор"), 214, 490,
            """
            DELAY 350
            CTRL SHIFT n
            DELAY 700
            STRING best homemade pizza recipe
            ENTER
            """
        ),
        s(
            "prank_browser_reopen_3_tabs", "TabWizard", "Воскресить 3 последние закрытые вкладки",
            "Трижды подряд жмёт Ctrl+Shift+T — спасение, если случайно закрыл весь браузер!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "вкладки", "утилита"), 259, 595,
            """
            DELAY 350
            CTRL SHIFT t
            DELAY 250
            CTRL SHIFT t
            DELAY 250
            CTRL SHIFT t
            """
        ),
        s(
            "prank_browser_search_duck", "DuckSearch", "Поисковик DuckDuckGo в новом окне",
            "Открывает поисковик с самым правильным логотипом утки и ищет мемы про программистов.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "утка", "мемы"), 203, 465,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://duckduckgo.com/?q=programmer+duck+memes
            ENTER
            """
        ),
        s(
            "prank_cmd_ping_google_dns", "DnsRadar", "Пинг DNS 8.8.8.8 и 1.1.1.1 в CMD",
            "Проверяет реальный отклик интернета до серверов Google и Cloudflare одной командой CMD.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "ping", "сеть"), 287, 650,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & title PING_CHECK & ping -n 2 8.8.8.8 & ping -n 2 1.1.1.1"
            ENTER
            """
        ),
        s(
            "prank_cmd_tracert_duck", "RouteTrace", "Трассировка пути пакетов до duckduckgo.com",
            "Открывает командную строку и показывает все узлы интернета на пути к сайту уток.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "tracert", "сеть"), 176, 395,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title TRACERT_DUCK & tracert -d -h 10 duckduckgo.com"
            ENTER
            """
        ),
        s(
            "prank_cmd_installed_apps", "AppCensus", "Список программ через winget list",
            "Выводит аккуратный список установленных программ на ПК через встроенный менеджер пакетов Windows.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "winget", "программы"), 248, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0f & title INSTALLED_APPS & winget list"
            ENTER
            """
        ),
        s(
            "prank_cmd_gpu_info", "GpuSpy", "Название видеокарты и объём видеопамяти",
            "Спрашивает у Windows точную модель видеокарты и разрешение экрана через PowerShell CIM.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "видеокарта", "железо"), 267, 608,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-CimInstance Win32_VideoController | Select Name,CurrentHorizontalResolution,CurrentVerticalResolution"
            ENTER
            """
        ),
        s(
            "prank_cmd_bios_age", "BiosChrono", "Дата выпуска BIOS материнской платы",
            "Показывает в PowerShell версию и дату выпуска прошивки материнской платы ПК.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "bios", "железо"), 165, 370,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-CimInstance Win32_BIOS | Select Manufacturer,SMBIOSBIOSVersion,ReleaseDate"
            ENTER
            """
        ),
        s(
            "prank_cmd_funny_error_popup", "PopupMaster", "Шутливое окно с предупреждением о коте",
            "Выводит настоящее системное диалоговое окно Windows MessageBox с надписью про кота!",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "окно", "пранк"), 412, 935,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('Detected a cat walking on your keyboard!', 'DuckyScript Alert', 'OK', 'Warning')"
            ENTER
            """
        ),
        s(
            "prank_cmd_scary_popup", "PhantomPopup", "Системное окно «Призрак в кэше»",
            "Выбрасывает настоящее окно Windows с ошибкой «Обнаружен призрак в секторе кэша #28»!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "окно", "хоррор"), 389, 875,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('Ghost found in cache sector 0x28. Give it coffee to proceed.', 'SYSTEM WHISPER', 'OK', 'Error')"
            ENTER
            """
        ),
        s(
            "prank_cmd_duck_popup", "QuackDialog", "Окно выбора «Крякнуть или кодить?»",
            "Создаёт на экране ПК симпатичный вопрос с кнопками Да / Нет от имени Кибер-Утки!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "окно", "утка"), 334, 760,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('Did you save your project today?', 'CyberDuck 28', 'YesNo', 'Question')"
            ENTER
            """
        ),
        s(
            "prank_cmd_10_notes_storm", "NoteStorm", "Открыть Блокнот с шуткой «Не забыть выспаться»",
            "Создаёт и сразу открывает записку на экране, чтобы программист не просидел до утра.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("блокнот", "сон", "юмор"), 188, 420,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /c "echo SLEEP CHECK: Go rest your eyes! > %TEMP%\sleep_note.txt & start notepad %TEMP%\sleep_note.txt"
            ENTER
            """
        ),
        s(
            "prank_cmd_date_time_check", "TimeLord", "Точное время, часовой пояс и календарь",
            "Быстро выводит точное время с миллисекундами и часовой пояс Windows в PowerShell.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "время", "утилита"), 149, 340,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-Date; Get-TimeZone"
            ENTER
            """
        ),
        s(
            "prank_python_dice_war", "PyGame", "Python: Битва костей (Утка против Бага)",
            "Python кидает кубики за Утку и за Баг, а результат печатает прямо в окне PowerShell!",
            StoreCategory.FUNNY, ScriptLanguage.PYTHON, listOf("python", "игра", "powershell"), 256, 580,
            """
            import random
            import ducky

            duck_roll = random.randint(1, 6)
            bug_roll = random.randint(1, 6)
            winner = "DUCK WINS!" if duck_roll >= bug_roll else "BUG ESCAPED!"
            print(f"Утка={duck_roll} vs Баг={bug_roll} -> {winner}")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string(f"cmd /k \"color 0e & title DICE_BATTLE & echo Duck={duck_roll} vs Bug={bug_roll} -> {winner}\"")
            ducky.enter()
            """
        ),
        s(
            "prank_python_popup_custom", "PyBox", "Python: Случайное всплывающее окно Windows",
            "Генерирует шутку в Python и показывает её как настоящее всплывающее окно на компьютере!",
            StoreCategory.PRANK, ScriptLanguage.PYTHON, listOf("python", "окно", "пранк"), 318, 725,
            """
            import random
            import ducky

            jokes = [
                "Your mouse needs a nap!",
                "Duck mode activated successfully.",
                "Caution: extreme coding speed detected!"
            ]
            msg = random.choice(jokes)
            print("Показываю окно: " + msg)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("powershell -WindowStyle Hidden -Command \"Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('" + msg + "', 'PyDuck28')\"")
            ducky.enter()
            """
        ),
        s(
            "prank_python_open_matrix", "PyMatrix", "Python: Выбор стиля матрицы на экране",
            "Выбирает веб-матрицу или терминал и открывает полноэкранное шоу на ПК.",
            StoreCategory.SCARY, ScriptLanguage.PYTHON, listOf("python", "матрица", "браузер"), 279, 640,
            """
            import ducky

            print("Активация веб-матрицы...")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("https://rezmason.github.io/matrix/")
            ducky.enter()
            ducky.delay(1500)
            ducky.command("F11")
            """
        ),
        s(
            "prank_python_wifi_ping", "PyNet", "Python: Быстрый пинг Google + Cloudflare",
            "Автоматизирует запуск диагностики сети CMD прямо из Python-скрипта.",
            StoreCategory.UTILITY, ScriptLanguage.PYTHON, listOf("python", "cmd", "сеть"), 204, 468,
            """
            import ducky

            print("Старт сетевого теста...")
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("cmd /k \"color 0a & title PY_NET_CHECK & ping -n 2 8.8.8.8 & ping -n 2 1.1.1.1\"")
            ducky.enter()
            """
        ),
        s(
            "prank_js_popup_toast", "JsAlert", "JS: Всплывающее окно с шуткой на ПК",
            "Скрипт JavaScript открывает реальное окно Windows MessageBox с весёлым текстом.",
            StoreCategory.PRANK, ScriptLanguage.JAVASCRIPT, listOf("js", "окно", "пранк"), 238, 540,
            """
            const msg = "Hello from JavaScript via keyboard_28!";
            console.log(msg);
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("powershell -WindowStyle Hidden -Command \"Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('" + msg + "', 'JS Studio')\"");
            ducky.enter();
            """
        ),
        s(
            "prank_js_dvd_tv", "JsBouncer", "JS: Залипательный DVD-логотип на ТВ/мониторе",
            "Открывает на компьютере или смарт-ТВ скачущий логотип DVD во весь экран.",
            StoreCategory.FUNNY, ScriptLanguage.JAVASCRIPT, listOf("js", "dvd", "тв"), 267, 602,
            """
            console.log("Запуск DVD заставки...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("https://www.bouncingdvdlogo.com");
            ducky.enter();
            ducky.delay(1400);
            ducky.command("F11");
            """
        ),
        s(
            "prank_js_parrot_cmd", "JsParrot", "JS: Танцующий попугай в терминале",
            "Из песочницы JS открывает командную строку и запускает цветного ASCII-попугая!",
            StoreCategory.CHAOS, ScriptLanguage.JAVASCRIPT, listOf("js", "cmd", "попугай"), 312, 710,
            """
            console.log("Вызов радужного попугая...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("cmd /k \"title JS_PARROT & curl ascii.live/parrot\"");
            ducky.enter();
            """
        ),
        s(
            "prank_json_mario_coin", "JsonSound", "JSON: Звуковой сигнал монетки Mario",
            "Компактный JSON-профиль, издающий звук монетки из Mario через динамики ПК.",
            StoreCategory.FUNNY, ScriptLanguage.JSON, listOf("json", "звук", "игра"), 229, 512,
            """
            {
              "name": "mario_coin_beep",
              "delayMs": 300,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING powershell -WindowStyle Hidden -Command \"[console]::beep(988,100);[console]::beep(1319,450)\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "prank_json_horror_popup", "JsonBoo", "JSON: Внезапное окно страшилка на экране",
            "JSON-макрос, который показывает системное предупреждение про утку в оперативной памяти.",
            StoreCategory.SCARY, ScriptLanguage.JSON, listOf("json", "окно", "хоррор"), 246, 560,
            """
            {
              "name": "spooky_popup",
              "delayMs": 300,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING powershell -WindowStyle Hidden -Command \"Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('BOO! A cyber duck lives in your RAM!', 'Midnight Alert', 'OK', 'Warning')\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "prank_txt_party_parrot", "TxtParrot", "TXT: Танцующий попугай в терминале",
            "Текстовый макрос, запускающий весёлого попугая в командной строке Windows.",
            StoreCategory.CHAOS, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "cmd", "попугай"), 254, 578,
            """
            # Запуск танцующего попугая
            LOG Подключение к Party Parrot...
            WAIT 300
            GUI r
            DELAY 550
            STRING cmd /k "title TXT_PARROT & curl ascii.live/parrot"
            ENTER
            """
        ),
        s(
            "prank_txt_tts_hello", "TxtVoice", "TXT: Голосовой будильник на ПК",
            "Текстовый сценарий просит компьютер вслух напомнить о разминке для спины.",
            StoreCategory.UTILITY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "голос", "здоровье"), 175, 390,
            """
            # Напоминание о разминке
            LOG Озвучка напоминания...
            WAIT 300
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "(New-Object -ComObject SAPI.SpVoice).Speak('Time to stretch your back and drink water!')"
            ENTER
            """
        ),
        s(
            "prank_cmd_countdown_calc_joke", "NumWizard", "CMD + Калькулятор: Ответ 42",
            "Запускает PowerShell-обратный отсчёт 3..2..1, чтобы вычислить смысл жизни — и открывает 42!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "калькулятор", "42"), 215, 488,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /c "start calc"
            ENTER
            DELAY 1000
            STRING 6*7=
            """
        ),
        s(
            "prank_web_radio_lofi_tv", "ChillNode", "Lo-Fi музыка на экран Smart TV / ПК",
            "Быстро открывает популярный стрим Lo-Fi музыки и разворачивает окно на весь экран.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("музыка", "тв", "f11"), 271, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=lofi+girl+live
            ENTER
            DELAY 1500
            F11
            """
        ),
        s(
            "prank_web_clock_screensaver", "FlipClock", "Стильные перекидные часы (Fliqlo web)",
            "Превращает экран монитора или телевизора в минималистичные эстетичные часы на весь экран!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("часы", "f11", "тв"), 349, 805,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://flipclock.app
            ENTER
            DELAY 1400
            F11
            """
        ),
        s(
            "prank_web_space_3d", "SolarDuck", "Интерактивный 3D-космос NASA (Eyes)",
            "Открывает официальную 3D-модель Солнечной системы от NASA прямо в браузере!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("космос", "3d", "nasa"), 312, 720,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://eyes.nasa.gov/apps/solar-system/
            ENTER
            DELAY 1600
            F11
            """
        ),
        s(
            "prank_web_pixel_place", "PixelDuck", "Неоновая доска пиксель-арта (Pixilart)",
            "Открывает онлайн-редактор пиксель-арта для совместного рисования кибер-уток!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("пиксельарт", "браузер", "творчество"), 184, 412,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.pixilart.com/draw
            ENTER
            """
        ),
        s(
            "prank_web_moon_phase", "LunarOps", "Фаза Луны прямо сегодня",
            "Открывает интерактивную 3D-карту Луны от NASA для ночных хакеров.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("луна", "космос", "ночь"), 208, 470,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://moon.nasa.gov/moon-observation/daily-moon-guide/
            ENTER
            """
        ),
        s(
            "prank_cmd_folder_party", "DiskParty", "Цветная сводка дисков через WMIC/PowerShell",
            "Показывает серийные номера и тома дисков в разноцветном терминале.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "диски", "утилита"), 163, 365,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-Volume | Format-Table DriveLetter,FileSystemLabel,SizeRemaining,Size -AutoSize"
            ENTER
            """
        ),
        s(
            "prank_cmd_usb_history", "UsbWatcher", "Список подключённых USB-устройств ПК",
            "Выводит список всех активных USB-контроллеров и подключённых гаджетов через PowerShell.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "usb", "диагностика"), 276, 635,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-PnpDevice -PresentOnly | Where-Object { ${'$'}_.InstanceId -match '^USB' } | Select Status,Class,FriendlyName | Format-Table -AutoSize"
            ENTER
            """
        ),
        s(
            "prank_cmd_bt_devices_pc", "BtRadarPC", "Список Bluetooth-устройств на компьютере",
            "Показывает все сопряжённые Bluetooth-устройства и клавиатуры на ПК (включая keyboard_28!).",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "bluetooth", "диагностика"), 298, 680,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Get-PnpDevice -Class Bluetooth | Select Status,FriendlyName | Format-Table -AutoSize"
            ENTER
            """
        ),
        s(
            "prank_cmd_spoken_countdown", "VoiceBomber", "Говорящий обратный отсчёт 3..2..1 -> КРЯ!",
            "Компьютер вслух считает: 3... 2... 1... КРЯК! — абсолютно безопасный смешной пранк.",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("голос", "таймер", "пранк"), 341, 790,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "${'$'}v=New-Object -ComObject SAPI.SpVoice; ${'$'}v.Speak('Three, two, one, QUACK!')"
            ENTER
            """
        ),
        s(
            "prank_cmd_scary_door_knock", "KnockBot", "Мистический стук и шёпот в полночь",
            "Выдаёт два низких глухих звука через console.beep и шёпотом говорит «Кто там?».",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("звук", "голос", "хоррор"), 312, 715,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -WindowStyle Hidden -Command "[console]::beep(120,120);Start-Sleep -Milliseconds 180;[console]::beep(120,120);(New-Object -ComObject SAPI.SpVoice).Speak('Who is knocking?')"
            ENTER
            """
        ),
        s(
            "prank_cmd_horror_flash_windows", "FlickerPrank", "Мигание тёмных и светлых цветов CMD",
            "Быстро переключает цвета консоли как сломанный монитор из фильма ужасов!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "хоррор", "эффект"), 267, 610,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..8 | % { ${'$'}Host.UI.RawUI.BackgroundColor = if(${'$'}_ % 2 -eq 0){'DarkRed'}else{'Black'}; cls; Write-Host 'SIGNAL UNSTABLE...' -ForegroundColor White; Start-Sleep -Milliseconds 180 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_confetti_text", "PartyConsole", "Цветной салют символов в терминале",
            "Рисует разноцветные звёздочки в случайных цветах по всему окну PowerShell!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "праздник", "цвет"), 288, 650,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}c='Cyan','Magenta','Yellow','Green','Red'; 1..20 | % { Write-Host ('  * + * QUACK PARTY! * + *') -ForegroundColor (${'$'}c | Get-Random); Start-Sleep -Milliseconds 100 }"
            ENTER
            """
        ),
        s(
            "prank_cmd_random_fact", "FactDuck", "Случайный кибер-факт дня в терминале",
            "Открывает консоль и показывает одну из 5 забавных историй из мира компьютеров.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "факт", "юмор"), 195, 440,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "'The first computer bug was a real moth in 1947!','HTTP 418 means I am a teapot!','Python is named after Monty Python, not the snake!' | Get-Random"
            ENTER
            """
        ),
        s(
            "prank_web_google_pacman", "ArcadeDuck", "Запустить Пакмана в Google",
            "Открывает встроенную легендарную аркаду Google Pac-Man — управляй стрелками с телефона!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "pacman", "google"), 398, 905,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.google.com/search?q=google+pacman
            ENTER
            """
        ),
        s(
            "prank_web_google_snake", "SnakeDuck", "Классическая Змейка Google",
            "Открывает игру Змейка в Google, которой невероятно удобно рулить стрелочками из DuckyScript Studio!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "змейка", "google"), 365, 840,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.google.com/search?q=play+snake
            ENTER
            """
        ),
        s(
            "prank_web_google_minesweeper", "MinerDuck", "Сапёр в браузере (Google)",
            "Запускает Сапёр прямо в окне браузера без установки программ.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "сапёр", "google"), 276, 625,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.google.com/search?q=minesweeper
            ENTER
            """
        ),
        s(
            "prank_web_chess_lichess", "GrandMaster", "Быстрая доска шахмат Lichess",
            "Открывает чистую шахматную доску на Lichess для игры с другом или компьютером.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("игра", "шахматы", "браузер"), 241, 550,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://lichess.org/setup/ai
            ENTER
            """
        ),
        s(
            "prank_web_typing_club", "KeysPro", "Космическая клавиатурная тренировка",
            "Открывает интерактивный тренажёр слепой печати в браузере.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("обучение", "печать", "браузер"), 184, 412,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.typingclub.com
            ENTER
            """
        ),
        s(
            "prank_cmd_show_public_ip", "IpRadar", "Узнать свой внешний IP-адрес в CMD",
            "Безопасный запрос к api.ipify.org прямо из командной строки для проверки VPN или провайдера.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "ip", "сеть"), 312, 710,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & title PUBLIC_IP & curl -s https://api.ipify.org & echo."
            ENTER
            """
        ),
        s(
            "prank_cmd_speed_reaction", "ReflexTest", "Тест реакции на нажатие Enter в CMD",
            "Ждёт случайную паузу 1–3 секунды, кричит GO! и замеряет, за сколько миллисекунд ты нажал Enter!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "игра", "реакция"), 298, 675,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "Write-Host 'Wait for GO...'; Start-Sleep (Get-Random -Min 1 -Max 4); ${'$'}sw=[Diagnostics.Stopwatch]::StartNew(); Read-Host 'GO! PRESS ENTER'; Write-Host ('Reaction: ' + ${'$'}sw.ElapsedMilliseconds + ' ms!') -ForegroundColor Green"
            ENTER
            """
        ),
        s(
            "prank_cmd_guess_number", "Guess28", "Игра «Угадай число» прямо в CMD",
            "Запускает мини-игру в PowerShell: компьютер загадывает число от 1 до 28!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "игра", "числа"), 256, 580,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}s=Get-Random -Min 1 -Max 29; do { ${'$'}g=[int](Read-Host 'Guess 1..28'); if(${'$'}g -lt ${'$'}s){'Higher!'}elseif(${'$'}g -gt ${'$'}s){'Lower!'} } while(${'$'}g -ne ${'$'}s); 'YOU WIN!'"
            ENTER
            """
        ),
        s(
            "prank_cmd_rock_paper_scissors", "RpsBot", "Камень-Ножницы-Бумага в терминале",
            "Компьютер играет с тобой в Камень, Ножницы, Бумагу прямо в окне PowerShell!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "игра", "кнб"), 241, 550,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "${'$'}a='Rock','Paper','Scissors'; ${'$'}p=Read-Host 'Rock/Paper/Scissors'; ${'$'}b=${'$'}a|Get-Random; Write-Host ('You: ' + ${'$'}p + ' vs PC: ' + ${'$'}b) -ForegroundColor Cyan"
            ENTER
            """
        ),
        s(
            "prank_cmd_coin_flip", "CoinDuck", "Подбросить монетку (Орёл или Решка)",
            "Мгновенный цифровой подброс монетки в окне PowerShell для споров с друзьями.",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "монетка", "рандом"), 188, 425,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "'HEADS (Orel)','TAILS (Reshka)' | Get-Random"
            ENTER
            """
        ),
        s(
            "prank_cmd_progress_bar_meme", "MemeBar", "Загрузка 99%... и шутка!",
            "Показывает нативный прогресс-бар Windows PowerShell от 0 до 99%, а потом пишет «Готово на глаз!».",
            StoreCategory.PRANK, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "прогресс", "пранк"), 305, 695,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..99 | % { Write-Progress -Activity 'Downloading More RAM' -Status (${'$'}_.ToString() + '%') -PercentComplete ${'$'}_; Start-Sleep -Milliseconds 35 }; Write-Host 'Just kidding! Hardware cannot be downloaded :)' -ForegroundColor Yellow"
            ENTER
            """
        ),
        s(
            "prank_cmd_spooky_typing_notepad", "NightType", "Тёмный блокнот? Нет — консоль призрака!",
            "Открывает консоль и зажигает жуткое фиолетовое окно с посланием о полночном баге.",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "хоррор", "фиолет"), 221, 495,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 05 & title BUG_HUNTER & echo [04:04] Bug not found... OR IS IT?"
            ENTER
            """
        ),
        s(
            "prank_tv_play_pause_toggle", "MediaMaster", "Пауза / Плей (пробел) на текущем плеере",
            "Простой, но незаменимый макрос для YouTube/фильма на ПК или ТВ: ставит видео на паузу или снимает.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("тв", "медиа", "пульт"), 234, 535,
            """
            DELAY 200
            SPACE
            """
        ),
        s(
            "prank_tv_youtube_skip_forward", "SkipBot", "Перемотка видео вперёд (стрелка вправо × 3)",
            "Пролистывает заставку в фильме или ролике на 15–30 секунд вперёд на ПК или Smart TV.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("тв", "перемотка", "пульт"), 198, 450,
            """
            DELAY 200
            RIGHT
            DELAY 150
            RIGHT
            DELAY 150
            RIGHT
            """
        ),
        s(
            "prank_browser_scroll_bottom", "ScrollNinja", "Мгновенная прокрутка страницы в самый низ (End)",
            "Прыгает в конец длинной страницы или чата одним нажатием END.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "навигация", "утилита"), 167, 375,
            """
            DELAY 200
            END
            """
        ),
        s(
            "prank_browser_scroll_top", "TopHop", "Мгновенный возврат наверх страницы (Home)",
            "Быстро перематывает любой длинный документ или сайт в самое начало.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("браузер", "навигация", "утилита"), 154, 348,
            """
            DELAY 200
            HOME
            """
        ),
        s(
            "prank_presentation_next", "SlidePro", "Следующий слайд презентации (PageDown × 2)",
            "Удобный пульт для презентаций PowerPoint / Google Slides прямо со смартфона!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("презентация", "пульт", "офис"), 246, 560,
            """
            DELAY 200
            PAGEDOWN
            """
        ),
        s(
            "prank_presentation_prev", "SlideBack", "Предыдущий слайд презентации (PageUp)",
            "Возвращает презентацию на один слайд назад по Bluetooth HID.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("презентация", "пульт", "офис"), 189, 430,
            """
            DELAY 200
            PAGEUP
            """
        ),
        s(
            "prank_editor_undo_oops", "UndoHero", "Спасительный Ctrl+Z × 3",
            "Отменяет три последних случайных действия в редакторе или графической программе.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("ctrl+z", "редактор", "утилита"), 229, 512,
            """
            DELAY 200
            CTRL z
            DELAY 150
            CTRL z
            DELAY 150
            CTRL z
            """
        ),
        s(
            "prank_editor_select_all_copy", "QuickCopy", "Выделить всё и скопировать (Ctrl+A -> Ctrl+C)",
            "Моментально копирует весь текст из активного окна в буфер обмена.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("копировать", "горячие клавиши", "утилита"), 215, 488,
            """
            DELAY 200
            CTRL a
            DELAY 150
            CTRL c
            """
        ),
        s(
            "prank_browser_devtools", "InspectorDev", "Открыть панель разработчика браузера (F12)",
            "В одно касание открывает консоль DevTools на открытом сайте!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("f12", "браузер", "разработка"), 254, 578,
            """
            DELAY 250
            F12
            """
        ),
        s(
            "prank_browser_view_source", "HtmlSpy", "Посмотреть исходный код страницы (Ctrl+U)",
            "Открывает чистый HTML-код текущей страницы в новой вкладке браузера.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("html", "браузер", "утилита"), 187, 420,
            """
            DELAY 250
            CTRL u
            """
        ),
        s(
            "prank_cmd_qr_code_ascii", "QrTerminal", "Генератор ASCII QR-кода прямо в CMD!",
            "Использует qrenco.de через curl, чтобы нарисовать рабочий QR-код ссылки прямо в терминале!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "qr", "curl"), 389, 880,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0f & title ASCII_QR & curl qrenco.de/https://duckduckgo.com"
            ENTER
            """
        ),
        s(
            "prank_cmd_crypto_rates", "TickerCLI", "Курс Bitcoin в терминале (curl)",
            "Быстро выводит текущий курс BTC/USD текстом прямо в окне CMD без открытия браузера.",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "крипто", "curl"), 298, 675,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0e & title BTC_RATE & curl -s rate.sx/1BTC"
            ENTER
            """
        ),
        s(
            "prank_cmd_moon_phase_cli", "MoonCLI", "Фаза Луны в ASCII-графике в CMD",
            "Загружает аккуратную картинку сегодняшней фазы Луны в командную строку!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "луна", "curl"), 276, 630,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0b & title MOON_PHASE & curl -s wttr.in/Moon"
            ENTER
            """
        ),
        s(
            "prank_cmd_cheat_sh_python", "CheatCLI", "Шпаргалка по Python в терминале (cheat.sh)",
            "Показывает примеры работы со списками Python прямо в консоли через curl cheat.sh!",
            StoreCategory.UTILITY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "python", "шпаргалка"), 312, 705,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0a & title PYTHON_CHEAT & curl -s cheat.sh/python/list"
            ENTER
            """
        ),
        s(
            "prank_python_qr_launcher", "PyQR", "Python: Нарисовать ASCII QR-код на ПК",
            "В Python формирует ссылку и запускает генерацию её QR-кода в окне CMD компьютера!",
            StoreCategory.UTILITY, ScriptLanguage.PYTHON, listOf("python", "cmd", "qr"), 264, 595,
            """
            import ducky

            target = "https://github.com"
            print("Генерация QR для " + target)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("cmd /k \"color 0f & title PY_QR & curl qrenco.de/" + target + "\"")
            ducky.enter()
            """
        ),
        s(
            "prank_python_tts_alarm", "PyAlarm", "Python: Голосовой будильник-прикол",
            "Отсчитывает 3 шага в приложении и будит владельца ПК шутливой фразой из динамиков!",
            StoreCategory.PRANK, ScriptLanguage.PYTHON, listOf("python", "голос", "пранк"), 288, 650,
            """
            import ducky

            for i in [3, 2, 1]:
                print(f"Будильник через {i}...")
                ducky.delay(300)
            ducky.command("GUI r")
            ducky.delay(550)
            ducky.string("powershell -WindowStyle Hidden -Command \"[console]::beep(880,250);(New-Object -ComObject SAPI.SpVoice).Speak('Wake up! Your code is waiting!')\"")
            ducky.enter()
            """
        ),
        s(
            "prank_js_moon_cli", "JsMoon", "JS: Фаза Луны на экран терминала",
            "Из JavaScript открывает CMD и скачивает текущую фазу Луны в ASCII-формате.",
            StoreCategory.SCARY, ScriptLanguage.JAVASCRIPT, listOf("js", "cmd", "луна"), 215, 488,
            """
            console.log("Загрузка фазы Луны...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("cmd /k \"color 0b & title JS_MOON & curl -s wttr.in/Moon\"");
            ducky.enter();
            """
        ),
        s(
            "prank_js_pacman_arcade", "JsArcade", "JS: Включить аркаду Pac-Man на ПК",
            "Запускает Google Pac-Man на подключённом компьютере через JavaScript.",
            StoreCategory.FUNNY, ScriptLanguage.JAVASCRIPT, listOf("js", "игра", "google"), 273, 615,
            """
            console.log("Включаю Pac-Man...");
            ducky.command("GUI r");
            ducky.delay(550);
            ducky.string("https://www.google.com/search?q=google+pacman");
            ducky.enter();
            """
        ),
        s(
            "prank_json_rick_ascii", "JsonRick", "JSON: Танцующий Рик в терминале CMD",
            "JSON-сценарий открывает командную строку и запускает бесконечный танец Рика.",
            StoreCategory.PRANK, ScriptLanguage.JSON, listOf("json", "cmd", "пранк"), 341, 780,
            """
            {
              "name": "ascii_rick_cmd",
              "delayMs": 300,
              "commands": [
                "GUI r",
                "DELAY 550",
                "STRING cmd /k \"title RICK_ROLL_CLI & curl ascii.live/rick\"",
                "ENTER"
              ]
            }
            """
        ),
        s(
            "prank_txt_clock_screen", "TxtClock", "TXT: Большие неоновые часы на ПК/ТВ",
            "Текстовый сценарий включает красивые перекидные часы на весь экран монитора или телевизора.",
            StoreCategory.UTILITY, ScriptLanguage.AUTOMATION_TXT, listOf("txt", "часы", "тв"), 229, 515,
            """
            # Перекидные часы на весь экран
            LOG Открытие часов FlipClock...
            WAIT 300
            GUI r
            DELAY 550
            STRING https://flipclock.app
            ENTER
            DELAY 1400
            F11
            """
        ),
        s(
            "prank_cmd_horror_echo_loop", "EchoGhost", "Загадочное эхо в красном PowerShell",
            "Печатает 5 тревожных сигналов с паузами, затем желает спокойной ночи!",
            StoreCategory.SCARY, ScriptLanguage.DUCKY_SCRIPT, listOf("powershell", "хоррор", "звук"), 248, 560,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING powershell -NoExit -Command "1..4 | % { Write-Host ('[ECHO #' + ${'$'}_ + '] Steps behind the door...') -ForegroundColor Red; [console]::beep(220,160); Start-Sleep -Milliseconds 650 }; Write-Host 'Just the wind :)' -ForegroundColor Green"
            ENTER
            """
        ),
        s(
            "prank_cmd_duck_parade", "DuckSquad", "Парад ASCII-уточек в командной строке",
            "Рисует целую колонну уточек в жёлтой консоли CMD — милый сюрприз для друга!",
            StoreCategory.FUNNY, ScriptLanguage.DUCKY_SCRIPT, listOf("cmd", "утка", "мило"), 319, 730,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING cmd /k "color 0e & title DUCK_PARADE & echo  _('>  _('>  _('>  _('> & echo (__) (__) (__) (__)"
            ENTER
            """
        ),
        s(
            "prank_web_radio_synthwave", "CyberFM", "Киберпанк Synthwave музыка (YouTube)",
            "Включает бодрый синтвейв для ночного программирования и разворачивает окно.",
            StoreCategory.CHAOS, ScriptLanguage.DUCKY_SCRIPT, listOf("музыка", "киберпанк", "youtube"), 334, 760,
            """
            DELAY 400
            GUI r
            DELAY 550
            STRING https://www.youtube.com/results?search_query=cyberpunk+synthwave+mix
            ENTER
            """
        )
    )

    val scripts: List<StoreScriptItem> = specs.mapIndexed { index, spec ->
        val num = (index + 21).toString().padStart(3, '0')
        StoreScriptItem(
            id = "curated_${num}_${spec.slug}",
            userId = "system_curated",
            authorName = spec.author,
            title = spec.title,
            description = spec.description,
            category = spec.category,
            language = spec.language,
            code = spec.code,
            likesCount = spec.likes,
            downloadsCount = spec.downloads,
            tags = spec.tags,
            builtInCurated = true
        )
    }
}
