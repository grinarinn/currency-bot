package bot.commands

import bot.Command
import bot.CommandContext
import bot.RatesFormatter
import bot.UsageException
import rates.RatesService
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/** Курс на прошедшую дату: "/date 01.12.2026" или "/date 01.12.2026 USD" */
class DateCommand(
    private val rates: RatesService,
    private val formatter: RatesFormatter
) : Command {

    // STRICT не даёт принять несуществующую дату вроде 31.02
    private val inputFormat = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)

    override val names = setOf("/date", "date", "дата")
    override val help = "/date 01.12.2026 USD — курс на прошедшую дату"

    override fun execute(context: CommandContext): String {
        val dateText = context.args.firstOrNull()
            ?: throw UsageException("Укажите дату, например: /date 01.12.2026 USD")
        val date = try {
            LocalDate.parse(dateText, inputFormat)
        } catch (e: DateTimeParseException) {
            throw UsageException("Не понимаю дату «$dateText». Нужен формат ДД.ММ.ГГГГ, например 01.12.2026")
        }
        if (date.isAfter(LocalDate.now())) {
            throw UsageException("Это дата из будущего — курса на неё ещё нет 🙂")
        }

        val onDate = rates.onDate(date)
            ?: return "На ${formatter.date(date)} ЦБ курс не устанавливал (выходной или праздник). Попробуйте другую дату."

        val codes = context.args.drop(1).map { it.uppercase() }.ifEmpty { listOf("USD", "EUR", "CNY") }
        val lines = codes.joinToString("\n") { code ->
            onDate.find(code)?.let { formatter.line(it, withChange = false) } ?: "$code — нет такой валюты"
        }
        return "Курсы ЦБ на ${formatter.date(onDate.date)}:\n\n$lines"
    }
}
