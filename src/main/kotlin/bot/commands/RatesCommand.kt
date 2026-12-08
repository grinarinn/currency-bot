package bot.commands

import bot.Command
import bot.CommandContext
import bot.RatesFormatter
import rates.RatesService
import telegram.Keyboards

/** Курсы самых популярных валют на сегодня */
class RatesCommand(
    private val rates: RatesService,
    private val formatter: RatesFormatter,
    private val popular: List<String> = listOf("USD", "EUR", "CNY", "GBP", "JPY", "TRY", "KZT", "BYN")
) : Command {

    override val names = setOf("/rates", "rates", "курсы", Keyboards.RATES.lowercase())
    override val help = "/rates — курсы основных валют"

    override fun execute(context: CommandContext): String {
        val today = rates.latest()
        // валюты, которых вдруг нет в ответе ЦБ, просто пропускаем
        val lines = popular.mapNotNull { today.find(it) }.joinToString("\n") { formatter.line(it) }
        return "Курсы ЦБ РФ на ${formatter.date(today.date)}:\n\n$lines\n\nИзменение — по сравнению с прошлым днём."
    }
}
