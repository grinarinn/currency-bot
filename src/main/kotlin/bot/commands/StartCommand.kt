package bot.commands

import bot.Command
import bot.CommandContext

/** Приветствие при первом запуске бота */
class StartCommand : Command {

    override val names = setOf("/start")
    override val help = "/start — приветствие"

    override fun execute(context: CommandContext): String {
        val name = context.userName?.let { ", $it" } ?: ""
        return """
            Привет$name! 👋
            Я показываю официальные курсы валют ЦБ РФ и умею переводить суммы из одной валюты в другую.

            Попробуйте:
            • кнопку «💱 Курсы»
            • usd — курс доллара
            • 100 usd в eur — конвертер

            Все команды — /help
        """.trimIndent()
    }
}
