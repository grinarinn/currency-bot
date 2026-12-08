package rates

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/**
 * Загружает курсы ЦБ РФ с сайта cbr-xml-daily.ru в формате JSON (ключ не нужен)
 * Только загрузка и разбор, без кэша и без форматирования
 */
class CbrRatesClient(
    private val baseUrl: String = "https://www.cbr-xml-daily.ru",
    private val gson: Gson = Gson()
) {

    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    /** Курсы на сегодня */
    fun fetchLatest(): ExchangeRates =
        fetch("$baseUrl/daily_json.js") ?: throw RatesException("сервер курсов вернул пустой ответ")

    /**
     * Курсы на конкретную дату
     * @return null, если на эту дату ЦБ курс не устанавливал (выходные и праздники)
     */
    fun fetchOnDate(date: LocalDate): ExchangeRates? {
        val path = "%04d/%02d/%02d".format(date.year, date.monthValue, date.dayOfMonth)
        return fetch("$baseUrl/archive/$path/daily_json.js")
    }

    private fun fetch(url: String): ExchangeRates? {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .GET()
            .build()
        val response = try {
            http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        } catch (e: IOException) {
            throw RatesException("нет связи с сервером курсов", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw RatesException("запрос прерван", e)
        }

        return when (response.statusCode()) {
            200 -> parse(response.body())
            404 -> null   // такой даты в архиве нет
            else -> throw RatesException("сервер курсов вернул ошибку ${response.statusCode()}")
        }
    }

    internal fun parse(json: String): ExchangeRates {
        val dto = try {
            gson.fromJson(json, DailyDto::class.java)
        } catch (e: JsonParseException) {
            throw RatesException("не удалось разобрать ответ сервера курсов", e)
        } ?: throw RatesException("сервер курсов вернул пустой ответ")

        val date = try {
            // дата приходит в виде 2026-12-08T11:30:00+03:00
            OffsetDateTime.parse(dto.date ?: "").toLocalDate()
        } catch (e: DateTimeParseException) {
            throw RatesException("в ответе нет даты курсов", e)
        }

        val currencies = dto.valute.orEmpty().values.mapNotNull { it.toCurrency() }.associateBy { it.code }
        if (currencies.isEmpty()) throw RatesException("в ответе нет курсов валют")
        return ExchangeRates(date, currencies)
    }

    /*
     * Структура JSON ответа:
     * {"Date": "...", "Valute": {"USD": {"CharCode": "USD", "Nominal": 1, "Name": "...", "Value": 78.5, "Previous": 79.1}}}
     */
    private class DailyDto(
        @SerializedName("Date") val date: String? = null,
        @SerializedName("Valute") val valute: Map<String, ValuteDto>? = null
    )

    private class ValuteDto(
        @SerializedName("CharCode") val charCode: String? = null,
        @SerializedName("Nominal") val nominal: Int? = null,
        @SerializedName("Name") val name: String? = null,
        @SerializedName("Value") val value: Double? = null,
        @SerializedName("Previous") val previous: Double? = null
    ) {
        /** Неполные записи пропускаем, чтобы одна битая валюта не ломала весь ответ */
        fun toCurrency(): Currency? {
            val code = charCode ?: return null
            val nominal = nominal?.takeIf { it > 0 } ?: return null
            val value = value ?: return null
            return Currency(code, name ?: code, nominal, value, previous ?: value)
        }
    }
}
