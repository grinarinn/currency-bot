package bot.commands

import bot.Command
import bot.CommandContext
import bot.RatesFormatter
import bot.UsageException
import rates.CurrencyConverter
import rates.ExchangeRates
import rates.RatesService
import telegram.Keyboards

/**
 * Конвертер: "/convert 100 USD EUR", "100 usd в eur", "100 usd" (тогда в рубли)
 */
class ConvertCommand(
    private val rates: RatesService,
    private val converter: CurrencyConverter,
    private val formatter: RatesFormatter
) : Command {

    override val names = setOf("/convert", "convert", "конвертер", Keyboards.CONVERT.lowercase())
    override val help = "/convert 100 USD EUR — перевести сумму (можно просто «100 usd в eur»)"

    override fun execute(context: CommandContext): String {
        // слова-связки "в", "to", "=" пропускаем: "100 usd в eur" == "100 usd eur"
        val args = context.args.filterNot { it.lowercase() in LINK_WORDS }
        if (args.isEmpty()) return EXAMPLES

        val amount = parseAmount(args[0])
        val from = args.getOrNull(1)?.uppercase() ?: throw UsageException("Укажите валюту.\n$EXAMPLES")
        val to = args.getOrNull(2)?.uppercase() ?: ExchangeRates.RUB
        if (args.size > 3) throw UsageException("Слишком много слов.\n$EXAMPLES")

        val today = rates.latest()
        val result = try {
            converter.convert(amount, from, to, today)
        } catch (e: IllegalArgumentException) {
            throw UsageException("${e.message}. Список кодов — /list")
        }

        return "${formatter.money(amount)} $from = ${formatter.money(result)} $to\n" +
                "по курсу ЦБ на ${formatter.date(today.date)}"
    }

    private fun parseAmount(text: String): Double {
        val amount = text.replace(',', '.').toDoubleOrNull()
            ?: throw UsageException("«$text» — не число.\n$EXAMPLES")
        if (amount <= 0 || amount > MAX_AMOUNT || amount.isNaN()) {
            throw UsageException("Сумма должна быть больше нуля и не больше 1 триллиона.")
        }
        return amount
    }

    private companion object {
        const val MAX_AMOUNT = 1e12
        val LINK_WORDS = setOf("в", "во", "to", "in", "=", "->")
        val EXAMPLES = """
            Напишите сумму и валюты, например:
            • 100 usd в eur
            • 2500 rub cny
            • 50 eur — в рубли
        """.trimIndent()
    }
}
