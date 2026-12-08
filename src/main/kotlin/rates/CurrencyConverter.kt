package rates

/**
 * Перевод суммы из одной валюты в другую
 * ЦБ даёт курсы только к рублю, поэтому считаем через рубли:
 * 100 USD -> рубли -> EUR
 */
class CurrencyConverter {

    /**
     * @throws IllegalArgumentException если какой-то из валют нет в курсах ЦБ
     */
    fun convert(amount: Double, from: String, to: String, rates: ExchangeRates): Double {
        val fromRub = rates.rubPerUnit(from) ?: throw IllegalArgumentException("Не знаю валюту ${from.uppercase()}")
        val toRub = rates.rubPerUnit(to) ?: throw IllegalArgumentException("Не знаю валюту ${to.uppercase()}")
        return amount * fromRub / toRub
    }
}
