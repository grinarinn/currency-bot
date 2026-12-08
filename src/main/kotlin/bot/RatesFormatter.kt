package bot

import rates.Currency
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Превращает курсы в текст для сообщений
 * Нужен нескольким командам сразу, поэтому вынесен в отдельный класс
 */
class RatesFormatter {

    private val locale = Locale.forLanguageTag("ru-RU")
    private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    /** "USD Доллар США: 78,50 ₽ ▲ +0,35" */
    fun line(currency: Currency, withChange: Boolean = true): String {
        val amount = if (currency.nominal == 1) currency.code else "${currency.nominal} ${currency.code}"
        val base = "$amount ${currency.name}: ${money(currency.value)} ₽"
        return if (withChange) "$base ${change(currency.change)}" else base
    }

    fun change(delta: Double): String = when {
        abs(delta) < 0.00005 -> "= 0,00"
        delta > 0 -> "▲ +" + number(delta, 4)
        else -> "▼ " + number(delta, 4)
    }

    fun money(value: Double): String = String.format(locale, "%,.2f", value)

    /** Число без лишних нулей: 0,3500 -> 0,35 */
    fun number(value: Double, maxDigits: Int = 4): String =
        String.format(locale, "%.${maxDigits}f", value).trimEnd('0').trimEnd(',')

    fun date(date: LocalDate): String = date.format(dateFormat)
}
