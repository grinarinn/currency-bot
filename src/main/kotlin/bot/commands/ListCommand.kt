package bot.commands

import bot.Command
import bot.CommandContext
import rates.RatesService

/** Все валюты, которые есть в курсах ЦБ, с кодами */
class ListCommand(private val rates: RatesService) : Command {

    override val names = setOf("/list", "list", "валюты")
    override val help = "/list — все доступные валюты и их коды"

    override fun execute(context: CommandContext): String {
        val lines = rates.latest().all
            .sortedBy { it.code }
            .joinToString("\n") { "${it.code} — ${it.name}" }
        return "Доступные валюты:\n$lines\nRUB — Российский рубль"
    }
}
