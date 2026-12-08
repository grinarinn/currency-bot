package rates

import java.time.LocalDate

/**
 * Курс одной валюты по данным ЦБ
 * ЦБ указывает курс за [nominal] единиц: например, 10 гонконгских долларов, 100 тенге
 */
data class Currency(
    val code: String,
    val name: String,
    val nominal: Int,
    /** Сколько рублей стоят [nominal] единиц валюты сегодня */
    val value: Double,
    /** То же самое на предыдущую дату */
    val previous: Double
) {
    /** Стоимость одной единицы валюты в рублях */
    val perUnit: Double
        get() = value / nominal

    /** На сколько рублей изменился курс за nominal единиц */
    val change: Double
        get() = value - previous
}

/** Все курсы на одну дату. Ключ словаря — код валюты (USD, EUR...) */
class ExchangeRates(
    val date: LocalDate,
    private val currencies: Map<String, Currency>
) {
    val all: Collection<Currency>
        get() = currencies.values

    fun find(code: String): Currency? = currencies[code.uppercase()]

    /** Курс одной единицы валюты в рублях; для самого рубля — 1 */
    fun rubPerUnit(code: String): Double? =
        if (code.equals(RUB, ignoreCase = true)) 1.0 else find(code)?.perUnit

    companion object {
        const val RUB = "RUB"
    }
}

/** Не удалось получить курсы: нет сети, сервер ЦБ недоступен или ответ не разобрать */
class RatesException(message: String, cause: Throwable? = null) : Exception(message, cause)
