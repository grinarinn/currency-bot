package telegram

/**
 * Готовые клавиатуры бота. Тексты кнопок вынесены в константы,
 * чтобы команды могли на них ссылаться и не было опечаток
 */
object Keyboards {
    const val RATES = "💱 Курсы"
    const val MY = "⭐ Мои валюты"
    const val CONVERT = "🔄 Конвертер"
    const val HELP = "❓ Помощь"

    /** Главное меню: 4 кнопки, по 2 в ряд */
    val mainMenu = ReplyKeyboardMarkup(
        keyboard = listOf(
            listOf(KeyboardButton(RATES), KeyboardButton(MY)),
            listOf(KeyboardButton(CONVERT), KeyboardButton(HELP))
        )
    )
}
