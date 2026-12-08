package bot.commands

import bot.Command
import bot.CommandContext
import bot.RatesFormatter
import bot.UsageException
import rates.RatesService

/** Подробный курс одной валюты */
class RateCommand(
    private val rates: RatesService,
    private val formatter: RatesFormatter
) : Command {

    override val names = setOf("/rate", "rate", "курс")
    override val help = "/rate USD — подробный курс одной валюты"

    override fun execute(context: CommandContext): String {
        val code = context.args.firstOrNull()
            ?: throw UsageException("Укажите код валюты, например: /rate USD\nСписок кодов — /list")

        val today = rates.latest()
        val currency = today.find(code)
            ?: throw UsageException("Валюты «${code.uppercase()}» нет в курсах ЦБ. Список кодов — /list")

        val percent = if (currency.previous != 0.0) currency.change / currency.previous * 100 else 0.0
        return buildString {
            appendLine("${currency.name} (${currency.code})")
            appendLine("Дата: ${formatter.date(today.date)}")
            appendLine()
            appendLine(formatter.line(currency, withChange = false))
            if (currency.nominal > 1) {
                appendLine("1 ${currency.code} = ${formatter.number(currency.perUnit, 4)} ₽")
            }
            appendLine("1 ₽ = ${formatter.number(1 / currency.perUnit, 4)} ${currency.code}")
            append("Изменение: ${formatter.change(currency.change)} ₽ (${formatter.number(percent, 2)} %)")
        }
    }
}
