package bot

import rates.RatesException

/**
 * Получает текст сообщения, находит нужную команду и возвращает ответ
 *
 * Понимает три вида ввода:
 *  - команды: "/rate usd", "rate usd", текст кнопки;
 *  - сумму для конвертации: "100 usd eur", "100 usd в eur";
 *  - просто код валюты: "usd"
 */
class CommandRouter(commands: List<Command>) {

    // имя команды -> команда; HashMap ищет за постоянное время
    private val byName: Map<String, Command> =
        commands.flatMap { command -> command.names.map { it to command } }.toMap()

    fun handle(chatId: Long, userName: String?, text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "Пустое сообщение. Напишите /help, чтобы увидеть команды."

        // 1) кнопка: её текст целиком совпадает с именем команды
        byName[trimmed.lowercase()]?.let { return run(it, chatId, userName, emptyList()) }

        val words = trimmed.split(Regex("\\s+"))
        // "/rate@MyRatesBot usd" — в группах Telegram дописывает имя бота, убираем его
        val first = words.first().lowercase().substringBefore('@')
        val args = words.drop(1)

        // 2) обычная команда
        byName[first]?.let { return run(it, chatId, userName, args) }

        // 3) "100 usd eur" — начинается с числа, значит, это конвертация
        if (first.replace(',', '.').toDoubleOrNull() != null) {
            byName[CONVERT]?.let { return run(it, chatId, userName, words) }
        }

        // 4) "usd" — просто код валюты
        if (words.size == 1 && CURRENCY_CODE.matches(first)) {
            byName[RATE]?.let { return run(it, chatId, userName, words) }
        }

        return "Не понимаю «${trimmed.take(50)}». Напишите /help, чтобы увидеть список команд."
    }

    /** Запускает команду и превращает ожидаемые ошибки в понятный ответ */
    private fun run(command: Command, chatId: Long, userName: String?, args: List<String>): String =
        try {
            command.execute(CommandContext(chatId, userName, args))
        } catch (e: UsageException) {
            e.message ?: command.help
        } catch (e: RatesException) {
            "Не удалось получить курсы ЦБ: ${e.message}. Попробуйте чуть позже."
        }

    private companion object {
        const val CONVERT = "/convert"
        const val RATE = "/rate"
        val CURRENCY_CODE = Regex("[a-z]{3}")
    }
}
