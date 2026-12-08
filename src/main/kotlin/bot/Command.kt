package bot

/**
 * Общий контракт для всех команд бота
 *
 * Каждая команда — отдельный класс со своей логикой. Роутер не знает,
 * что внутри команды: он находит её по имени и вызывает [execute]
 * Новая команда добавляется одним классом без правок остального кода
 */
interface Command {

    /** Как можно вызвать команду: "/rate", "rate", текст кнопки ... В нижнем регистре */
    val names: Set<String>

    /** Строка для справки, например "/rate USD — курс одной валюты" */
    val help: String

    /**
     * @return текст ответа пользователю
     * @throws UsageException если команду вызвали с неправильными аргументами
     */
    fun execute(context: CommandContext): String
}

/** Всё, что команде нужно знать о сообщении */
data class CommandContext(
    val chatId: Long,
    val userName: String?,
    /** Слова после имени команды: для "/rate usd" это ["usd"] */
    val args: List<String>
)

/** Ошибка пользователя: неверный формат команды. Текст сразу показывается в чате */
class UsageException(message: String) : Exception(message)
