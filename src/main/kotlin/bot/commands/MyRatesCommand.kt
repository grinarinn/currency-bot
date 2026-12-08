package bot.commands

import bot.Command
import bot.CommandContext
import bot.RatesFormatter
import bot.UserSettings
import rates.RatesService
import telegram.Keyboards

/** Курсы валют, которые пользователь выбрал командой /fav */
class MyRatesCommand(
    private val settings: UserSettings,
    private val rates: RatesService,
    private val formatter: RatesFormatter
) : Command {

    override val names = setOf("/my", "my", "мои", Keyboards.MY.lowercase())
    override val help = "/my — курсы ваших избранных валют"

    override fun execute(context: CommandContext): String {
        val today = rates.latest()
        val lines = settings.favoritesOf(context.chatId)
            .mapNotNull { today.find(it) }
            .joinToString("\n") { formatter.line(it) }
        return "Ваши валюты на ${formatter.date(today.date)}:\n\n$lines\n\nИзменить список — /fav USD EUR ..."
    }
}
