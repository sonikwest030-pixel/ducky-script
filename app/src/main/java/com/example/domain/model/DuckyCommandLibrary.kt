package com.example.domain.model

enum class CommandCategory(val title: String) {
    TIMING("Задержки и управление"),
    TEXT("Ввод текста"),
    NAVIGATION("Клавиши и навигация"),
    MODIFIERS("Модификаторы"),
    COMMENTS("Комментарии")
}

data class DuckyCommandDoc(
    val command: String,
    val syntax: String,
    val category: CommandCategory,
    val description: String,
    val safeExample: String,
    val safetyNote: String
)

object DuckyCommandLibrary {
    val commands: List<DuckyCommandDoc> = listOf(
        DuckyCommandDoc(
            command = "REM",
            syntax = "REM <комментарий>",
            category = CommandCategory.COMMENTS,
            description = "Однострочный комментарий. Строка полностью игнорируется исполнителем и служит для документирования назначения скрипта.",
            safeExample = "REM Безопасный тест открытия заметки\nREM Автор: владелец устройства",
            safetyNote = "Всегда указывайте назначение скрипта и требования к системе в начале файла."
        ),
        DuckyCommandDoc(
            command = "DELAY",
            syntax = "DELAY <миллисекунды>",
            category = CommandCategory.TIMING,
            description = "Приостанавливает выполнение скрипта на указанное время в миллисекундах (от 1 до 60000 мс).",
            safeExample = "DELAY 500\nSTRING Привет, мир!",
            safetyNote = "Используйте достаточные паузы, чтобы целевое приложение успело открыться и не потеряло символы."
        ),
        DuckyCommandDoc(
            command = "STRING",
            syntax = "STRING <текст>",
            category = CommandCategory.TEXT,
            description = "Печатает указанную строку символов без нажатия Enter в конце.",
            safeExample = "STRING echo \"Тест DuckyScript Studio\"",
            safetyNote = "Не записывайте в скрипты пароли, токены доступа и личные данные."
        ),
        DuckyCommandDoc(
            command = "ENTER",
            syntax = "ENTER",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу Enter (подтверждение ввода или перенос строки).",
            safeExample = "STRING Тестовая заметка\nENTER",
            safetyNote = "Перед ENTER убедитесь, что курсор находится в ожидаемом окне или текстовом редакторе."
        ),
        DuckyCommandDoc(
            command = "TAB",
            syntax = "TAB",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу Tab для перехода к следующему полю формы или вставки табуляции.",
            safeExample = "STRING Имя профиля\nTAB\nSTRING Описание",
            safetyNote = "Проверьте порядок фокуса элементов в форме перед отправкой последовательности."
        ),
        DuckyCommandDoc(
            command = "SPACE",
            syntax = "SPACE",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу пробела.",
            safeExample = "STRING Hello\nSPACE\nSTRING Studio",
            safetyNote = "В некоторых диалогах пробел может активировать выбранную кнопку — проверяйте фокус."
        ),
        DuckyCommandDoc(
            command = "UP",
            syntax = "UP",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу «Стрелка вверх» для перемещения курсора или выбора пункта меню.",
            safeExample = "UP\nDELAY 100\nENTER",
            safetyNote = "Перемещение по меню зависит от текущей раскладки интерфейса."
        ),
        DuckyCommandDoc(
            command = "DOWN",
            syntax = "DOWN",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу «Стрелка вниз» для перемещения курсора вниз.",
            safeExample = "DOWN\nDELAY 100\nENTER",
            safetyNote = "Убедитесь, что курсор находится в нужном списке перед выполнением."
        ),
        DuckyCommandDoc(
            command = "LEFT",
            syntax = "LEFT",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу «Стрелка влево» для сдвига курсора назад или перехода в меню.",
            safeExample = "LEFT\nDELAY 100",
            safetyNote = "Безопасно для навигации внутри текстовых редакторов."
        ),
        DuckyCommandDoc(
            command = "RIGHT",
            syntax = "RIGHT",
            category = CommandCategory.NAVIGATION,
            description = "Нажимает клавишу «Стрелка вправо» для сдвига курсора вперёд.",
            safeExample = "RIGHT\nDELAY 100",
            safetyNote = "Безопасно для навигации внутри текстовых редакторов."
        ),
        DuckyCommandDoc(
            command = "GUI",
            syntax = "GUI [клавиша]",
            category = CommandCategory.MODIFIERS,
            description = "Нажимает клавишу Super / Windows / Command, отдельно или в сочетании с другой клавишей.",
            safeExample = "REM Открытие поиска на собственном ПК\nGUI r\nDELAY 400\nSTRING notepad\nENTER",
            safetyNote = "Используйте системные сочетания только на собственных устройствах и в понятных окнах."
        ),
        DuckyCommandDoc(
            command = "CTRL",
            syntax = "CTRL <клавиша>",
            category = CommandCategory.MODIFIERS,
            description = "Зажимает модификатор Control вместе с указанной клавишей (например, CTRL c, CTRL v, CTRL s).",
            safeExample = "REM Безопасное сохранение документа\nCTRL s",
            safetyNote = "Избегайте комбинаций закрытия системных процессов без сохранения данных."
        ),
        DuckyCommandDoc(
            command = "ALT",
            syntax = "ALT <клавиша>",
            category = CommandCategory.MODIFIERS,
            description = "Нажимает клавишу Alt в сочетании с другой клавишей для доступа к меню программ.",
            safeExample = "REM Вызов меню Файл в текстовом редакторе\nALT f",
            safetyNote = "Проверьте назначение горячих клавиш в целевом приложении."
        ),
        DuckyCommandDoc(
            command = "SHIFT",
            syntax = "SHIFT <клавиша>",
            category = CommandCategory.MODIFIERS,
            description = "Модификатор Shift для ввода заглавных букв или выделения текста (например, SHIFT TAB).",
            safeExample = "SHIFT TAB\nDELAY 100",
            safetyNote = "Безопасный модификатор для навигации и редактирования текста."
        ),
        DuckyCommandDoc(
            command = "STRINGLN",
            syntax = "STRINGLN <текст>",
            category = CommandCategory.TEXT,
            description = "Печатает указанный текст и автоматически нажимает Enter в конце строки.",
            safeExample = "STRINGLN Диагностический отчёт сформирован",
            safetyNote = "Проверяйте текст перед запуском, чтобы исключить случайное подтверждение диалогов."
        ),
        DuckyCommandDoc(
            command = "REPEAT",
            syntax = "REPEAT <число>",
            category = CommandCategory.TIMING,
            description = "Повторяет предыдущую команду заданное количество раз (безопасный лимит: до 100 повторений).",
            safeExample = "DOWN\nREPEAT 3",
            safetyNote = "Не задавайте чрезмерно большие счётчики повторов, чтобы не перегрузить ввод."
        )
    )

    val autocompleteKeywords: List<String> = listOf(
        "REM ", "DELAY 500", "DEFAULT_DELAY 100", "STRING ", "STRINGLN ",
        "ENTER", "TAB", "SPACE", "UP", "DOWN", "LEFT", "RIGHT",
        "GUI ", "CTRL ", "ALT ", "SHIFT ", "ESC", "BACKSPACE", "REPEAT "
    )
}
